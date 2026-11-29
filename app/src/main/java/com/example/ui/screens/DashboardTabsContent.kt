package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import com.example.data.AppSettings
import com.example.data.DvrSession
import com.example.data.MotionAlertEvent
import com.example.ui.audio.SystemVolumeState
import com.example.ui.components.LiveStatusBadge
import com.example.ui.components.TvActionChip
import com.example.ui.theme.TvBackground
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvErrorCrimson
import com.example.ui.theme.TvPrimary
import com.example.ui.theme.TvPrimaryContainer
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceElevated
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvWarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun EventsTabContent(
    isMotionMonitoring: Boolean,
    motionStatusMessage: String?,
    recentAlerts: List<MotionAlertEvent>,
    appSettings: AppSettings = AppSettings(),
    onToggleMotionMonitoring: () -> Unit,
    onSetDetectHuman: (Boolean) -> Unit = {},
    onSetDetectAnimal: (Boolean) -> Unit = {},
    onSetDetectVehicle: (Boolean) -> Unit = {},
    onSetDetectGeneralMotion: (Boolean) -> Unit = {},
    onSetFilterBriefGeneralMotion: (Boolean) -> Unit = {},
    onCycleAlertCooldown: () -> Unit = {},
    onTestNotification: () -> Boolean,
    onClearAlerts: () -> Unit,
    onOpenChannel: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val timeFormat = remember { SimpleDateFormat("hh:mm:ss a • MMM d", Locale.getDefault()) }
    var hasNotificationPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            onTestNotification()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Events",
                style = MaterialTheme.typography.headlineSmall,
                color = TvTextPrimary,
                fontWeight = FontWeight.SemiBold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TvActionChip(
                    label = if (isMotionMonitoring) "Monitoring On" else "Paused",
                    icon = if (isMotionMonitoring) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                    selected = isMotionMonitoring,
                    onClick = onToggleMotionMonitoring,
                    modifier = Modifier.testTag("events_toggle_monitor_button")
                )
                TvActionChip(
                    label = "Test Alert",
                    icon = Icons.Rounded.NotificationsActive,
                    onClick = {
                        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            val posted = onTestNotification()
                            if (!posted) {
                                Toast.makeText(
                                    context,
                                    "Enable Push Notifications in Settings to show system alerts",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    modifier = Modifier.testTag("events_test_alert_button")
                )
                if (recentAlerts.isNotEmpty()) {
                    TvActionChip(
                        label = "Clear",
                        icon = Icons.Rounded.DeleteSweep,
                        onClick = onClearAlerts,
                        modifier = Modifier.testTag("events_clear_button")
                    )
                }
            }
        }

        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TvWarningAmber.copy(alpha = 0.16f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Notification permission is required for Push Alerts on Android.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TvWarningAmber,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                TvActionChip(
                    label = "Allow",
                    selected = true,
                    onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                )
            }
        }

        // Status Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(TvSurface)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                LiveStatusBadge(
                    label = if (isMotionMonitoring) "Motion Polling Active" else "Motion Polling Paused",
                    isLive = isMotionMonitoring
                )
                if (!motionStatusMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = motionStatusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = TvTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            TvActionChip(
                label = "Alert Rules",
                icon = Icons.Rounded.Settings,
                onClick = onOpenSettings
            )
        }

        // Smart AI Detection Filter Chips (Human, Animal, Vehicle/Motor, General)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                TvActionChip(
                    label = "Human",
                    icon = Icons.Rounded.DirectionsWalk,
                    selected = appSettings.detectHuman,
                    onClick = { onSetDetectHuman(!appSettings.detectHuman) },
                    modifier = Modifier.testTag("filter_human_chip")
                )
            }
            item {
                TvActionChip(
                    label = "Animal",
                    icon = Icons.Rounded.Pets,
                    selected = appSettings.detectAnimal,
                    onClick = { onSetDetectAnimal(!appSettings.detectAnimal) },
                    modifier = Modifier.testTag("filter_animal_chip")
                )
            }
            item {
                TvActionChip(
                    label = "Vehicle / Motor",
                    icon = Icons.Rounded.DirectionsCar,
                    selected = appSettings.detectVehicle,
                    onClick = { onSetDetectVehicle(!appSettings.detectVehicle) },
                    modifier = Modifier.testTag("filter_vehicle_chip")
                )
            }
            item {
                TvActionChip(
                    label = "General (Insects/Trees)",
                    icon = Icons.Rounded.Sensors,
                    selected = appSettings.detectGeneralMotion,
                    onClick = { onSetDetectGeneralMotion(!appSettings.detectGeneralMotion) },
                    modifier = Modifier.testTag("filter_general_motion_chip")
                )
            }
            item {
                TvActionChip(
                    label = if (appSettings.filterBriefGeneralMotion) "Anti-Insect: ON" else "Anti-Insect: OFF",
                    icon = Icons.Rounded.FilterAlt,
                    selected = appSettings.filterBriefGeneralMotion,
                    onClick = { onSetFilterBriefGeneralMotion(!appSettings.filterBriefGeneralMotion) },
                    modifier = Modifier.testTag("filter_anti_insect_chip")
                )
            }
            item {
                val cooldownLabel = if (appSettings.alertCooldownSeconds >= 60 && appSettings.alertCooldownSeconds % 60 == 0) {
                    "${appSettings.alertCooldownSeconds / 60}m"
                } else {
                    "${appSettings.alertCooldownSeconds}s"
                }
                TvActionChip(
                    label = "Cooldown: $cooldownLabel",
                    icon = Icons.Rounded.Timer,
                    selected = true,
                    onClick = onCycleAlertCooldown,
                    modifier = Modifier.testTag("events_cooldown_chip")
                )
            }
        }

        if (recentAlerts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(TvSurface)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsNone,
                        contentDescription = null,
                        tint = TvPrimary,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "No motion events recorded",
                        style = MaterialTheme.typography.titleMedium,
                        color = TvTextPrimary
                    )
                    Text(
                        text = "When your Dahua DVR detects camera motion, alerts appear here and notify you automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TvTextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(
                    items = recentAlerts,
                    key = { "${it.channelNumber}_${it.timestampMs}" }
                ) { alert ->
                    Surface(
                        onClick = { onOpenChannel(alert.channelNumber) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = TvSurface,
                            contentColor = TvTextPrimary,
                            focusedContainerColor = TvSurfaceElevated,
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
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(TvWarningAmber.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = TvWarningAmber,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "CH ${alert.channelNumber.toString().padStart(2, '0')} • ${alert.channelName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TvTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${alert.detectionType} Detected • ${timeFormat.format(Date(alert.timestampMs))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TvTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Watch live",
                                tint = TvPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MeTabContent(
    session: DvrSession?,
    appSettings: AppSettings,
    systemVolume: SystemVolumeState,
    onSetPushNotifications: (Boolean) -> Unit,
    onSetToastAlerts: (Boolean) -> Unit,
    onStepMasterVolume: (Float) -> Unit,
    onToggleMasterMute: () -> Unit,
    onAddDevice: () -> Unit,
    onOpenSettings: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onSetPushNotifications(granted)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Me",
            style = MaterialTheme.typography.headlineSmall,
            color = TvTextPrimary,
            fontWeight = FontWeight.SemiBold
        )

        // Connected DVR Card (or Add Device Prompt)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(TvSurface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (session != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(TvPrimaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Router,
                            contentDescription = null,
                            tint = TvPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.config.displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = TvTextPrimary
                        )
                        Text(
                            text = "${session.deviceModel} • ${session.config.host}:${session.config.devicePort}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TvTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    LiveStatusBadge(label = "${session.channels.size} CH", isLive = !session.isOfflineFallback)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TvActionChip(
                        label = "Add / Switch DVR",
                        icon = Icons.Rounded.AddCircleOutline,
                        onClick = onAddDevice,
                        modifier = Modifier.weight(1f)
                    )
                    TvActionChip(
                        label = "Disconnect",
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        onClick = onDisconnect,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(TvSurfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Router,
                            contentDescription = null,
                            tint = TvTextSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "No DVR or NVR connected",
                            style = MaterialTheme.typography.titleMedium,
                            color = TvTextPrimary
                        )
                        Text(
                            text = "Scan your local network or enter an IP address to add cameras.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TvTextSecondary
                        )
                    }
                }

                TvActionChip(
                    label = "Add / Scan Local NVR",
                    icon = Icons.Rounded.AddCircleOutline,
                    selected = true,
                    onClick = onAddDevice,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Quick Notification & Volume Settings Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(TvSurface)
        ) {
            MeToggleItem(
                title = "Push Notifications",
                subtitle = if (appSettings.pushNotificationsEnabled) "System motion alerts enabled" else "Push notifications muted",
                icon = if (appSettings.pushNotificationsEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                checked = appSettings.pushNotificationsEnabled,
                onToggle = {
                    val target = !appSettings.pushNotificationsEnabled
                    if (target &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onSetPushNotifications(target)
                    }
                },
                modifier = Modifier.testTag("me_push_toggle")
            )

            HorizontalDivider(thickness = 0.75.dp, color = TvBorderSubtle.copy(alpha = 0.5f), modifier = Modifier.padding(start = 16.dp))

            MeToggleItem(
                title = "TV / Screen Toast Alerts",
                subtitle = "Pop-up motion toast when cameras trigger",
                icon = Icons.Rounded.Tv,
                checked = appSettings.toastAlertsEnabled,
                onToggle = { onSetToastAlerts(!appSettings.toastAlertsEnabled) },
                modifier = Modifier.testTag("me_toast_toggle")
            )

            HorizontalDivider(thickness = 0.75.dp, color = TvBorderSubtle.copy(alpha = 0.5f), modifier = Modifier.padding(start = 16.dp))

            // Quick Audio & Deep Volume Control Row
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (appSettings.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = TvPrimary
                        )
                        Column {
                            Text(
                                text = "Deep Volume & Media Audio",
                                style = MaterialTheme.typography.titleSmall,
                                color = TvTextPrimary
                            )
                            Text(
                                text = "Stream ${if (appSettings.isMuted) "Muted" else "${(appSettings.masterVolume * 100).roundToInt()}%"} • Device ${systemVolume.percent}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = TvTextSecondary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TvActionChip(
                        label = "-20%",
                        onClick = { onStepMasterVolume(-0.20f) },
                        modifier = Modifier.weight(1f)
                    )
                    TvActionChip(
                        label = if (appSettings.isMuted) "Unmute" else "Mute",
                        selected = appSettings.isMuted,
                        onClick = onToggleMasterMute,
                        modifier = Modifier.weight(1f)
                    )
                    TvActionChip(
                        label = "+20%",
                        onClick = { onStepMasterVolume(0.20f) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider(thickness = 0.75.dp, color = TvBorderSubtle.copy(alpha = 0.5f), modifier = Modifier.padding(start = 16.dp))

            Surface(
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("me_full_settings_button"),
                shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = TvSurface,
                    contentColor = TvTextPrimary,
                    focusedContainerColor = TvSurfaceElevated,
                    focusedContentColor = Color.White
                ),
                border = ClickableSurfaceDefaults.border(
                    focusedBorder = Border(BorderStroke(2.dp, TvPrimary), shape = RoundedCornerShape(14.dp))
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = TvPrimary
                        )
                        Text(
                            text = "Full Audio Calibration & Alert Settings",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = TvTextSecondary
                    )
                }
            }
        }

        // Security at Fingertips footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = TvBorderSubtle.copy(alpha = 0.5f))
            Text(
                text = "Security at Fingertips",
                style = MaterialTheme.typography.labelMedium,
                color = TvTextMuted
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = TvBorderSubtle.copy(alpha = 0.5f))
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun MeToggleItem(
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
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(4.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = TvSurface,
            contentColor = TvTextPrimary,
            focusedContainerColor = TvSurfaceElevated,
            focusedContentColor = Color.White
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(BorderStroke(2.dp, TvPrimary), shape = RoundedCornerShape(8.dp))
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) TvPrimary else TvTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(text = title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TvTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
