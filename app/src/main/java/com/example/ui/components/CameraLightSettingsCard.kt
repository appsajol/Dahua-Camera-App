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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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

    var selectedChannelNumber by remember(displayChannels) {
        mutableIntStateOf(displayChannels.firstOrNull()?.first ?: 1)
    }
    val selectedChannel = displayChannels.firstOrNull { it.first == selectedChannelNumber }
        ?: displayChannels.first()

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
                    text = "Intelligent Mode, White Light Mode, or IR Mode",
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

        val allNumbers = remember(displayChannels) { displayChannels.map { it.first } }
        CameraLightModeGroups(
            activeMode = null,
            testTagPrefix = "camera_light_all",
            onSelectMode = { mode -> onSetAllCamerasLightMode(allNumbers, mode) }
        )

        Text(
            text = "Per-Camera Light Control",
            style = MaterialTheme.typography.labelLarge,
            color = TvTextPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 4.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(displayChannels, key = { it.first }) { (chNumber, chName) ->
                val isSelected = chNumber == selectedChannel.first
                TvActionChip(
                    label = "CH ${chNumber.toString().padStart(2, '0')} • $chName",
                    icon = Icons.Rounded.Videocam,
                    selected = isSelected,
                    onClick = { selectedChannelNumber = chNumber },
                    modifier = Modifier.testTag("camera_light_select_$chNumber")
                )
            }
        }

        val chNumber = selectedChannel.first
        val chName = selectedChannel.second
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
                        tint = lightModeAccentColor(activeMode),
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
                            text = activeMode.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = lightModeAccentColor(activeMode)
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

            CameraLightModeGroups(
                activeMode = activeMode,
                testTagPrefix = "camera_light_$chNumber",
                onSelectMode = { mode -> onSetCameraLightMode(chNumber, mode) }
            )
        }
    }
}

private data class LightModeOption(
    val mode: CameraLightMode,
    val buttonLabel: String
)

private data class LightModeGroup(
    val title: String,
    val description: String,
    val options: List<LightModeOption>
)

private val DMSS_LIGHT_GROUPS = listOf(
    LightModeGroup(
        title = "Intelligent Mode",
        description = "Uses IR by default; switches to white light on motion or alarm, then turns off",
        options = listOf(
            LightModeOption(CameraLightMode.INTELLIGENT, "Auto")
        )
    ),
    LightModeGroup(
        title = "White Light Mode",
        description = "Keeps white LEDs active for full-color night vision or deterrence",
        options = listOf(
            LightModeOption(CameraLightMode.OFF, "Disable"),
            LightModeOption(CameraLightMode.WHITE_LED_ON, "Enable"),
            LightModeOption(CameraLightMode.WHITE_LED_AUTO, "Auto")
        )
    ),
    LightModeGroup(
        title = "IR Mode",
        description = "Infrared light only for discreet black-and-white night vision",
        options = listOf(
            LightModeOption(CameraLightMode.IR_DISABLE, "Disable"),
            LightModeOption(CameraLightMode.IR_NIGHT_VISION, "Enable"),
            LightModeOption(CameraLightMode.IR_AUTO, "Auto")
        )
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CameraLightModeGroups(
    activeMode: CameraLightMode?,
    testTagPrefix: String,
    onSelectMode: (CameraLightMode) -> Unit,
    largeMode: Boolean = false,
    showDescriptions: Boolean = true,
    firstItemFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DMSS_LIGHT_GROUPS.forEachIndexed { groupIdx, group ->
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = group.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = TvTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                if (showDescriptions) {
                    Text(
                        text = group.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TvTextSecondary
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    group.options.forEachIndexed { optIdx, option ->
                        val mode = option.mode
                        val selected = activeMode == mode ||
                            (mode == CameraLightMode.INTELLIGENT && activeMode == CameraLightMode.AUTO)
                        val isWhiteActive = mode == CameraLightMode.WHITE_LED_ON || mode == CameraLightMode.WHITE_LED_AUTO
                        val chipModifier = Modifier
                            .testTag("${testTagPrefix}_${mode.name.lowercase()}")
                            .let { base ->
                                if (groupIdx == 0 && optIdx == 0 && firstItemFocusRequester != null) {
                                    base.let {
                                        // attach FocusRequester via import-free extension inside Compose
                                        it.then(Modifier.focusRequester(firstItemFocusRequester))
                                    }
                                } else {
                                    base
                                }
                            }
                        TvActionChip(
                            label = option.buttonLabel,
                            icon = lightModeIcon(mode),
                            selected = selected && !isWhiteActive,
                            highlightAmber = selected && isWhiteActive,
                            largeMode = largeMode,
                            onClick = { onSelectMode(mode) },
                            modifier = chipModifier
                        )
                    }
                }
            }
        }
    }
}

fun lightModeIcon(mode: CameraLightMode): ImageVector = when (mode) {
    CameraLightMode.INTELLIGENT -> Icons.Rounded.AutoAwesome
    CameraLightMode.WHITE_LED_ON, CameraLightMode.WHITE_LED_AUTO -> Icons.Rounded.WbSunny
    CameraLightMode.IR_NIGHT_VISION, CameraLightMode.IR_AUTO -> Icons.Rounded.NightsStay
    CameraLightMode.AUTO -> Icons.Rounded.AutoMode
    CameraLightMode.OFF, CameraLightMode.IR_DISABLE -> Icons.Rounded.FlashOff
}

fun lightModeAccentColor(mode: CameraLightMode) = when (mode) {
    CameraLightMode.WHITE_LED_ON, CameraLightMode.WHITE_LED_AUTO -> TvWarningAmber
    CameraLightMode.INTELLIGENT, CameraLightMode.AUTO -> TvLiveEmerald
    CameraLightMode.IR_NIGHT_VISION, CameraLightMode.IR_AUTO -> TvPrimary
    CameraLightMode.OFF, CameraLightMode.IR_DISABLE -> TvTextSecondary
}
