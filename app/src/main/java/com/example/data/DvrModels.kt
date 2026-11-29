package com.example.data

import kotlinx.serialization.Serializable
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

@Serializable
enum class StreamQuality(val subtype: Int, val label: String) {
    SUB(subtype = 1, label = "Sub Stream (SD)"),
    MAIN(subtype = 0, label = "Main Stream (HD)")
}

enum class GridLayoutMode(val label: String) {
    CHANNEL_GRID("Channel Grid"),
    QUAD_LIVE("2x2 Quad Live")
}

enum class VideoScaleMode(val label: String) {
    FIT("Fit"),
    ZOOM("Fill"),
    FILL("Stretch")
}

enum class QuadSplitCount(val tileCount: Int, val columns: Int, val label: String) {
    FOUR(4, 2, "4-Split"),
    NINE(9, 3, "9-Split")
}

enum class ConnectionMode(val label: String) {
    HTTP_AND_RTSP("Dahua HTTP + RTSP"),
    RTSP_ONLY("RTSP Direct")
}

enum class PtzCommand(val code: String) {
    UP("Up"),
    DOWN("Down"),
    LEFT("Left"),
    RIGHT("Right"),
    ZOOM_IN("ZoomTele"),
    ZOOM_OUT("ZoomWide")
}

@Serializable
enum class AddDeviceMode(val label: String, val defaultPort: Int) {
    IP_DOMAIN("IP/Domain", 37777),
    RTSP_DIRECT("RTSP Direct", 554)
}

@Serializable
data class DvrConnectionConfig(
    val id: String = java.util.UUID.randomUUID().toString(),
    val addMode: AddDeviceMode = AddDeviceMode.IP_DOMAIN,
    val label: String = "",
    val host: String = "",
    val devicePort: Int = 37777,
    val rtspPort: Int = 554,
    val httpPort: Int = 80,
    val username: String = "admin",
    val password: String = "",
    val channelCountOverride: Int = 0, // 0 = Auto via HTTP CGI, fallback 8 if RTSP-only
    val forceRtpTcp: Boolean = true,
    val preferMainStream: Boolean = false
) {
    val effectiveRtspPort: Int
        get() = if (addMode == AddDeviceMode.RTSP_DIRECT) devicePort else rtspPort

    val displayTitle: String
        get() = label.trim().ifEmpty { host.trim().ifEmpty { "Dahua DVR" } }

    fun buildRtspUrl(channel: Int, quality: StreamQuality): String {
        val cleanHost = formatHostForUri(host.trim())
        val encodedUser = urlEncodeUserInfo(username)
        val encodedPass = urlEncodeUserInfo(password)
        val credentials = if (encodedUser.isNotEmpty()) {
            if (encodedPass.isNotEmpty()) "$encodedUser:$encodedPass@" else "$encodedUser@"
        } else {
            ""
        }
        return "rtsp://$credentials$cleanHost:$effectiveRtspPort/cam/realmonitor?channel=$channel&subtype=${quality.subtype}"
    }

    fun buildHttpBaseUrl(): String {
        val cleanHost = formatHostForUri(host.trim())
        return "http://$cleanHost:$httpPort"
    }

    companion object {
        private fun formatHostForUri(rawHost: String): String {
            val trimmed = rawHost.removePrefix("http://")
                .removePrefix("https://")
                .removePrefix("rtsp://")
                .substringBefore("/")
            return if (trimmed.contains(":") && !trimmed.startsWith("[")) {
                "[$trimmed]"
            } else {
                trimmed
            }
        }

        private fun urlEncodeUserInfo(value: String): String {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name())
                .replace("+", "%20")
        }
    }
}

data class CameraChannel(
    val channelNumber: Int,
    val name: String,
    val mainStreamUrl: String,
    val subStreamUrl: String,
    val snapshotUrl: String? = null,
    val isOnline: Boolean = true,
    val supportsPtz: Boolean = false
) {
    fun streamUrl(quality: StreamQuality): String {
        return when (quality) {
            StreamQuality.MAIN -> mainStreamUrl
            StreamQuality.SUB -> subStreamUrl
        }
    }
}

data class DvrSession(
    val config: DvrConnectionConfig,
    val deviceModel: String,
    val serialNumber: String?,
    val httpApiAvailable: Boolean,
    val connectionMode: ConnectionMode,
    val channels: List<CameraChannel>,
    val isOfflineFallback: Boolean = false
)

@Serializable
enum class MotionDetectionCategory(val label: String) {
    HUMAN("Human"),
    VEHICLE("Vehicle / Motor"),
    ANIMAL("Animal"),
    GENERAL("Motion")
}

@Serializable
data class MotionAlertEvent(
    val channelNumber: Int,
    val channelName: String,
    val detectionType: String = MotionDetectionCategory.GENERAL.label,
    val timestampMs: Long = System.currentTimeMillis()
)

enum class DashboardTab(val label: String) {
    HOME("Home"),
    EVENTS("Events"),
    ME("Me")
}

enum class ChannelFilterTab(val label: String) {
    ALL("All"),
    FAVORITES("Favorites")
}

@Serializable
data class CameraWhistleSchedule(
    val enabled: Boolean = true,
    val startMinutes: Int = 0, // 0..0 = 24 Hours (Always) until customized per camera
    val endMinutes: Int = 0
) {
    fun isActiveAtMinute(minuteOfDay: Int): Boolean {
        if (!enabled) return false
        val safeMinute = ((minuteOfDay % 1440) + 1440) % 1440
        val start = ((startMinutes % 1440) + 1440) % 1440
        val end = ((endMinutes % 1440) + 1440) % 1440
        return when {
            start == end -> true // Same start & end means active 24 hours
            start < end -> safeMinute in start until end
            else -> safeMinute >= start || safeMinute < end // Overnight wrap e.g. 22:00 -> 06:00
        }
    }

    fun formattedWindow(): String {
        val start = ((startMinutes % 1440) + 1440) % 1440
        val end = ((endMinutes % 1440) + 1440) % 1440
        return if (start == end) {
            "24 Hours (Always)"
        } else {
            "${formatMinutes12h(start)} – ${formatMinutes12h(end)}"
        }
    }

    companion object {
        fun formatMinutes12h(totalMinutes: Int): String {
            val safe = ((totalMinutes % 1440) + 1440) % 1440
            val hour24 = safe / 60
            val minute = safe % 60
            val amPm = if (hour24 < 12) "AM" else "PM"
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            return "$hour12:${minute.toString().padStart(2, '0')} $amPm"
        }
    }
}

@Serializable
enum class CameraLightMode(val label: String, val shortLabel: String) {
    INTELLIGENT(label = "Intelligent Mode • Auto", shortLabel = "Intelligent: Auto"),
    WHITE_LED_ON(label = "White Light • Enable", shortLabel = "White: Enable"),
    WHITE_LED_AUTO(label = "White Light • Auto", shortLabel = "White: Auto"),
    OFF(label = "White Light • Disable", shortLabel = "White: Disable"),
    IR_NIGHT_VISION(label = "IR Mode • Enable", shortLabel = "IR: Enable"),
    IR_AUTO(label = "IR Mode • Auto", shortLabel = "IR: Auto"),
    IR_DISABLE(label = "IR Mode • Disable", shortLabel = "IR: Disable"),
    AUTO(label = "Auto (DVR Default)", shortLabel = "Auto")
}

@Serializable
enum class MotionSensitivity(
    val label: String,
    val sliderIndex: Int,
    val requiredGeneralPolls: Int,
    val requiredAnimalPolls: Int,
    val dahuaLevel: Int,
    val dahuaThreshold: Int,
    val description: String
) {
    LOW(
        label = "Low",
        sliderIndex = 0,
        requiredGeneralPolls = 3,
        requiredAnimalPolls = 2,
        dahuaLevel = 2,
        dahuaThreshold = 35,
        description = "Strict noise filter — ignores wind-blown trees, shadows & flying insects (3-poll confirmation)"
    ),
    MEDIUM(
        label = "Medium",
        sliderIndex = 1,
        requiredGeneralPolls = 2,
        requiredAnimalPolls = 1,
        dahuaLevel = 4,
        dahuaThreshold = 18,
        description = "Balanced — filters brief insects & single-frame tree sway (2-poll confirmation)"
    ),
    HIGH(
        label = "High",
        sliderIndex = 2,
        requiredGeneralPolls = 1,
        requiredAnimalPolls = 1,
        dahuaLevel = 6,
        dahuaThreshold = 5,
        description = "Maximum sensitivity — alerts immediately on any motion event"
    );

    fun requiredPollsFor(
        category: MotionDetectionCategory,
        filterBriefGeneralMotion: Boolean = true
    ): Int = when (category) {
        MotionDetectionCategory.GENERAL -> when (this) {
            LOW -> requiredGeneralPolls
            MEDIUM -> if (filterBriefGeneralMotion) requiredGeneralPolls else 1
            HIGH -> 1
        }
        MotionDetectionCategory.ANIMAL -> requiredAnimalPolls
        MotionDetectionCategory.HUMAN,
        MotionDetectionCategory.VEHICLE -> 1
    }

    companion object {
        fun fromSliderValue(value: Float): MotionSensitivity {
            return when (kotlin.math.round(value).toInt().coerceIn(0, 2)) {
                0 -> LOW
                1 -> MEDIUM
                else -> HIGH
            }
        }
    }
}

@Serializable
data class AppSettings(
    val pushNotificationsEnabled: Boolean = true,
    val toastAlertsEnabled: Boolean = true,
    val autoStartMotionPolling: Boolean = true,
    val pollIntervalSeconds: Int = 5,
    val alertCooldownSeconds: Int = 60,
    val motionSensitivity: MotionSensitivity = MotionSensitivity.MEDIUM,
    val filterBriefGeneralMotion: Boolean = true,
    val detectHuman: Boolean = true,
    val detectVehicle: Boolean = true,
    val detectAnimal: Boolean = true,
    val detectGeneralMotion: Boolean = false,
    val mutedMotionChannels: Set<Int> = emptySet(),
    val emergencyWhistleEnabled: Boolean = false,
    val pinQuadMenu: Boolean = false,
    val perCameraWhistleSchedules: Map<Int, CameraWhistleSchedule> = emptyMap(),
    val perCameraLightModes: Map<Int, CameraLightMode> = emptyMap(),
    val masterVolume: Float = 1.0f, // 0.0f..2.0f (1.0f..2.0f uses LoudnessEnhancer boost)
    val isMuted: Boolean = false,
    val perChannelVolume: Map<Int, Float> = emptyMap(),
    val favoriteChannels: Set<Int> = emptySet()
) {
    fun effectiveVolumeFor(channelNumber: Int?): Float {
        if (isMuted) return 0f
        return if (channelNumber != null) {
            (perChannelVolume[channelNumber] ?: masterVolume).coerceIn(0f, 2.0f)
        } else {
            masterVolume.coerceIn(0f, 2.0f)
        }
    }

    fun isChannelMotionMuted(channelNumber: Int): Boolean = channelNumber in mutedMotionChannels

    fun whistleScheduleFor(channelNumber: Int): CameraWhistleSchedule {
        return perCameraWhistleSchedules[channelNumber] ?: CameraWhistleSchedule()
    }

    fun shouldTriggerWhistle(channelNumber: Int, minuteOfDay: Int): Boolean {
        if (!emergencyWhistleEnabled) return false
        return whistleScheduleFor(channelNumber).isActiveAtMinute(minuteOfDay)
    }

    fun lightModeFor(channelNumber: Int): CameraLightMode {
        return perCameraLightModes[channelNumber] ?: CameraLightMode.AUTO
    }
}

sealed interface ConnectionUiState {
    data object Idle : ConnectionUiState
    data class Connecting(val stage: String) : ConnectionUiState
    data class Connected(val session: DvrSession) : ConnectionUiState
    data class Error(
        val message: String,
        val detail: String? = null,
        val canSaveOffline: Boolean = false
    ) : ConnectionUiState
}
