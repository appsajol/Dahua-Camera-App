package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import com.example.data.AppSettings
import com.example.data.CameraChannel
import com.example.data.CameraLightMode
import com.example.data.MotionSensitivity
import com.example.ui.components.CameraLightSettingsCard
import com.example.ui.components.EmergencyWhistleSettingsCard
import com.example.ui.components.TvActionChip
import com.example.ui.theme.TvBackground
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvLiveEmerald
import com.example.ui.theme.TvPrimary
import com.example.ui.theme.TvPrimaryContainer
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceElevated
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvWarningAmber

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
    BackHandler { onBack() }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val initialButtonFocusRequester = remember { FocusRequester() }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onSetPushNotifications(granted)
    }

    LaunchedEffect(Unit) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        runCatching { initialButtonFocusRequester.requestFocus() }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(TvBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isTvWide = maxWidth >= 820.dp
        val isCompact = maxWidth < 680.dp
        val horizontalPadding = if (isCompact) 16.dp else 32.dp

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
                    .widthIn(max = 1240.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(TvSurface)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Settings",
                        style = if (isCompact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                        color = TvTextPrimary
                    )
                    Text(
                        text = "Smart motion sensitivity, notifications, emergency whistle, and camera light control",
                        style = MaterialTheme.typography.bodySmall,
                        color = TvTextSecondary
                    )
                }

                TvActionChip(
                    label = "Back",
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    onClick = onBack,
                    modifier = Modifier
                        .focusRequester(initialButtonFocusRequester)
                        .testTag("settings_back_button")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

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

            if (isTvWide) {
                // Two-pane TV Compose layout for D-pad remote ergonomics
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1240.dp)
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.48f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        NotificationsSettingsCard(
                            settings = settings,
                            activeChannels = activeChannels,
                            fallbackChannelCount = fallbackChannelCount,
                            isMotionMonitoringActive = isMotionMonitoringActive,
                            motionStatusMessage = motionStatusMessage,
                            onTogglePush = requestPushToggle,
                            onSetToastAlerts = onSetToastAlerts,
                            onToggleMute = onToggleMute,
                            onSetDetectHuman = onSetDetectHuman,
                            onSetDetectAnimal = onSetDetectAnimal,
                            onSetDetectVehicle = onSetDetectVehicle,
                            onSetDetectGeneralMotion = onSetDetectGeneralMotion,
                            onSetMotionSensitivity = onSetMotionSensitivity,
                            onCycleAlertCooldown = onCycleAlertCooldown,
                            onToggleMutedMotionChannel = onToggleMutedMotionChannel
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.52f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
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
            } else {
                // Single-column scrollable layout for phones and narrow windows
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    NotificationsSettingsCard(
                        settings = settings,
                        activeChannels = activeChannels,
                        fallbackChannelCount = fallbackChannelCount,
                        isMotionMonitoringActive = isMotionMonitoringActive,
                        motionStatusMessage = motionStatusMessage,
                        onTogglePush = requestPushToggle,
                        onSetToastAlerts = onSetToastAlerts,
                        onToggleMute = onToggleMute,
                        onSetDetectHuman = onSetDetectHuman,
                        onSetDetectAnimal = onSetDetectAnimal,
                        onSetDetectVehicle = onSetDetectVehicle,
                        onSetDetectGeneralMotion = onSetDetectGeneralMotion,
                        onSetMotionSensitivity = onSetMotionSensitivity,
                        onCycleAlertCooldown = onCycleAlertCooldown,
                        onToggleMutedMotionChannel = onToggleMutedMotionChannel
                    )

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

                    CameraLightSettingsCard(
                        settings = settings,
                        activeChannels = activeChannels,
                        fallbackChannelCount = fallbackChannelCount,
                        busyChannels = lightCommandChannels,
                        onSetCameraLightMode = onSetCameraLightMode,
                        onSetAllCamerasLightMode = onSetAllCamerasLightMode
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotificationsSettingsCard(
    settings: AppSettings,
    activeChannels: List<CameraChannel>,
    fallbackChannelCount: Int,
    isMotionMonitoringActive: Boolean,
    motionStatusMessage: String?,
    onTogglePush: () -> Unit,
    onSetToastAlerts: (Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onSetDetectHuman: (Boolean) -> Unit,
    onSetDetectAnimal: (Boolean) -> Unit,
    onSetDetectVehicle: (Boolean) -> Unit,
    onSetDetectGeneralMotion: (Boolean) -> Unit,
    onSetMotionSensitivity: (MotionSensitivity) -> Unit,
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
            text = "Notifications & Smart Motion Detection",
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

        SettingsToggleRow(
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

        SettingsToggleRow(
            title = "On-Screen Toast Alerts",
            subtitle = "Show floating Toast notifications on TV & mobile on detection",
            icon = Icons.Rounded.Tv,
            checked = settings.toastAlertsEnabled,
            onToggle = { onSetToastAlerts(!settings.toastAlertsEnabled) },
            modifier = Modifier.testTag("toast_alerts_toggle")
        )

        SettingsToggleRow(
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

        SettingsToggleRow(
            title = "Human Detection (SMD)",
            subtitle = "Notify when a person is detected by Dahua Smart Motion",
            icon = Icons.Rounded.DirectionsWalk,
            checked = settings.detectHuman,
            onToggle = { onSetDetectHuman(!settings.detectHuman) },
            modifier = Modifier.testTag("detect_human_toggle")
        )

        SettingsToggleRow(
            title = "Animal Detection",
            subtitle = "Notify when an animal enters the camera view",
            icon = Icons.Rounded.Pets,
            checked = settings.detectAnimal,
            onToggle = { onSetDetectAnimal(!settings.detectAnimal) },
            modifier = Modifier.testTag("detect_animal_toggle")
        )

        SettingsToggleRow(
            title = "Motor / Vehicle Detection (SMD)",
            subtitle = "Notify when a car, motorcycle, or vehicle is detected",
            icon = Icons.Rounded.DirectionsCar,
            checked = settings.detectVehicle,
            onToggle = { onSetDetectVehicle(!settings.detectVehicle) },
            modifier = Modifier.testTag("detect_vehicle_toggle")
        )

        MotionSensitivitySliderCard(
            sensitivity = settings.motionSensitivity,
            onSelectSensitivity = onSetMotionSensitivity
        )

        SettingsToggleRow(
            title = "General Motion (Insects / Plants)",
            subtitle = "Keep OFF to block flying insects & swaying trees; turn ON only if DVR lacks SMD AI",
            icon = Icons.Rounded.Sensors,
            checked = settings.detectGeneralMotion,
            onToggle = { onSetDetectGeneralMotion(!settings.detectGeneralMotion) },
            modifier = Modifier.testTag("detect_general_motion_toggle")
        )

        Surface(
            onClick = onCycleAlertCooldown,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("alert_cooldown_button"),
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = TvSurfaceElevated,
                contentColor = TvTextPrimary,
                focusedContainerColor = TvSurfaceVariant,
                focusedContentColor = Color.White
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border(BorderStroke(1.dp, TvBorderSubtle), shape = RoundedCornerShape(12.dp)),
                focusedBorder = Border(BorderStroke(2.5.dp, TvPrimary), shape = RoundedCornerShape(12.dp))
            )
        ) {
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

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onToggle,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = TvSurfaceElevated,
            contentColor = TvTextPrimary,
            focusedContainerColor = TvSurfaceVariant,
            focusedContentColor = Color.White
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                BorderStroke(1.dp, if (checked) TvPrimary.copy(alpha = 0.5f) else TvBorderSubtle),
                shape = RoundedCornerShape(12.dp)
            ),
            focusedBorder = Border(BorderStroke(2.5.dp, TvPrimary), shape = RoundedCornerShape(12.dp))
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) TvPrimary else TvTextSecondary,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TvTextSecondary
                    )
                }
            }

            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = TvBackground,
                    checkedTrackColor = TvPrimary,
                    uncheckedThumbColor = TvTextSecondary,
                    uncheckedTrackColor = TvPrimaryContainer.copy(alpha = 0.4f)
                )
            )
        }
    }
}

@Composable
private fun MotionSensitivitySliderCard(
    sensitivity: MotionSensitivity,
    onSelectSensitivity: (MotionSensitivity) -> Unit
) {
    val accentColor = when (sensitivity) {
        MotionSensitivity.LOW -> TvLiveEmerald
        MotionSensitivity.MEDIUM -> TvPrimary
        MotionSensitivity.HIGH -> TvWarningAmber
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(TvSurfaceElevated)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Motion Detection Sensitivity",
                        style = MaterialTheme.typography.titleSmall,
                        color = TvTextPrimary
                    )
                    Text(
                        text = sensitivity.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TvTextSecondary
                    )
                }
            }

            Text(
                text = sensitivity.label,
                style = MaterialTheme.typography.titleSmall,
                color = accentColor,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        Slider(
            value = sensitivity.sliderIndex.toFloat(),
            onValueChange = { value ->
                val resolved = MotionSensitivity.fromSliderValue(value)
                if (resolved != sensitivity) {
                    onSelectSensitivity(resolved)
                }
            },
            valueRange = 0f..2f,
            steps = 1,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = TvSurfaceVariant,
                activeTickColor = TvBackground,
                inactiveTickColor = TvTextSecondary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("motion_sensitivity_slider")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MotionSensitivity.entries.forEach { level ->
                val selected = level == sensitivity
                TvActionChip(
                    label = level.label,
                    selected = selected && level != MotionSensitivity.HIGH,
                    highlightAmber = selected && level == MotionSensitivity.HIGH,
                    onClick = { onSelectSensitivity(level) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("motion_sensitivity_${level.name.lowercase()}")
                )
            }
        }
    }
}
