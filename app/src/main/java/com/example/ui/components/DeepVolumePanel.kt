package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.audio.SystemVolumeState
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvErrorCrimson
import com.example.ui.theme.TvLiveEmerald
import com.example.ui.theme.TvPrimary
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvWarningAmber
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeepVolumePanel(
    streamLabel: String,
    streamVolume: Float, // 0f..2f
    isStreamMuted: Boolean,
    hasAudioTrack: Boolean = true,
    systemVolume: SystemVolumeState,
    onStreamVolumeChange: (Float) -> Unit,
    onStepStreamVolume: (Float) -> Unit,
    onToggleStreamMute: () -> Unit,
    onResetChannelVolume: (() -> Unit)? = null,
    onSystemVolumeFractionChange: (Float) -> Unit,
    onStepSystemVolume: (Boolean) -> Unit,
    onToggleSystemMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val streamPercent = if (isStreamMuted) 0 else (streamVolume * 100f).roundToInt()
    val isBoosted = !isStreamMuted && streamVolume > 1.01f

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(TvSurface.copy(alpha = 0.96f))
            .border(1.dp, TvBorderSubtle, RoundedCornerShape(18.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Stream Audio Gain Header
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
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = if (isBoosted) TvWarningAmber else TvPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = streamLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = TvTextPrimary
                    )
                    Text(
                        text = when {
                            !hasAudioTrack -> "No audio track detected on this stream"
                            isStreamMuted -> "Stream muted"
                            isBoosted -> "Loudness boost active (+${((streamVolume - 1f) * 12).roundToInt()} dB)"
                            else -> "Standard RTSP audio gain"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isBoosted) TvWarningAmber else TvTextSecondary
                    )
                }
            }

            Text(
                text = if (isStreamMuted) "MUTED" else "$streamPercent%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = when {
                    isStreamMuted -> TvErrorCrimson
                    isBoosted -> TvWarningAmber
                    else -> TvPrimary
                }
            )
        }

        // Stream Volume Slider (0% - 200%)
        Slider(
            value = if (isStreamMuted) 0f else streamVolume.coerceIn(0f, 2f),
            onValueChange = onStreamVolumeChange,
            valueRange = 0f..2f,
            colors = SliderDefaults.colors(
                thumbColor = if (isBoosted) TvWarningAmber else TvPrimary,
                activeTrackColor = if (isBoosted) TvWarningAmber else TvPrimary,
                inactiveTrackColor = TvSurfaceVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stream_volume_slider")
        )

        // D-pad & Touch Quick Controls for Stream Volume
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TvActionChip(
                label = if (isStreamMuted) "Unmute" else "Mute",
                icon = if (isStreamMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeMute,
                selected = isStreamMuted,
                onClick = onToggleStreamMute,
                modifier = Modifier.testTag("stream_mute_button")
            )
            TvActionChip(
                label = "-15%",
                icon = Icons.AutoMirrored.Rounded.VolumeDown,
                onClick = { onStepStreamVolume(-0.15f) },
                modifier = Modifier.testTag("stream_vol_down_button")
            )
            TvActionChip(
                label = "+15%",
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                onClick = { onStepStreamVolume(+0.15f) },
                modifier = Modifier.testTag("stream_vol_up_button")
            )
            TvActionChip(
                label = "100%",
                selected = !isStreamMuted && streamPercent in 95..105,
                onClick = { onStreamVolumeChange(1.0f) }
            )
            TvActionChip(
                label = "Boost 160%",
                selected = !isStreamMuted && streamPercent >= 150,
                onClick = { onStreamVolumeChange(1.6f) },
                modifier = Modifier.testTag("stream_boost_button")
            )
            if (onResetChannelVolume != null) {
                TvActionChip(
                    label = "Reset CH",
                    icon = Icons.Rounded.RestartAlt,
                    onClick = onResetChannelVolume
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Device Hardware Media Volume (STREAM_MUSIC)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speaker,
                    contentDescription = null,
                    tint = TvLiveEmerald,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Device Media Volume (TV / Phone)",
                    style = MaterialTheme.typography.titleSmall,
                    color = TvTextPrimary
                )
            }

            Text(
                text = if (systemVolume.isSystemMuted) "MUTED" else "${systemVolume.percent}% (${systemVolume.currentStep}/${systemVolume.maxStep})",
                style = MaterialTheme.typography.labelMedium,
                color = if (systemVolume.isSystemMuted) TvErrorCrimson else TvLiveEmerald
            )
        }

        Slider(
            value = systemVolume.fraction,
            onValueChange = onSystemVolumeFractionChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = TvLiveEmerald,
                activeTrackColor = TvLiveEmerald,
                inactiveTrackColor = TvSurfaceVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("system_volume_slider")
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TvActionChip(
                label = if (systemVolume.isSystemMuted) "Unmute Device" else "Mute Device",
                icon = Icons.AutoMirrored.Rounded.VolumeOff,
                selected = systemVolume.isSystemMuted,
                onClick = onToggleSystemMute
            )
            TvActionChip(
                label = "Device Vol -",
                icon = Icons.AutoMirrored.Rounded.VolumeDown,
                onClick = { onStepSystemVolume(false) }
            )
            TvActionChip(
                label = "Device Vol +",
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                onClick = { onStepSystemVolume(true) }
            )
        }
    }
}
