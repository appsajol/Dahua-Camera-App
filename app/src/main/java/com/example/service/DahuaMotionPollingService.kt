package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.CameraLightMode
import com.example.data.CameraWhistleSchedule
import com.example.data.DahuaDvrRepository
import com.example.data.DahuaLightController
import com.example.data.DvrConnectionConfig
import com.example.data.MotionAlertEvent
import com.example.data.MotionDetectionCategory
import com.example.data.MotionSensitivity
import com.example.ui.audio.EmergencyWhistlePlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Calendar
import kotlin.concurrent.Volatile

class DahuaMotionPollingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val repository = DahuaDvrRepository()
    private val json = Json { ignoreUnknownKeys = true }

    private var pollingJob: Job? = null
    private var currentToast: Toast? = null
    private val lastNotifiedTimestamps = mutableMapOf<Int, Long>()

    @Volatile
    private var pushNotificationsEnabled: Boolean = true

    @Volatile
    private var toastAlertsEnabled: Boolean = true

    @Volatile
    private var pollIntervalMs: Long = DEFAULT_POLL_INTERVAL_MS

    @Volatile
    private var alertCooldownMs: Long = DEFAULT_ALERT_COOLDOWN_MS

    @Volatile
    private var motionSensitivity: MotionSensitivity = MotionSensitivity.MEDIUM

    @Volatile
    private var filterBriefGeneralMotion: Boolean = true

    @Volatile
    private var detectHuman: Boolean = true

    @Volatile
    private var detectVehicle: Boolean = true

    @Volatile
    private var detectAnimal: Boolean = true

    @Volatile
    private var detectGeneralMotion: Boolean = false

    @Volatile
    private var mutedMotionChannels: Set<Int> = emptySet()

    @Volatile
    private var emergencyWhistleEnabled: Boolean = false

    @Volatile
    private var perCameraWhistleSchedules: Map<Int, CameraWhistleSchedule> = emptyMap()

    @Volatile
    private var perCameraLightModes: Map<Int, CameraLightMode> = emptyMap()

    private val intelligentLightRevertJobs = mutableMapOf<Int, Job>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopPollingAndService()
                return START_NOT_STICKY
            }

            ACTION_STOP_WHISTLE -> {
                EmergencyWhistlePlayer.stopWhistle()
                return START_STICKY
            }

            ACTION_UPDATE_SETTINGS -> {
                pushNotificationsEnabled = intent.getBooleanExtra(EXTRA_PUSH_ENABLED, pushNotificationsEnabled)
                toastAlertsEnabled = intent.getBooleanExtra(EXTRA_TOAST_ENABLED, toastAlertsEnabled)
                intent.getStringExtra(EXTRA_MOTION_SENSITIVITY)?.let { name ->
                    runCatching { MotionSensitivity.valueOf(name) }
                        .onSuccess { motionSensitivity = it }
                }
                filterBriefGeneralMotion = intent.getBooleanExtra(EXTRA_FILTER_BRIEF_GENERAL, filterBriefGeneralMotion)
                detectHuman = intent.getBooleanExtra(EXTRA_DETECT_HUMAN, detectHuman)
                detectVehicle = intent.getBooleanExtra(EXTRA_DETECT_VEHICLE, detectVehicle)
                detectAnimal = intent.getBooleanExtra(EXTRA_DETECT_ANIMAL, detectAnimal)
                detectGeneralMotion = intent.getBooleanExtra(EXTRA_DETECT_GENERAL, detectGeneralMotion)
                intent.getIntArrayExtra(EXTRA_MUTED_CHANNELS)?.let { arr ->
                    mutedMotionChannels = arr.toSet()
                }
                val cooldownSec = intent.getIntExtra(
                    EXTRA_ALERT_COOLDOWN_SEC,
                    (alertCooldownMs / 1000L).toInt()
                ).coerceIn(10, 600)
                alertCooldownMs = cooldownSec * 1000L
                emergencyWhistleEnabled = intent.getBooleanExtra(EXTRA_WHISTLE_ENABLED, emergencyWhistleEnabled)
                intent.getStringExtra(EXTRA_WHISTLE_SCHEDULES_JSON)?.let { raw ->
                    runCatching { json.decodeFromString<Map<Int, CameraWhistleSchedule>>(raw) }
                        .onSuccess { perCameraWhistleSchedules = it }
                }
                intent.getStringExtra(EXTRA_LIGHT_MODES_JSON)?.let { raw ->
                    runCatching { json.decodeFromString<Map<Int, CameraLightMode>>(raw) }
                        .onSuccess { updated ->
                            perCameraLightModes = updated
                            intelligentLightRevertJobs.entries.removeAll { (ch, job) ->
                                val mode = updated[ch]
                                if (mode != CameraLightMode.INTELLIGENT && mode != CameraLightMode.WHITE_LED_AUTO) {
                                    job.cancel()
                                    true
                                } else {
                                    false
                                }
                            }
                        }
                }
                if (!emergencyWhistleEnabled) {
                    EmergencyWhistlePlayer.stopWhistle()
                }
                val sec = intent.getIntExtra(EXTRA_POLL_INTERVAL_SEC, 5).coerceIn(2, 30)
                pollIntervalMs = sec * 1000L
                if (!pushNotificationsEnabled) {
                    clearMotionPushAlerts()
                }
                return START_STICKY
            }

            ACTION_START, null -> {
                val configJson = intent?.getStringExtra(EXTRA_CONFIG_JSON)
                val channelMapJson = intent?.getStringExtra(EXTRA_CHANNEL_NAMES_JSON)

                pushNotificationsEnabled = intent?.getBooleanExtra(EXTRA_PUSH_ENABLED, true) ?: true
                toastAlertsEnabled = intent?.getBooleanExtra(EXTRA_TOAST_ENABLED, true) ?: true
                motionSensitivity = intent?.getStringExtra(EXTRA_MOTION_SENSITIVITY)?.let { name ->
                    runCatching { MotionSensitivity.valueOf(name) }.getOrNull()
                } ?: MotionSensitivity.MEDIUM
                filterBriefGeneralMotion = intent?.getBooleanExtra(EXTRA_FILTER_BRIEF_GENERAL, true) ?: true
                detectHuman = intent?.getBooleanExtra(EXTRA_DETECT_HUMAN, true) ?: true
                detectVehicle = intent?.getBooleanExtra(EXTRA_DETECT_VEHICLE, true) ?: true
                detectAnimal = intent?.getBooleanExtra(EXTRA_DETECT_ANIMAL, true) ?: true
                detectGeneralMotion = intent?.getBooleanExtra(EXTRA_DETECT_GENERAL, false) ?: false
                mutedMotionChannels = intent?.getIntArrayExtra(EXTRA_MUTED_CHANNELS)?.toSet() ?: emptySet()
                val cooldownSec = intent?.getIntExtra(EXTRA_ALERT_COOLDOWN_SEC, 60)?.coerceIn(10, 600) ?: 60
                alertCooldownMs = cooldownSec * 1000L
                emergencyWhistleEnabled = intent?.getBooleanExtra(EXTRA_WHISTLE_ENABLED, false) ?: false
                perCameraWhistleSchedules = intent?.getStringExtra(EXTRA_WHISTLE_SCHEDULES_JSON)?.let { raw ->
                    runCatching { json.decodeFromString<Map<Int, CameraWhistleSchedule>>(raw) }.getOrNull()
                } ?: emptyMap()
                perCameraLightModes = intent?.getStringExtra(EXTRA_LIGHT_MODES_JSON)?.let { raw ->
                    runCatching { json.decodeFromString<Map<Int, CameraLightMode>>(raw) }.getOrNull()
                } ?: emptyMap()
                val sec = intent?.getIntExtra(EXTRA_POLL_INTERVAL_SEC, 5)?.coerceIn(2, 30) ?: 5
                pollIntervalMs = sec * 1000L

                val config = configJson?.let {
                    runCatching { json.decodeFromString<DvrConnectionConfig>(it) }.getOrNull()
                }
                if (config == null) {
                    stopPollingAndService()
                    return START_NOT_STICKY
                }

                val channelNames = channelMapJson?.let {
                    runCatching { json.decodeFromString<Map<Int, String>>(it) }.getOrNull()
                } ?: emptyMap()

                promoteToForeground(config)
                startPollingLoop(config, channelNames)
            }
        }
        return START_REDELIVER_INTENT
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        MotionMonitorBus.setMonitoringState(false, "Background monitor paused by OS timeout")
        stopPollingAndService()
    }

    override fun onDestroy() {
        pollingJob?.cancel()
        intelligentLightRevertJobs.values.forEach { it.cancel() }
        intelligentLightRevertJobs.clear()
        EmergencyWhistlePlayer.stopWhistle()
        serviceScope.cancel()
        MotionMonitorBus.setMonitoringState(false, null)
        super.onDestroy()
    }

    private fun promoteToForeground(config: DvrConnectionConfig) {
        ensureNotificationChannels(this)
        val notification = buildForegroundNotification(
            title = getString(R.string.app_name),
            text = "Monitoring ${config.displayTitle} (${config.host}) for motion events"
        )
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        ServiceCompat.startForeground(this, FOREGROUND_NOTIFICATION_ID, notification, fgsType)
    }

    private fun startPollingLoop(
        config: DvrConnectionConfig,
        channelNames: Map<Int, String>
    ) {
        pollingJob?.cancel()
        lastNotifiedTimestamps.clear()

        val client = repository.createAuthenticatedHttpClient(config, applicationContext)
        MotionMonitorBus.setMonitoringState(true, "Polling ${config.host}:${config.httpPort}")

        pollingJob = serviceScope.launch {
            var consecutiveFailures = 0
            val consecutiveCategoryCounts = mutableMapOf<Int, Pair<MotionDetectionCategory, Int>>()
            while (isActive) {
                if (!detectHuman && !detectVehicle && !detectAnimal && !detectGeneralMotion) {
                    consecutiveCategoryCounts.clear()
                    MotionMonitorBus.setMonitoringState(true, "All motion detection filters paused")
                    MotionMonitorBus.updateActiveChannels(emptySet())
                    delay(maxOf(pollIntervalMs, 12_000L))
                    continue
                }

                val pollResult = repository.pollSmartMotionEvents(
                    client = client,
                    config = config,
                    detectHuman = detectHuman,
                    detectVehicle = detectVehicle,
                    detectAnimal = detectAnimal,
                    detectGeneralMotion = detectGeneralMotion
                )
                pollResult.fold(
                    onSuccess = { smartResult ->
                        consecutiveFailures = 0
                        val currentSensitivity = motionSensitivity
                        val muted = mutedMotionChannels
                        val unmutedMap = if (muted.isEmpty()) {
                            smartResult.channelCategories
                        } else {
                            smartResult.channelCategories.filterKeys { it !in muted }
                        }

                        // Clear streak for channels no longer active or whose category changed
                        consecutiveCategoryCounts.entries.removeAll { (ch, pair) ->
                            unmutedMap[ch] != pair.first
                        }
                        val sustainedMap = unmutedMap.filter { (ch, category) ->
                            val requiredPolls = currentSensitivity.requiredPollsFor(
                                category = category,
                                filterBriefGeneralMotion = filterBriefGeneralMotion
                            )
                            if (requiredPolls <= 1) {
                                true
                            } else {
                                val nextStreak = ((consecutiveCategoryCounts[ch]?.takeIf { it.first == category }?.second) ?: 0) + 1
                                consecutiveCategoryCounts[ch] = category to nextStreak
                                nextStreak >= requiredPolls
                            }
                        }

                        val activeChannels = sustainedMap.keys.toSet()

                        val statusText = when {
                            !smartResult.anyEndpointSucceeded && !detectGeneralMotion ->
                                "SmartMotion (SMD) CGI unavailable • General Motion OFF (${currentSensitivity.label} Sens.)"
                            else -> {
                                val activeLabels = buildList {
                                    if (detectHuman) add("Human")
                                    if (detectAnimal) add("Animal")
                                    if (detectVehicle) add("Vehicle")
                                    if (detectGeneralMotion) {
                                        add(
                                            when {
                                                currentSensitivity == MotionSensitivity.LOW -> "3-Poll Motion"
                                                filterBriefGeneralMotion && currentSensitivity != MotionSensitivity.HIGH -> "Sustained Motion"
                                                else -> "All Motion"
                                            }
                                        )
                                    }
                                }.joinToString(", ")
                                val mutedSuffix = if (muted.isNotEmpty()) " • ${muted.size} CH muted" else ""
                                "Active ($activeLabels • ${currentSensitivity.label} Sens.$mutedSuffix) • ${config.host}"
                            }
                        }
                        MotionMonitorBus.setMonitoringState(true, statusText)
                        MotionMonitorBus.updateActiveChannels(activeChannels)

                        val now = System.currentTimeMillis()
                        val cooldown = alertCooldownMs
                        val newlyTriggered = sustainedMap.entries.filter { (ch, _) ->
                            val lastSeen = lastNotifiedTimestamps[ch] ?: 0L
                            now - lastSeen >= cooldown
                        }

                        if (newlyTriggered.isNotEmpty()) {
                            newlyTriggered.forEach { (ch, category) ->
                                lastNotifiedTimestamps[ch] = now
                                val name = channelNames[ch] ?: "Camera ${ch.toString().padStart(2, '0')}"
                                val event = MotionAlertEvent(
                                    channelNumber = ch,
                                    channelName = name,
                                    detectionType = category.label,
                                    timestampMs = now
                                )
                                MotionMonitorBus.emitAlert(event)
                            }

                            val (firstCh, firstCategory) = newlyTriggered.first()
                            val firstName = channelNames[firstCh] ?: "Camera ${firstCh.toString().padStart(2, '0')}"
                            val alertText = if (newlyTriggered.size == 1) {
                                "${firstCategory.label} detected: CH ${firstCh.toString().padStart(2, '0')} ($firstName)"
                            } else {
                                "${firstCategory.label} & alerts on ${newlyTriggered.size} cameras (CH ${newlyTriggered.joinToString(", ") { it.key.toString() }})"
                            }

                            if (toastAlertsEnabled) {
                                showTvToast(alertText)
                            }
                            if (pushNotificationsEnabled) {
                                postMotionPushNotification(
                                    title = "${firstCategory.label} Alert • ${config.displayTitle}",
                                    text = alertText
                                )
                            }
                            val cal = Calendar.getInstance()
                            val currentHour = cal.get(Calendar.HOUR_OF_DAY)

                            if (emergencyWhistleEnabled) {
                                val currentMinuteOfDay = currentHour * 60 + cal.get(Calendar.MINUTE)
                                val shouldSoundWhistle = newlyTriggered.any { (ch, _) ->
                                    val schedule = perCameraWhistleSchedules[ch] ?: CameraWhistleSchedule()
                                    schedule.isActiveAtMinute(currentMinuteOfDay)
                                }
                                if (shouldSoundWhistle) {
                                    EmergencyWhistlePlayer.playEmergencyWhistle(applicationContext)
                                }
                            }
                        }

                        // Smart / Intelligent & White-Auto night illumination: switch to white light when a target
                        // or alarm event is detected and keep active until the target leaves the area.
                        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                        val isNightTime = currentHour >= 18 || currentHour < 6
                        if (isNightTime && sustainedMap.isNotEmpty()) {
                            sustainedMap.keys.forEach { ch ->
                                val lightMode = perCameraLightModes[ch]
                                if (lightMode == CameraLightMode.INTELLIGENT ||
                                    lightMode == CameraLightMode.WHITE_LED_AUTO
                                ) {
                                    triggerIntelligentNightWhiteLed(client, config, ch, lightMode)
                                }
                            }
                        }
                    },
                    onFailure = { err ->
                        consecutiveFailures++
                        MotionMonitorBus.updateActiveChannels(emptySet())
                        if (err is SecurityException) {
                            MotionMonitorBus.setMonitoringState(false, "DVR auth failed for motion polling")
                            if (toastAlertsEnabled) {
                                showTvToast("Motion monitor stopped: DVR authentication failed")
                            }
                            stopPollingAndService()
                            return@launch
                        }
                        val statusText = if (consecutiveFailures >= 3) {
                            "Waiting for DVR HTTP CGI (${config.host}:${config.httpPort})..."
                        } else {
                            "Reconnecting motion poll..."
                        }
                        MotionMonitorBus.setMonitoringState(true, statusText)
                    }
                )
                delay(pollIntervalMs)
            }
        }
    }

    private fun showTvToast(message: String) {
        mainHandler.post {
            currentToast?.cancel()
            currentToast = Toast.makeText(applicationContext, message, Toast.LENGTH_LONG)
            currentToast?.show()
        }
    }

    private fun triggerIntelligentNightWhiteLed(
        client: okhttp3.OkHttpClient,
        config: DvrConnectionConfig,
        channel: Int,
        configuredMode: CameraLightMode
    ) {
        val alreadyLit = intelligentLightRevertJobs[channel]?.isActive == true
        intelligentLightRevertJobs[channel]?.cancel()
        intelligentLightRevertJobs[channel] = serviceScope.launch {
            if (!alreadyLit) {
                DahuaLightController.setCameraLightMode(
                    client = client,
                    config = config,
                    channel = channel,
                    mode = CameraLightMode.WHITE_LED_ON
                )
            }
            delay(INTELLIGENT_LIGHT_HOLD_MS)
            if (perCameraLightModes[channel] == configuredMode) {
                DahuaLightController.revertTriggeredWhiteLight(
                    client = client,
                    config = config,
                    channel = channel,
                    configuredMode = configuredMode
                )
            }
        }
    }

    private fun stopPollingAndService() {
        pollingJob?.cancel()
        pollingJob = null
        intelligentLightRevertJobs.values.forEach { it.cancel() }
        intelligentLightRevertJobs.clear()
        EmergencyWhistlePlayer.stopWhistle()
        MotionMonitorBus.setMonitoringState(false, null)
        clearMotionPushAlerts()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun postMotionPushNotification(title: String, text: String) {
        postSystemMotionNotification(applicationContext, title, text)
    }

    private fun clearMotionPushAlerts() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.cancel(ALERT_NOTIFICATION_ID)
    }

    private fun buildForegroundNotification(title: String, text: String): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, DahuaMotionPollingService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, FOREGROUND_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_camera)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .addAction(0, "Stop Monitor", stopPendingIntent)
            .build()
    }

    companion object {
        private const val FOREGROUND_CHANNEL_ID = "camdeck_motion_monitor"
        private const val ALERT_CHANNEL_ID = "camdeck_motion_alerts_v2"
        private const val FOREGROUND_NOTIFICATION_ID = 4102
        private const val ALERT_NOTIFICATION_ID = 4103
        private const val DEFAULT_POLL_INTERVAL_MS = 5000L
        private const val DEFAULT_ALERT_COOLDOWN_MS = 60_000L
        private const val INTELLIGENT_LIGHT_HOLD_MS = 45_000L

        const val ACTION_START = "com.example.action.START_MOTION_POLLING"
        const val ACTION_STOP = "com.example.action.STOP_MOTION_POLLING"
        const val ACTION_UPDATE_SETTINGS = "com.example.action.UPDATE_MOTION_SETTINGS"
        const val ACTION_STOP_WHISTLE = "com.example.action.STOP_EMERGENCY_WHISTLE"

        private const val EXTRA_CONFIG_JSON = "extra_config_json"
        private const val EXTRA_CHANNEL_NAMES_JSON = "extra_channel_names_json"
        private const val EXTRA_PUSH_ENABLED = "extra_push_enabled"
        private const val EXTRA_TOAST_ENABLED = "extra_toast_enabled"
        private const val EXTRA_POLL_INTERVAL_SEC = "extra_poll_interval_sec"
        private const val EXTRA_ALERT_COOLDOWN_SEC = "extra_alert_cooldown_sec"
        private const val EXTRA_MOTION_SENSITIVITY = "extra_motion_sensitivity"
        private const val EXTRA_FILTER_BRIEF_GENERAL = "extra_filter_brief_general"
        private const val EXTRA_DETECT_HUMAN = "extra_detect_human"
        private const val EXTRA_DETECT_VEHICLE = "extra_detect_vehicle"
        private const val EXTRA_DETECT_ANIMAL = "extra_detect_animal"
        private const val EXTRA_DETECT_GENERAL = "extra_detect_general"
        private const val EXTRA_MUTED_CHANNELS = "extra_muted_channels"
        private const val EXTRA_WHISTLE_ENABLED = "extra_whistle_enabled"
        private const val EXTRA_WHISTLE_SCHEDULES_JSON = "extra_whistle_schedules_json"
        private const val EXTRA_LIGHT_MODES_JSON = "extra_light_modes_json"

        private val json = Json { encodeDefaults = true }

        fun ensureNotificationChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                if (manager.getNotificationChannel(FOREGROUND_CHANNEL_ID) == null) {
                    manager.createNotificationChannel(
                        NotificationChannel(
                            FOREGROUND_CHANNEL_ID,
                            "DVR Background Monitor",
                            NotificationManager.IMPORTANCE_LOW
                        ).apply {
                            description = "Keeps Dahua DVR motion polling active"
                        }
                    )
                }
                if (manager.getNotificationChannel(ALERT_CHANNEL_ID) == null) {
                    val soundUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                    val soundAttrs = android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    manager.createNotificationChannel(
                        NotificationChannel(
                            ALERT_CHANNEL_ID,
                            "Motion Detection Push Alerts",
                            NotificationManager.IMPORTANCE_HIGH
                        ).apply {
                            description = "Push notifications & alert chime when DVR cameras detect motion"
                            enableVibration(true)
                            setSound(soundUri, soundAttrs)
                        }
                    )
                }
            }
        }

        fun hasNotificationPermission(context: Context): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
            return NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

        fun postSystemMotionNotification(context: Context, title: String, text: String): Boolean {
            if (!hasNotificationPermission(context)) return false
            ensureNotificationChannels(context)
            val manager = context.getSystemService(NotificationManager::class.java) ?: return false

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                2,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val alertNotification = NotificationCompat.Builder(context, ALERT_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_camera)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setOnlyAlertOnce(false)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setContentIntent(pendingIntent)
                .build()

            manager.notify(ALERT_NOTIFICATION_ID, alertNotification)
            return true
        }

        fun start(
            context: Context,
            config: DvrConnectionConfig,
            channelNames: Map<Int, String>,
            pushNotificationsEnabled: Boolean,
            toastAlertsEnabled: Boolean,
            pollIntervalSeconds: Int,
            alertCooldownSeconds: Int = 60,
            motionSensitivity: MotionSensitivity = MotionSensitivity.MEDIUM,
            filterBriefGeneralMotion: Boolean = true,
            detectHuman: Boolean = true,
            detectVehicle: Boolean = true,
            detectAnimal: Boolean = true,
            detectGeneralMotion: Boolean = false,
            mutedMotionChannels: Set<Int> = emptySet(),
            emergencyWhistleEnabled: Boolean = false,
            whistleSchedules: Map<Int, CameraWhistleSchedule> = emptyMap(),
            lightModes: Map<Int, CameraLightMode> = emptyMap()
        ) {
            val intent = Intent(context, DahuaMotionPollingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_CONFIG_JSON, json.encodeToString(config))
                putExtra(EXTRA_CHANNEL_NAMES_JSON, json.encodeToString(channelNames))
                putExtra(EXTRA_PUSH_ENABLED, pushNotificationsEnabled)
                putExtra(EXTRA_TOAST_ENABLED, toastAlertsEnabled)
                putExtra(EXTRA_POLL_INTERVAL_SEC, pollIntervalSeconds)
                putExtra(EXTRA_ALERT_COOLDOWN_SEC, alertCooldownSeconds)
                putExtra(EXTRA_MOTION_SENSITIVITY, motionSensitivity.name)
                putExtra(EXTRA_FILTER_BRIEF_GENERAL, filterBriefGeneralMotion)
                putExtra(EXTRA_DETECT_HUMAN, detectHuman)
                putExtra(EXTRA_DETECT_VEHICLE, detectVehicle)
                putExtra(EXTRA_DETECT_ANIMAL, detectAnimal)
                putExtra(EXTRA_DETECT_GENERAL, detectGeneralMotion)
                putExtra(EXTRA_MUTED_CHANNELS, mutedMotionChannels.toIntArray())
                putExtra(EXTRA_WHISTLE_ENABLED, emergencyWhistleEnabled)
                putExtra(EXTRA_WHISTLE_SCHEDULES_JSON, json.encodeToString(whistleSchedules))
                putExtra(EXTRA_LIGHT_MODES_JSON, json.encodeToString(lightModes))
            }
            runCatching {
                ContextCompat.startForegroundService(context.applicationContext, intent)
            }
        }

        fun updateSettings(
            context: Context,
            pushNotificationsEnabled: Boolean,
            toastAlertsEnabled: Boolean,
            pollIntervalSeconds: Int,
            alertCooldownSeconds: Int = 60,
            motionSensitivity: MotionSensitivity = MotionSensitivity.MEDIUM,
            filterBriefGeneralMotion: Boolean = true,
            detectHuman: Boolean = true,
            detectVehicle: Boolean = true,
            detectAnimal: Boolean = true,
            detectGeneralMotion: Boolean = false,
            mutedMotionChannels: Set<Int> = emptySet(),
            emergencyWhistleEnabled: Boolean = false,
            whistleSchedules: Map<Int, CameraWhistleSchedule> = emptyMap(),
            lightModes: Map<Int, CameraLightMode> = emptyMap()
        ) {
            if (!MotionMonitorBus.isMonitoring.value) return
            val intent = Intent(context, DahuaMotionPollingService::class.java).apply {
                action = ACTION_UPDATE_SETTINGS
                putExtra(EXTRA_PUSH_ENABLED, pushNotificationsEnabled)
                putExtra(EXTRA_TOAST_ENABLED, toastAlertsEnabled)
                putExtra(EXTRA_POLL_INTERVAL_SEC, pollIntervalSeconds)
                putExtra(EXTRA_ALERT_COOLDOWN_SEC, alertCooldownSeconds)
                putExtra(EXTRA_MOTION_SENSITIVITY, motionSensitivity.name)
                putExtra(EXTRA_FILTER_BRIEF_GENERAL, filterBriefGeneralMotion)
                putExtra(EXTRA_DETECT_HUMAN, detectHuman)
                putExtra(EXTRA_DETECT_VEHICLE, detectVehicle)
                putExtra(EXTRA_DETECT_ANIMAL, detectAnimal)
                putExtra(EXTRA_DETECT_GENERAL, detectGeneralMotion)
                putExtra(EXTRA_MUTED_CHANNELS, mutedMotionChannels.toIntArray())
                putExtra(EXTRA_WHISTLE_ENABLED, emergencyWhistleEnabled)
                putExtra(EXTRA_WHISTLE_SCHEDULES_JSON, json.encodeToString(whistleSchedules))
                putExtra(EXTRA_LIGHT_MODES_JSON, json.encodeToString(lightModes))
            }
            runCatching {
                context.applicationContext.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, DahuaMotionPollingService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching {
                context.applicationContext.startService(intent)
            }
        }
    }
}
