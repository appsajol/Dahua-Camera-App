package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ControlCamera
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sd
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import com.example.R
import com.example.data.AppSettings
import com.example.data.DvrSession
import com.example.data.PtzCommand
import com.example.data.StreamQuality
import com.example.ui.audio.SystemVolumeState
import com.example.ui.components.DeepVolumePanel
import com.example.ui.components.LiveStatusBadge
import com.example.ui.components.TvActionChip
import com.example.ui.player.RtspVideoSurface
import com.example.ui.player.StreamPlaybackState
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvOnPrimary
import com.example.ui.theme.TvPrimary
import com.example.ui.theme.TvPrimaryContainer
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceElevated
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun LiveStreamScreen(
    session: DvrSession,
    initialChannelNumber: Int,
    initialQuality: StreamQuality,
    forceRtpTcp: Boolean,
    appSettings: AppSettings,
    systemVolume: SystemVolumeState,
    onSetChannelVolume: (channel: Int, volume: Float) -> Unit,
    onStepChannelVolume: (channel: Int, delta: Float) -> Unit,
    onResetChannelVolume: (channel: Int) -> Unit,
    onToggleMute: () -> Unit,
    onSetSystemVolumeFraction: (Float) -> Unit,
    onStepSystemVolume: (Boolean) -> Unit,
    onToggleSystemMute: () -> Unit,
    onToggleTransport: () -> Unit,
    onSendPtz: (channel: Int, command: PtzCommand, start: Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeChannelNumber by remember(initialChannelNumber) { mutableIntStateOf(initialChannelNumber) }
    var activeQuality by remember(initialQuality) { mutableStateOf(initialQuality) }
    var reconnectCounter by remember { mutableIntStateOf(0) }
    var playbackState by remember { mutableStateOf<StreamPlaybackState>(StreamPlaybackState.Connecting) }
    var hasAudioTrack by remember { mutableStateOf(true) }
    var showHud by remember { mutableStateOf(true) }
    var showPtzPanel by remember { mutableStateOf(false) }
    var showVolumePanel by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    var autoHideJob by remember { mutableStateOf<Job?>(null) }

    val playerFocusRequester = remember { FocusRequester() }
    val hudFocusRequester = remember { FocusRequester() }

    val channels = session.channels
    val currentChannel = remember(channels, activeChannelNumber) {
        channels.firstOrNull { it.channelNumber == activeChannelNumber } ?: channels.first()
    }
    val channelVolume = appSettings.effectiveVolumeFor(currentChannel.channelNumber)
    val channelVolumePercent = if (appSettings.isMuted) 0 else (channelVolume * 100f).roundToInt()

    fun scheduleAutoHide() {
        autoHideJob?.cancel()
        if (!showPtzPanel && !showVolumePanel) {
            autoHideJob = coroutineScope.launch {
                delay(5500L)
                showHud = false
            }
        }
    }

    fun switchChannel(delta: Int) {
        if (channels.isEmpty()) return
        val currentIndex = channels.indexOfFirst { it.channelNumber == currentChannel.channelNumber }.coerceAtLeast(0)
        val nextIndex = (currentIndex + delta + channels.size) % channels.size
        activeChannelNumber = channels[nextIndex].channelNumber
        showHud = true
        scheduleAutoHide()
    }

    fun pulsePtz(command: PtzCommand) {
        coroutineScope.launch {
            onSendPtz(currentChannel.channelNumber, command, true)
            delay(350L)
            onSendPtz(currentChannel.channelNumber, command, false)
        }
    }

    BackHandler {
        when {
            showVolumePanel -> {
                showVolumePanel = false
                scheduleAutoHide()
            }
            showPtzPanel -> {
                showPtzPanel = false
                scheduleAutoHide()
            }
            else -> onBack()
        }
    }

    LaunchedEffect(Unit) {
        scheduleAutoHide()
    }

    LaunchedEffect(showHud) {
        if (showHud) {
            runCatching { hudFocusRequester.requestFocus() }
        } else {
            runCatching { playerFocusRequester.requestFocus() }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(playerFocusRequester)
            .focusable()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                showHud = !showHud
                if (showHud) scheduleAutoHide() else autoHideJob?.cancel()
            }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    if (showHud) {
                        scheduleAutoHide()
                    }
                    when (event.key) {
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                            if (!showHud) {
                                showHud = true
                                scheduleAutoHide()
                                true
                            } else {
                                false
                            }
                        }
                        Key.DirectionLeft -> {
                            if (!showHud) {
                                switchChannel(-1)
                                true
                            } else {
                                false
                            }
                        }
                        Key.DirectionRight -> {
                            if (!showHud) {
                                switchChannel(+1)
                                true
                            } else {
                                false
                            }
                        }
                        Key.DirectionUp, Key.DirectionDown -> {
                            if (!showHud) {
                                showHud = true
                                scheduleAutoHide()
                                true
                            } else {
                                false
                            }
                        }
                        Key.VolumeUp -> {
                            onStepSystemVolume(true)
                            showHud = true
                            scheduleAutoHide()
                            true
                        }
                        Key.VolumeDown -> {
                            onStepSystemVolume(false)
                            showHud = true
                            scheduleAutoHide()
                            true
                        }
                        Key.VolumeMute -> {
                            onToggleSystemMute()
                            showHud = true
                            scheduleAutoHide()
                            true
                        }
                        Key.MediaNext, Key.ChannelUp -> {
                            switchChannel(+1)
                            true
                        }
                        Key.MediaPrevious, Key.ChannelDown -> {
                            switchChannel(-1)
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        val isCompact = maxWidth < 700.dp
        val hudPadding = if (isCompact) 14.dp else 32.dp

        // Fullscreen Media3 RTSP Live Player with Deep Volume Gain
        RtspVideoSurface(
            rtspUrl = currentChannel.streamUrl(activeQuality),
            forceRtpTcp = forceRtpTcp,
            reconnectTrigger = reconnectCounter,
            muteAudio = appSettings.isMuted,
            volumeLevel = channelVolume,
            onStateChanged = { playbackState = it },
            onAudioAvailabilityChanged = { hasAudioTrack = it },
            modifier = Modifier.fillMaxSize()
        )

        // Deep Volume Panel Overlay
        AnimatedVisibility(
            visible = showVolumePanel,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(if (isCompact) Alignment.Center else Alignment.CenterEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = if (isCompact) 16.dp else 32.dp)
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DeepVolumePanel(
                    streamLabel = "CH ${currentChannel.channelNumber.toString().padStart(2, '0')} • ${currentChannel.name}",
                    streamVolume = channelVolume,
                    isStreamMuted = appSettings.isMuted,
                    hasAudioTrack = hasAudioTrack,
                    systemVolume = systemVolume,
                    onStreamVolumeChange = { onSetChannelVolume(currentChannel.channelNumber, it) },
                    onStepStreamVolume = { onStepChannelVolume(currentChannel.channelNumber, it) },
                    onToggleStreamMute = onToggleMute,
                    onResetChannelVolume = { onResetChannelVolume(currentChannel.channelNumber) },
                    onSystemVolumeFractionChange = onSetSystemVolumeFraction,
                    onStepSystemVolume = onStepSystemVolume,
                    onToggleSystemMute = onToggleSystemMute
                )

                TvActionChip(
                    label = "Close Volume",
                    icon = Icons.Rounded.Close,
                    onClick = {
                        showVolumePanel = false
                        scheduleAutoHide()
                    }
                )
            }
        }

        // PTZ Overlay Panel (when active)
        AnimatedVisibility(
            visible = showPtzPanel && currentChannel.supportsPtz && !showVolumePanel,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(end = if (isCompact) 14.dp else 32.dp)
        ) {
            PtzControlOverlay(
                channelName = currentChannel.name,
                onCommand = ::pulsePtz,
                onClose = {
                    showPtzPanel = false
                    scheduleAutoHide()
                }
            )
        }

        // Translucent TV & Mobile HUD Overlay
        AnimatedVisibility(
            visible = showHud,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                // Top Gradient Status Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xD90B1220), Color.Transparent)
                            )
                        )
                        .padding(horizontal = hudPadding, vertical = if (isCompact) 12.dp else 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isCompact) {
                            TvActionChip(
                                label = "Back",
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                onClick = onBack
                            )
                        }
                        LiveStatusBadge(
                            label = if (playbackState is StreamPlaybackState.Error) "OFFLINE" else "LIVE",
                            isLive = playbackState !is StreamPlaybackState.Error
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CH ${currentChannel.channelNumber.toString().padStart(2, '0')} — ${currentChannel.name}",
                                style = if (isCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                                color = TvTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val resText = (playbackState as? StreamPlaybackState.Playing)?.let {
                                if (it.width > 0 && it.height > 0) "${it.width}×${it.height} • " else ""
                            } ?: ""
                            Text(
                                text = "$resText${activeQuality.label} • Vol $channelVolumePercent%",
                                style = MaterialTheme.typography.labelMedium,
                                color = TvTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!isCompact) {
                        Text(
                            text = "D-pad ◀ ▶ Channel • OK Controls • Vol+/- Audio",
                            style = MaterialTheme.typography.bodySmall,
                            color = TvTextSecondary
                        )
                    }
                }

                // Bottom Control Dock + Channel Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xE60B1220), Color(0xF50B1220))
                            )
                        )
                        .padding(horizontal = hudPadding, vertical = if (isCompact) 12.dp else 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        item {
                            TvActionChip(
                                label = "Prev CH",
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                onClick = { switchChannel(-1) },
                                modifier = Modifier
                                    .focusRequester(hudFocusRequester)
                                    .testTag("prev_channel_button")
                            )
                        }
                        item {
                            TvActionChip(
                                label = "Next CH",
                                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                onClick = { switchChannel(+1) },
                                modifier = Modifier.testTag("next_channel_button")
                            )
                        }
                        item {
                            TvActionChip(
                                label = if (appSettings.isMuted) "Volume: Muted" else "Volume: $channelVolumePercent%",
                                icon = if (appSettings.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                selected = showVolumePanel,
                                onClick = {
                                    showVolumePanel = !showVolumePanel
                                    if (showVolumePanel) {
                                        showPtzPanel = false
                                        autoHideJob?.cancel()
                                    } else {
                                        scheduleAutoHide()
                                    }
                                },
                                modifier = Modifier.testTag("volume_panel_button")
                            )
                        }
                        item {
                            TvActionChip(
                                label = if (activeQuality == StreamQuality.MAIN) "Main HD" else "Sub SD",
                                icon = if (activeQuality == StreamQuality.MAIN) Icons.Rounded.Hd else Icons.Rounded.Sd,
                                selected = activeQuality == StreamQuality.MAIN,
                                onClick = {
                                    activeQuality = if (activeQuality == StreamQuality.MAIN) StreamQuality.SUB else StreamQuality.MAIN
                                    scheduleAutoHide()
                                },
                                modifier = Modifier.testTag("stream_quality_button")
                            )
                        }
                        item {
                            TvActionChip(
                                label = if (forceRtpTcp) "RTP / TCP" else "RTP / UDP",
                                icon = Icons.Rounded.Security,
                                selected = forceRtpTcp,
                                onClick = {
                                    onToggleTransport()
                                    scheduleAutoHide()
                                },
                                modifier = Modifier.testTag("transport_toggle_button")
                            )
                        }
                        item {
                            TvActionChip(
                                label = "Reconnect",
                                icon = Icons.Rounded.Refresh,
                                onClick = {
                                    reconnectCounter++
                                    scheduleAutoHide()
                                },
                                modifier = Modifier.testTag("reconnect_button")
                            )
                        }
                        if (currentChannel.supportsPtz) {
                            item {
                                TvActionChip(
                                    label = if (showPtzPanel) "Hide PTZ" else "PTZ",
                                    icon = Icons.Rounded.ControlCamera,
                                    selected = showPtzPanel,
                                    onClick = {
                                        showPtzPanel = !showPtzPanel
                                        if (showPtzPanel) {
                                            showVolumePanel = false
                                            autoHideJob?.cancel()
                                        } else {
                                            scheduleAutoHide()
                                        }
                                    },
                                    modifier = Modifier.testTag("ptz_toggle_button")
                                )
                            }
                        }
                        item {
                            TvActionChip(
                                label = "Settings",
                                icon = Icons.Rounded.Settings,
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("live_settings_button")
                            )
                        }
                    }

                    // Quick Channel Switcher Strip
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 16.dp)
                    ) {
                        items(channels, key = { it.channelNumber }) { channel ->
                            val isSelected = channel.channelNumber == currentChannel.channelNumber
                            Surface(
                                onClick = {
                                    activeChannelNumber = channel.channelNumber
                                    scheduleAutoHide()
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
                                colors = ClickableSurfaceDefaults.colors(
                                    containerColor = if (isSelected) TvPrimaryContainer else TvSurfaceElevated,
                                    contentColor = if (isSelected) TvPrimary else TvTextPrimary,
                                    focusedContainerColor = TvPrimary,
                                    focusedContentColor = TvOnPrimary
                                ),
                                border = ClickableSurfaceDefaults.border(
                                    border = Border(
                                        BorderStroke(1.dp, if (isSelected) TvPrimary else TvBorderSubtle),
                                        shape = RoundedCornerShape(10.dp)
                                    ),
                                    focusedBorder = Border(BorderStroke(2.5.dp, Color.White), shape = RoundedCornerShape(10.dp))
                                ),
                                scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f)
                            ) {
                                Text(
                                    text = "CH ${channel.channelNumber.toString().padStart(2, '0')}  ${channel.name}",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PtzControlOverlay(
    channelName: String,
    onCommand: (PtzCommand) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(TvSurface.copy(alpha = 0.92f))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "PTZ • $channelName",
            style = MaterialTheme.typography.titleSmall,
            color = TvPrimary
        )

        PtzButton(
            icon = Icons.Rounded.KeyboardArrowUp,
            description = stringResource(id = R.string.cd_ptz_up),
            onClick = { onCommand(PtzCommand.UP) }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PtzButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                description = stringResource(id = R.string.cd_ptz_left),
                onClick = { onCommand(PtzCommand.LEFT) }
            )
            Spacer(modifier = Modifier.width(48.dp))
            PtzButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                description = stringResource(id = R.string.cd_ptz_right),
                onClick = { onCommand(PtzCommand.RIGHT) }
            )
        }

        PtzButton(
            icon = Icons.Rounded.KeyboardArrowDown,
            description = stringResource(id = R.string.cd_ptz_down),
            onClick = { onCommand(PtzCommand.DOWN) }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PtzButton(
                icon = Icons.Rounded.ZoomIn,
                description = stringResource(id = R.string.cd_ptz_zoom_in),
                onClick = { onCommand(PtzCommand.ZOOM_IN) }
            )
            PtzButton(
                icon = Icons.Rounded.ZoomOut,
                description = stringResource(id = R.string.cd_ptz_zoom_out),
                onClick = { onCommand(PtzCommand.ZOOM_OUT) }
            )
        }

        Spacer(modifier = Modifier.height(2.dp))
        TvActionChip(
            label = "Done",
            onClick = onClose
        )
    }
}

@Composable
private fun PtzButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = TvSurfaceElevated,
            contentColor = TvTextPrimary,
            focusedContainerColor = TvPrimary,
            focusedContentColor = TvOnPrimary
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, TvBorderSubtle), shape = RoundedCornerShape(12.dp)),
            focusedBorder = Border(BorderStroke(2.5.dp, Color.White), shape = RoundedCornerShape(12.dp))
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.08f)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
