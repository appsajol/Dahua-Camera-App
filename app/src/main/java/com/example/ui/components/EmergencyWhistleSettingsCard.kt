package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor as TvLocalContentColor
import androidx.tv.material3.Surface
import com.example.data.AppSettings
import com.example.data.CameraChannel
import com.example.data.CameraWhistleSchedule
import com.example.ui.theme.TvBackground
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvErrorCrimson
import com.example.ui.theme.TvLiveEmerald
import com.example.ui.theme.TvPrimary
import com.example.ui.theme.TvPrimaryContainer
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceElevated
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvWarningAmber

private data class TimeEditTarget(
    val channelNumber: Int,
    val channelTitle: String,
    val isStartTime: Boolean,
    val initialMinutes: Int
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmergencyWhistleSettingsCard(
    settings: AppSettings,
    activeChannels: List<CameraChannel>,
    fallbackChannelCount: Int,
    isWhistlePlaying: Boolean,
    onSetMasterWhistleEnabled: (Boolean) -> Unit,
    onSetCameraWhistleEnabled: (channelNumber: Int, enabled: Boolean) -> Unit,
    onSetCameraWhistleWindow: (channelNumber: Int, startMinutes: Int, endMinutes: Int) -> Unit,
    onApplyWindowToAll: (channelNumbers: List<Int>, startMinutes: Int, endMinutes: Int) -> Unit,
    onToggleTestWhistle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayChannels = remember(activeChannels, fallbackChannelCount) {
        if (activeChannels.isNotEmpty()) {
            activeChannels.map { it.channelNumber to it.name }
        } else {
            val count = fallbackChannelCount.coerceIn(4, 16)
            (1..count).map { ch -> ch to "Camera ${ch.toString().padStart(2, '0')}" }
        }
    }

    var editingTarget by remember { mutableStateOf<TimeEditTarget?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(TvSurface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Campaign,
                contentDescription = null,
                tint = TvWarningAmber,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Emergency Whistle Alarm",
                    style = MaterialTheme.typography.titleMedium,
                    color = TvWarningAmber,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Loud alarm-channel whistle when a camera triggers motion in its active schedule",
                    style = MaterialTheme.typography.bodySmall,
                    color = TvTextSecondary
                )
            }
        }

        // Master Emergency Whistle Toggle
        Surface(
            onClick = { onSetMasterWhistleEnabled(!settings.emergencyWhistleEnabled) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("emergency_whistle_master_toggle"),
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = TvSurfaceElevated,
                contentColor = TvTextPrimary,
                focusedContainerColor = TvSurfaceVariant,
                focusedContentColor = Color.White
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border(
                    BorderStroke(
                        1.dp,
                        if (settings.emergencyWhistleEnabled) TvWarningAmber.copy(alpha = 0.7f) else TvBorderSubtle
                    ),
                    shape = RoundedCornerShape(12.dp)
                ),
                focusedBorder = Border(BorderStroke(2.5.dp, TvPrimary), shape = RoundedCornerShape(12.dp))
            )
        ) {
            val resolvedColor = TvLocalContentColor.current
            CompositionLocalProvider(LocalContentColor provides resolvedColor) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = "Motion Emergency Whistle",
                            style = MaterialTheme.typography.titleSmall,
                            color = resolvedColor
                        )
                        Text(
                            text = if (settings.emergencyWhistleEnabled) {
                                "Armed — whistle sounds during each camera's active schedule"
                            } else {
                                "Off — only push/toast alerts will trigger"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TvTextSecondary
                        )
                    }

                    Switch(
                        checked = settings.emergencyWhistleEnabled,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = TvBackground,
                            checkedTrackColor = TvWarningAmber,
                            uncheckedThumbColor = TvTextSecondary,
                            uncheckedTrackColor = TvPrimaryContainer.copy(alpha = 0.4f)
                        )
                    )
                }
            }
        }

        // Test / Stop Whistle Button + Quick Global Presets
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TvActionChip(
                label = if (isWhistlePlaying) "Stop Whistle Sound" else "Test Whistle Sound",
                icon = if (isWhistlePlaying) Icons.Rounded.StopCircle else Icons.Rounded.VolumeUp,
                selected = !isWhistlePlaying,
                highlightAmber = isWhistlePlaying,
                onClick = onToggleTestWhistle,
                modifier = Modifier.testTag("test_whistle_button")
            )

            TvActionChip(
                label = "All: Night (10 PM–6 AM)",
                icon = Icons.Rounded.AccessTime,
                onClick = {
                    onApplyWindowToAll(
                        displayChannels.map { it.first },
                        22 * 60,
                        6 * 60
                    )
                },
                modifier = Modifier.testTag("whistle_preset_night_all")
            )

            TvActionChip(
                label = "All: 24 Hours",
                icon = Icons.Rounded.Check,
                onClick = {
                    onApplyWindowToAll(
                        displayChannels.map { it.first },
                        0,
                        0
                    )
                },
                modifier = Modifier.testTag("whistle_preset_24h_all")
            )
        }

        Text(
            text = "Per-Camera Alarm Schedule",
            style = MaterialTheme.typography.labelLarge,
            color = TvTextPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 4.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            displayChannels.forEach { (chNumber, chName) ->
                val schedule = settings.whistleScheduleFor(chNumber)
                val is24Hours = (schedule.startMinutes % 1440) == (schedule.endMinutes % 1440)
                val chTitle = "CH ${chNumber.toString().padStart(2, '0')} • $chName"

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(TvSurfaceElevated)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { onSetCameraWhistleEnabled(chNumber, !schedule.enabled) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whistle_camera_toggle_$chNumber"),
                        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = Color.Transparent,
                            contentColor = TvTextPrimary,
                            focusedContainerColor = TvSurfaceVariant,
                            focusedContentColor = Color.White
                        ),
                        border = ClickableSurfaceDefaults.border(
                            focusedBorder = Border(BorderStroke(2.dp, TvPrimary), shape = RoundedCornerShape(10.dp))
                        )
                    ) {
                        val rowTextColor = TvLocalContentColor.current
                        CompositionLocalProvider(LocalContentColor provides rowTextColor) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Videocam,
                                        contentDescription = null,
                                        tint = if (schedule.enabled && settings.emergencyWhistleEnabled) TvWarningAmber else TvTextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = chTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = rowTextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (schedule.enabled) {
                                                "Active Window: ${schedule.formattedWindow()}"
                                            } else {
                                                "Whistle disabled for this camera"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (schedule.enabled) TvLiveEmerald else TvTextSecondary
                                        )
                                    }
                                }

                                Switch(
                                    checked = schedule.enabled,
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

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TimeSlotChip(
                            prefix = "From",
                            timeText = CameraWhistleSchedule.formatMinutes12h(schedule.startMinutes),
                            enabled = schedule.enabled,
                            onClick = {
                                editingTarget = TimeEditTarget(
                                    channelNumber = chNumber,
                                    channelTitle = chTitle,
                                    isStartTime = true,
                                    initialMinutes = schedule.startMinutes
                                )
                            },
                            modifier = Modifier.testTag("whistle_start_time_$chNumber")
                        )

                        TimeSlotChip(
                            prefix = "To",
                            timeText = CameraWhistleSchedule.formatMinutes12h(schedule.endMinutes),
                            enabled = schedule.enabled,
                            onClick = {
                                editingTarget = TimeEditTarget(
                                    channelNumber = chNumber,
                                    channelTitle = chTitle,
                                    isStartTime = false,
                                    initialMinutes = schedule.endMinutes
                                )
                            },
                            modifier = Modifier.testTag("whistle_end_time_$chNumber")
                        )

                        TvActionChip(
                            label = if (is24Hours) "24h: ON" else "24h",
                            selected = is24Hours && schedule.enabled,
                            onClick = {
                                if (is24Hours) {
                                    onSetCameraWhistleWindow(chNumber, 22 * 60, 6 * 60)
                                } else {
                                    onSetCameraWhistleWindow(chNumber, 0, 0)
                                }
                            },
                            modifier = Modifier.testTag("whistle_24h_toggle_$chNumber")
                        )
                    }
                }
            }
        }
    }

    editingTarget?.let { target ->
        val currentSchedule = settings.whistleScheduleFor(target.channelNumber)
        WhistleTimePickerDialog(
            title = "${target.channelTitle} • ${if (target.isStartTime) "Start Time (From)" else "End Time (To)"}",
            initialMinutes = target.initialMinutes,
            onDismiss = { editingTarget = null },
            onSave = { chosenMinutes ->
                if (target.isStartTime) {
                    onSetCameraWhistleWindow(
                        target.channelNumber,
                        chosenMinutes,
                        currentSchedule.endMinutes
                    )
                } else {
                    onSetCameraWhistleWindow(
                        target.channelNumber,
                        currentSchedule.startMinutes,
                        chosenMinutes
                    )
                }
                editingTarget = null
            }
        )
    }
}

@Composable
private fun TimeSlotChip(
    prefix: String,
    timeText: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (enabled) Color(0xFF0C4A6E) else TvSurface,
            contentColor = if (enabled) Color(0xFFBAE6FD) else TvTextSecondary,
            focusedContainerColor = TvPrimary,
            focusedContentColor = Color(0xFF041B29)
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                BorderStroke(1.dp, if (enabled) TvPrimary.copy(alpha = 0.7f) else TvBorderSubtle),
                shape = RoundedCornerShape(12.dp)
            ),
            focusedBorder = Border(BorderStroke(2.5.dp, Color.White), shape = RoundedCornerShape(12.dp))
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f)
    ) {
        val resolvedColor = TvLocalContentColor.current
        CompositionLocalProvider(LocalContentColor provides resolvedColor) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccessTime,
                    contentDescription = null,
                    tint = resolvedColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "$prefix: $timeText",
                    style = MaterialTheme.typography.labelLarge,
                    color = resolvedColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WhistleTimePickerDialog(
    title: String,
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var totalMinutes by remember(initialMinutes) {
        mutableIntStateOf(((initialMinutes % 1440) + 1440) % 1440)
    }

    val hour24 = totalMinutes / 60
    val minute = totalMinutes % 60
    val isPm = hour24 >= 12
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(TvSurface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TvPrimary,
                fontWeight = FontWeight.SemiBold
            )

            // Large Digital Time Display
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TvSurfaceElevated)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = CameraWhistleSchedule.formatMinutes12h(totalMinutes),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            // Hour / Minute / AM-PM Stepper Row (TV Remote D-pad & Mobile Friendly)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Hour Stepper
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Hour", style = MaterialTheme.typography.labelMedium, color = TvTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        TvActionChip(
                            label = "-1h",
                            icon = Icons.Rounded.Remove,
                            onClick = { totalMinutes = ((totalMinutes - 60) % 1440 + 1440) % 1440 }
                        )
                        Text(
                            text = hour12.toString().padStart(2, '0'),
                            style = MaterialTheme.typography.titleMedium,
                            color = TvTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        TvActionChip(
                            label = "+1h",
                            icon = Icons.Rounded.Add,
                            onClick = { totalMinutes = (totalMinutes + 60) % 1440 }
                        )
                    }
                }

                // Minute Stepper (5 min)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Min", style = MaterialTheme.typography.labelMedium, color = TvTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        TvActionChip(
                            label = "-5m",
                            icon = Icons.Rounded.Remove,
                            onClick = {
                                val nextMin = (minute - 5 + 60) % 60
                                totalMinutes = hour24 * 60 + nextMin
                            }
                        )
                        Text(
                            text = minute.toString().padStart(2, '0'),
                            style = MaterialTheme.typography.titleMedium,
                            color = TvTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        TvActionChip(
                            label = "+5m",
                            icon = Icons.Rounded.Add,
                            onClick = {
                                val nextMin = (minute + 5) % 60
                                totalMinutes = hour24 * 60 + nextMin
                            }
                        )
                    }
                }
            }

            // AM / PM + Quick Presets
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TvActionChip(
                    label = if (isPm) "Switch to AM" else "Switch to PM",
                    selected = true,
                    onClick = { totalMinutes = (totalMinutes + 720) % 1440 }
                )
                TvActionChip(label = "6:00 AM", onClick = { totalMinutes = 6 * 60 })
                TvActionChip(label = "8:00 AM", onClick = { totalMinutes = 8 * 60 })
                TvActionChip(label = "6:00 PM", onClick = { totalMinutes = 18 * 60 })
                TvActionChip(label = "10:00 PM", onClick = { totalMinutes = 22 * 60 })
                TvActionChip(label = "11:00 PM", onClick = { totalMinutes = 23 * 60 })
                TvActionChip(label = "12:00 AM", onClick = { totalMinutes = 0 })
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvActionChip(
                    label = "Cancel",
                    onClick = onDismiss
                )
                TvPrimaryButton(
                    text = "Save Time",
                    icon = Icons.Rounded.Check,
                    onClick = { onSave(totalMinutes) },
                    modifier = Modifier.testTag("save_whistle_time_button")
                )
            }
        }
    }
}
