package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.CameraChannel
import com.example.data.CameraLightMode
import com.example.ui.theme.TvLiveEmerald
import com.example.ui.theme.TvPrimary
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceElevated
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvWarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CameraLightSettingsCard(
    settings: AppSettings,
    activeChannels: List<CameraChannel>,
    fallbackChannelCount: Int,
    busyChannels: Set<Int>,
    onSetCameraLightMode: (channelNumber: Int, mode: CameraLightMode) -> Unit,
    onSetAllCamerasLightMode: (channelNumbers: List<Int>, mode: CameraLightMode) -> Unit,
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
                imageVector = Icons.Rounded.Lightbulb,
                contentDescription = null,
                tint = TvPrimary,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Camera Light Control",
                    style = MaterialTheme.typography.titleMedium,
                    color = TvPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Control White LED, IR Night Vision, Intelligent (IR idle → White LED on Human at night), Auto, or Off",
                    style = MaterialTheme.typography.bodySmall,
                    color = TvTextSecondary
                )
            }
        }

        Text(
            text = "All Cameras Quick Control",
            style = MaterialTheme.typography.labelLarge,
            color = TvTextPrimary,
            fontWeight = FontWeight.SemiBold
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val allNumbers = displayChannels.map { it.first }
            CameraLightMode.entries.forEach { mode ->
                TvActionChip(
                    label = "All: ${mode.shortLabel}",
                    icon = modeIcon(mode),
                    highlightAmber = mode == CameraLightMode.WHITE_LED_ON,
                    onClick = { onSetAllCamerasLightMode(allNumbers, mode) },
                    modifier = Modifier.testTag("camera_light_all_${mode.name.lowercase()}")
                )
            }
        }

        Text(
            text = "Per-Camera Lighting Mode",
            style = MaterialTheme.typography.labelLarge,
            color = TvTextPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 4.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            displayChannels.forEach { (chNumber, chName) ->
                val activeMode = settings.lightModeFor(chNumber)
                val isBusy = chNumber in busyChannels
                val chTitle = "CH ${chNumber.toString().padStart(2, '0')} • $chName"

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(TvSurfaceElevated)
                        .padding(14.dp),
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
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = null,
                                tint = when (activeMode) {
                                    CameraLightMode.WHITE_LED_ON -> TvWarningAmber
                                    CameraLightMode.INTELLIGENT -> TvLiveEmerald
                                    CameraLightMode.IR_NIGHT_VISION, CameraLightMode.AUTO -> TvPrimary
                                    CameraLightMode.OFF -> TvTextSecondary
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = chTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TvTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Mode: ${activeMode.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = when (activeMode) {
                                        CameraLightMode.WHITE_LED_ON -> TvWarningAmber
                                        CameraLightMode.INTELLIGENT, CameraLightMode.AUTO -> TvLiveEmerald
                                        CameraLightMode.IR_NIGHT_VISION -> TvPrimary
                                        CameraLightMode.OFF -> TvTextSecondary
                                    }
                                )
                            }
                        }

                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = TvPrimary
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CameraLightMode.entries.forEach { mode ->
                            val selected = activeMode == mode
                            TvActionChip(
                                label = mode.shortLabel,
                                icon = modeIcon(mode),
                                selected = selected && mode != CameraLightMode.WHITE_LED_ON,
                                highlightAmber = selected && mode == CameraLightMode.WHITE_LED_ON,
                                onClick = { onSetCameraLightMode(chNumber, mode) },
                                modifier = Modifier.testTag("camera_light_${chNumber}_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun modeIcon(mode: CameraLightMode): ImageVector = when (mode) {
    CameraLightMode.INTELLIGENT -> Icons.Rounded.AutoAwesome
    CameraLightMode.WHITE_LED_ON -> Icons.Rounded.WbSunny
    CameraLightMode.IR_NIGHT_VISION -> Icons.Rounded.NightsStay
    CameraLightMode.AUTO -> Icons.Rounded.AutoMode
    CameraLightMode.OFF -> Icons.Rounded.FlashOff
}
