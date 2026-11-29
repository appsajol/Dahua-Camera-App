package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AppSettings
import com.example.data.CameraChannel
import com.example.data.CameraLightMode
import com.example.data.MotionSensitivity
import com.example.ui.components.CameraLightSettingsCard
import com.example.ui.components.DualSurface
import com.example.ui.components.EmergencyWhistleSettingsCard
import com.example.ui.components.MotionDetectionSettingsCard
import com.example.ui.components.SettingsSwitchRow
import com.example.ui.components.TvActionChip
import com.example.ui.theme.TvBackground
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvErrorCrimson
import com.example.ui.theme.TvLiveEmerald
import com.example.ui.theme.TvPrimary
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceElevated
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvWarningAmber

private enum class SettingsSection(
    val title: String,
    val testTag: String,
    val icon: ImageVector
) {
    ALERTS_AUDIO(
        title = "Alerts & Audio",
        testTag = "settings_menu_alerts_audio",
        icon = Icons.Rounded.NotificationsActive
    ),
    MOTION_DETECTION(
        title = "Motion Detection & Sensitivity",
        testTag = "settings_menu_motion_detection",
        icon = Icons.Rounded.Sensors
    ),
    EMERGENCY_WHISTLE(
        title = "Emergency Whistle Alarm",
        testTag = "settings_menu_emergency_whistle",
        icon = Icons.Rounded.Campaign
    ),
    CAMERA_LIGHT(
        title = "Camera Light Control",
        testTag = "settings_menu_camera_lights",
        icon = Icons.Rounded.Lightbulb
    )
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    activeChannels: List<CameraChannel> = emptyList(),
    fallbackChannelCount: Int = 4,
    isMotionMonitoringActive: Boolean,
    motionStatusMessage: String?,
    isWhistlePlaying: Boolean = false,
    lightCommandChannels: Set<Int> = emptySet(),
    onSetPushNotifications: (Boolean) -> Unit,
    onSetToastAlerts: (Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onSetDetectHuman: (Boolean) -> Unit = {},
    onSetDetectAnimal: (Boolean) -> Unit = {},
    onSetDetectVehicle: (Boolean) -> Unit = {},
    onSetDetectGeneralMotion: (Boolean) -> Unit = {},
    onSetMotionSensitivity: (MotionSensitivity) -> Unit = {},
    onCycleAlertCooldown: () -> Unit = {},
    onToggleMutedMotionChannel: (Int) -> Unit = {},
    onSetEmergencyWhistleEnabled: (Boolean) -> Unit = {},
    onSetCameraWhistleEnabled: (Int, Boolean) -> Unit = { _, _ -> },
    onSetCameraWhistleWindow: (Int, Int, Int) -> Unit = { _, _, _ -> },
    onApplyWhistleWindowToAll: (List<Int>, Int, Int) -> Unit = { _, _, _ -> },
    onToggleTestWhistle: () -> Unit = {},
    onSetCameraLightMode: (Int, CameraLightMode) -> Unit = { _, _ -> },
    onSetAllCamerasLightMode: (List<Int>, CameraLightMode) -> Unit = { _, _ -> },
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSection by rememberSaveable { mutableStateOf<SettingsSection?>(null) }

    val navigateBack: () -> Unit = {
        if (activeSection != null) {
            activeSection = null
        } else {
            onBack()
        }
    }

    BackHandler { navigateBack() }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val initialButtonFocusRequester = remember { FocusRequester() }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onSetPushNotifications(granted)
    }

    LaunchedEffect(activeSection) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        runCatching { initialButtonFocusRequester.requestFocus() }
    }

    val requestPushToggle: () -> Unit = {
        val target = !settings.pushNotificationsEnabled
        if (target &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onSetPushNotifications(target)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(TvBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isCompact = maxWidth < 680.dp
        val horizontalPadding = if (isCompact) 16.dp else 32.dp
        val maxContentWidth = 860.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPadding, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = maxContentWidth)
                    .clip(RoundedCornerShape(16.dp))
                    .background(TvSurface)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = activeSection?.title ?: "Settings",
                        style = if (isCompact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                        color = TvTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (activeSection != null) {
                            "Settings / ${activeSection?.title}"
                        } else {
                            "Choose a category below to configure"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TvTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                TvActionChip(
                    label = if (activeSection != null) "Menu" else "Back",
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    onClick = navigateBack,
                    modifier = Modifier
                        .focusRequester(initialButtonFocusRequester)
                        .testTag("settings_back_button")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            AnimatedContent(
                targetState = activeSection,
                transitionSpec = {
                    fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
                },
                label = "settings_section_transition",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = maxContentWidth)
                    .weight(1f)
            ) { currentSection ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (currentSection) {
                        null -> {
                            SettingsCategoryList(
                                settings = settings,
                                activeChannels = activeChannels,
                                fallbackChannelCount = fallbackChannelCount,
                                isMotionMonitoringActive = isMotionMonitoringActive,
                                motionStatusMessage = motionStatusMessage,
                                isWhistlePlaying = isWhistlePlaying,
                                onSelectSection = { activeSection = it }
                            )
                        }

                        SettingsSection.ALERTS_AUDIO -> {
                            AlertsAndAudioSettingsCard(
                                settings = settings,
                                activeChannels = activeChannels,
                                fallbackChannelCount = fallbackChannelCount,
                                isMotionMonitoringActive = isMotionMonitoringActive,
                                motionStatusMessage = motionStatusMessage,
                                onTogglePush = requestPushToggle,
                                onSetToastAlerts = onSetToastAlerts,
                                onToggleMute = onToggleMute,
                                onCycleAlertCooldown = onCycleAlertCooldown,
                                onToggleMutedMotionChannel = onToggleMutedMotionChannel
                            )
                        }

                        SettingsSection.MOTION_DETECTION -> {
                            MotionDetectionSettingsCard(
                                settings = settings,
                                onSetDetectHuman = onSetDetectHuman,
                                onSetDetectAnimal = onSetDetectAnimal,
                                onSetDetectVehicle = onSetDetectVehicle,
                                onSetDetectGeneralMotion = onSetDetectGeneralMotion,
                                onSetMotionSensitivity = onSetMotionSensitivity
                            )
                        }

                        SettingsSection.EMERGENCY_WHISTLE -> {
                            EmergencyWhistleSettingsCard(
                                settings = settings,
                                activeChannels = activeChannels,
                                fallbackChannelCount = fallbackChannelCount,
                                isWhistlePlaying = isWhistlePlaying,
                                onSetMasterWhistleEnabled = onSetEmergencyWhistleEnabled,
                                onSetCameraWhistleEnabled = onSetCameraWhistleEnabled,
                                onSetCameraWhistleWindow = onSetCameraWhistleWindow,
                                onApplyWindowToAll = onApplyWhistleWindowToAll,
                                onToggleTestWhistle = onToggleTestWhistle
                            )
                        }

                        SettingsSection.CAMERA_LIGHT -> {
                            CameraLightSettingsCard(
                                settings = settings,
                                activeChannels = activeChannels,
                                fallbackChannelCount = fallbackChannelCount,
                                busyChannels = lightCommandChannels,
                                onSetCameraLightMode = onSetCameraLightMode,
                                onSetAllCamerasLightMode = onSetAllCamerasLightMode
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryList(
    settings: AppSettings,
    activeChannels: List<CameraChannel>,
    fallbackChannelCount: Int,
    isMotionMonitoringActive: Boolean,
    motionStatusMessage: String?,
    isWhistlePlaying: Boolean,
    onSelectSection: (SettingsSection) -> Unit
) {
    val totalChannels = if (activeChannels.isNotEmpty()) {
        activeChannels.size
    } else {
        fallbackChannelCount.coerceIn(4, 16)
    }

    val cooldownLabel = if (settings.alertCooldownSeconds >= 60 && settings.alertCooldownSeconds % 60 == 0) {
        "${settings.alertCooldownSeconds / 60}m"
    } else {
        "${settings.alertCooldownSeconds}s"
    }

    val alertsSummary = buildList {
        add(if (settings.pushNotificationsEnabled) "Push On" else "Push Off")
        add(if (settings.toastAlertsEnabled) "Toast On" else "Toast Off")
        add(if (settings.isMuted) "Audio Muted" else "Audio On")
        add("$cooldownLabel cooldown")
    }.joinToString(" • ")

    val motionCategories = buildList {
        if (settings.detectHuman) add("Human")
        if (settings.detectAnimal) add("Animal")
        if (settings.detectVehicle) add("Vehicle")
        if (settings.detectGeneralMotion) add("General")
    }.ifEmpty { listOf("None") }.joinToString(", ")

    val motionSummary = "$motionCategories • Sensitivity: ${settings.motionSensitivity.label}"

    val armedWhistleCameras = (1..totalChannels).count { ch ->
        settings.whistleScheduleFor(ch).enabled
    }
    val whistleSummary = when {
        isWhistlePlaying -> "Whistle siren sounding now"
        settings.emergencyWhistleEnabled -> "Armed for $armedWhistleCameras of $totalChannels cameras"
        else -> "Off — tap to enable siren schedule"
    }

    val channelNumbers = if (activeChannels.isNotEmpty()) {
        activeChannels.map { it.channelNumber }
    } else {
        (1..totalChannels).toList()
    }
    val smartCount = channelNumbers.count {
        val m = settings.lightModeFor(it)
        m == CameraLightMode.INTELLIGENT || m == CameraLightMode.AUTO
    }
    val whiteCount = channelNumbers.count {
        val m = settings.lightModeFor(it)
        m == CameraLightMode.WHITE_LED_ON || m == CameraLightMode.WHITE_LED_AUTO
    }
    val irCount = channelNumbers.count {
        val m = settings.lightModeFor(it)
        m == CameraLightMode.IR_NIGHT_VISION || m == CameraLightMode.IR_AUTO
    }
    val lightSummary = buildList {
        if (smartCount > 0) add("Smart: $smartCount")
        if (whiteCount > 0) add("White: $whiteCount")
        if (irCount > 0) add("IR: $irCount")
    }.ifEmpty { listOf("$totalChannels cameras configured") }.joinToString(" • ")

    if (isMotionMonitoringActive && !motionStatusMessage.isNullOrBlank()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(TvSurface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(TvLiveEmerald)
            )
            Text(
                text = "Background Monitoring: $motionStatusMessage",
                style = MaterialTheme.typography.labelMedium,
                color = TvTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    SettingsMenuCard(
        title = SettingsSection.ALERTS_AUDIO.title,
        subtitle = alertsSummary,
        badgeText = if (settings.pushNotificationsEnabled) "Active" else "Muted",
        badgeColor = if (settings.pushNotificationsEnabled) TvLiveEmerald else TvTextSecondary,
        icon = SettingsSection.ALERTS_AUDIO.icon,
        iconTint = TvPrimary,
        onClick = { onSelectSection(SettingsSection.ALERTS_AUDIO) },
        modifier = Modifier.testTag(SettingsSection.ALERTS_AUDIO.testTag)
    )

    SettingsMenuCard(
        title = SettingsSection.MOTION_DETECTION.title,
        subtitle = motionSummary,
        badgeText = settings.motionSensitivity.label,
        badgeColor = when (settings.motionSensitivity) {
            MotionSensitivity.LOW -> TvLiveEmerald
            MotionSensitivity.MEDIUM -> TvPrimary
            MotionSensitivity.HIGH -> TvWarningAmber
        },
        icon = SettingsSection.MOTION_DETECTION.icon,
        iconTint = TvPrimary,
        onClick = { onSelectSection(SettingsSection.MOTION_DETECTION) },
        modifier = Modifier.testTag(SettingsSection.MOTION_DETECTION.testTag)
    )

    SettingsMenuCard(
        title = SettingsSection.EMERGENCY_WHISTLE.title,
        subtitle = whistleSummary,
        badgeText = if (isWhistlePlaying) "Sounding" else if (settings.emergencyWhistleEnabled) "Armed" else "Off",
        badgeColor = when {
            isWhistlePlaying -> TvErrorCrimson
            settings.emergencyWhistleEnabled -> TvWarningAmber
            else -> TvTextSecondary
        },
        icon = SettingsSection.EMERGENCY_WHISTLE.icon,
        iconTint = if (settings.emergencyWhistleEnabled || isWhistlePlaying) TvWarningAmber else TvTextSecondary,
        onClick = { onSelectSection(SettingsSection.EMERGENCY_WHISTLE) },
        modifier = Modifier.testTag(SettingsSection.EMERGENCY_WHISTLE.testTag)
    )

    SettingsMenuCard(
        title = SettingsSection.CAMERA_LIGHT.title,
        subtitle = lightSummary,
        badgeText = "$totalChannels CH",
        badgeColor = TvPrimary,
        icon = SettingsSection.CAMERA_LIGHT.icon,
        iconTint = TvWarningAmber,
        onClick = { onSelectSection(SettingsSection.CAMERA_LIGHT) },
        modifier = Modifier.testTag(SettingsSection.CAMERA_LIGHT.testTag)
    )
}

@Composable
private fun SettingsMenuCard(
    title: String,
    subtitle: String,
    badgeText: String,
    badgeColor: Color,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    DualSurface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        containerColor = TvSurface,
        contentColor = TvTextPrimary,
        focusedContainerColor = TvSurfaceVariant,
        focusedContentColor = Color.White,
        borderStroke = BorderStroke(1.dp, TvBorderSubtle),
        focusedBorderStroke = BorderStroke(3.dp, Color.White)
    ) { _, _ ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TvTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = badgeColor,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeColor.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = TvTextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlertsAndAudioSettingsCard(
    settings: AppSettings,
    activeChannels: List<CameraChannel>,
    fallbackChannelCount: Int,
    isMotionMonitoringActive: Boolean,
    motionStatusMessage: String?,
    onTogglePush: () -> Unit,
    onSetToastAlerts: (Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onCycleAlertCooldown: () -> Unit,
    onToggleMutedMotionChannel: (Int) -> Unit
) {
    val displayChannels = remember(activeChannels, fallbackChannelCount) {
        if (activeChannels.isNotEmpty()) {
            activeChannels.map { it.channelNumber to it.name }
        } else {
            val count = fallbackChannelCount.coerceIn(4, 16)
            (1..count).map { ch -> ch to "Camera ${ch.toString().padStart(2, '0')}" }
        }
    }
    val cooldownLabel = remember(settings.alertCooldownSeconds) {
        if (settings.alertCooldownSeconds >= 60 && settings.alertCooldownSeconds % 60 == 0) {
            "${settings.alertCooldownSeconds / 60} min"
        } else {
            "${settings.alertCooldownSeconds} sec"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(TvSurface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Alerts & Camera Audio",
            style = MaterialTheme.typography.titleMedium,
            color = TvPrimary
        )

        if (isMotionMonitoringActive && !motionStatusMessage.isNullOrBlank()) {
            Text(
                text = "Background Service: $motionStatusMessage",
                style = MaterialTheme.typography.labelMedium,
                color = TvTextSecondary
            )
        }

        SettingsSwitchRow(
            title = "Push Notifications",
            subtitle = if (settings.pushNotificationsEnabled) {
                "Enabled — high-priority alerts appear in system notifications"
            } else {
                "Disabled — background motion push notifications are suppressed"
            },
            icon = if (settings.pushNotificationsEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
            checked = settings.pushNotificationsEnabled,
            onToggle = onTogglePush,
            modifier = Modifier.testTag("push_notifications_toggle")
        )

        SettingsSwitchRow(
            title = "On-Screen Toast Alerts",
            subtitle = "Show floating Toast notifications on TV & mobile on detection",
            icon = Icons.Rounded.Tv,
            checked = settings.toastAlertsEnabled,
            onToggle = { onSetToastAlerts(!settings.toastAlertsEnabled) },
            modifier = Modifier.testTag("toast_alerts_toggle")
        )

        SettingsSwitchRow(
            title = "Mute Camera Audio",
            subtitle = if (settings.isMuted) {
                "Muted — live camera audio is silenced (adjust volume with TV/phone buttons)"
            } else {
                "Unmuted — adjust playback volume with your TV remote or phone buttons"
            },
            icon = if (settings.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
            checked = settings.isMuted,
            onToggle = onToggleMute,
            modifier = Modifier.testTag("settings_mute_toggle")
        )

        DualSurface(
            onClick = onCycleAlertCooldown,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("alert_cooldown_button"),
            shape = RoundedCornerShape(12.dp),
            containerColor = TvSurfaceElevated,
            contentColor = TvTextPrimary,
            focusedContainerColor = TvSurfaceVariant,
            focusedContentColor = Color.White,
            borderStroke = BorderStroke(1.dp, TvBorderSubtle),
            focusedBorderStroke = BorderStroke(3.dp, Color.White)
        ) { _, _ ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = TvPrimary
                    )
                    Column {
                        Text(
                            text = "Alert Repeat Cooldown",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Minimum wait per camera before alerting again (tap to cycle)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TvTextSecondary
                        )
                    }
                }
                Text(
                    text = cooldownLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = TvPrimary
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(TvSurfaceElevated)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Camera Alert Channels (Tap to Mute Outdoor/Noisy Cameras)",
                style = MaterialTheme.typography.labelLarge,
                color = TvTextPrimary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                displayChannels.forEach { (chNumber, chName) ->
                    val isMuted = settings.isChannelMotionMuted(chNumber)
                    TvActionChip(
                        label = if (isMuted) "CH ${chNumber.toString().padStart(2, '0')} Muted" else "CH ${chNumber.toString().padStart(2, '0')} • $chName",
                        icon = if (isMuted) Icons.Rounded.VideocamOff else Icons.Rounded.Videocam,
                        selected = !isMuted,
                        onClick = { onToggleMutedMotionChannel(chNumber) },
                        modifier = Modifier.testTag("camera_alert_mute_$chNumber")
                    )
                }
            }
        }
    }
}
