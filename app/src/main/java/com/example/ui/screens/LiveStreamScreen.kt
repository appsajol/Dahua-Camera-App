package com.example.ui.screens

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ControlCamera
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sd
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor as TvLocalContentColor
import androidx.tv.material3.Surface
import com.example.R
import com.example.data.AppSettings
import com.example.data.CameraLightMode
import com.example.data.DvrSession
import com.example.data.PtzCommand
import com.example.data.StreamQuality
import com.example.data.VideoScaleMode
import com.example.ui.components.CameraLightModeGroups
import com.example.ui.components.LiveStatusBadge
import com.example.ui.components.TvActionChip
import com.example.ui.components.lightModeAccentColor
import com.example.ui.components.lightModeIcon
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
fun LiveStreamScreen(
    session: DvrSession,
    initialChannelNumber: Int,
    initialQuality: StreamQuality,
    forceRtpTcp: Boolean,
    videoScaleMode: VideoScaleMode,
    startFullscreen: Boolean = false,
    cameraLightOnChannels: Set<Int> = emptySet(),
    lightCommandChannels: Set<Int> = emptySet(),
    appSettings: AppSettings,
    onToggleMute: () -> Unit,
    onToggleTransport: () -> Unit,
    onCycleVideoScaleMode: () -> Unit,
    onSetCameraLightMode: (Int, CameraLightMode) -> Unit = { _, _ -> },
    onSendPtz: (channel: Int, command: PtzCommand, start: Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }
    val isTvDevice = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    }

    var activeChannelNumber by remember(initialChannelNumber) { mutableIntStateOf(initialChannelNumber) }
    var activeQuality by remember(initialQuality) { mutableStateOf(initialQuality) }
    var reconnectCounter by remember { mutableIntStateOf(0) }
    var captureSnapshotTrigger by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var isFullscreen by remember(startFullscreen) { mutableStateOf(startFullscreen) }
    var playbackState by remember { mutableStateOf<StreamPlaybackState>(StreamPlaybackState.Connecting) }
    var showHud by remember { mutableStateOf(true) }
    var showPtzPanel by remember { mutableStateOf(false) }
    var showLightPanel by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    var autoHideJob by remember { mutableStateOf<Job?>(null) }

    val playerFocusRequester = remember { FocusRequester() }
    val hudFocusRequester = remember { FocusRequester() }
    val lightPanelFocusRequester = remember { FocusRequester() }

    val channels = session.channels
    val currentChannel = remember(channels, activeChannelNumber) {
        channels.firstOrNull { it.channelNumber == activeChannelNumber } ?: channels.first()
    }
    val activeLightMode = appSettings.lightModeFor(currentChannel.channelNumber)
    val isLightOn = currentChannel.channelNumber in cameraLightOnChannels ||
        activeLightMode == CameraLightMode.WHITE_LED_ON ||
        activeLightMode == CameraLightMode.WHITE_LED_AUTO
    val isLightBusy = currentChannel.channelNumber in lightCommandChannels

    // Apply immersive fullscreen & landscape orientation on mobile when isFullscreen == true
    DisposableEffect(isFullscreen, activity, view, isTvDevice) {
        if (activity != null) {
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isFullscreen) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
                if (!isTvDevice) {
                    activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                }
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
                if (!isTvDevice) {
                    activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }
        }
        onDispose {
            if (activity != null) {
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.show(WindowInsetsCompat.Type.systemBars())
                if (!isTvDevice) {
                    activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }
        }
    }

    fun scheduleAutoHide() {
        autoHideJob?.cancel()
        if (!showPtzPanel && !showLightPanel) {
            autoHideJob = coroutineScope.launch {
                delay(5500L)
                showHud = false
            }
        }
    }

    fun toggleFullscreen() {
        isFullscreen = !isFullscreen
        showHud = true
        scheduleAutoHide()
    }

    fun switchChannel(delta: Int) {
        if (channels.isEmpty()) return
        val currentIndex = channels.indexOfFirst { it.channelNumber == currentChannel.channelNumber }.coerceAtLeast(0)
        val nextIndex = (currentIndex + delta + channels.size) % channels.size
        activeChannelNumber = channels[nextIndex].channelNumber
        isPaused = false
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
            showLightPanel -> {
                showLightPanel = false
                scheduleAutoHide()
            }
            showPtzPanel -> {
                showPtzPanel = false
                scheduleAutoHide()
            }
            isFullscreen && !startFullscreen -> {
                isFullscreen = false
                showHud = true
                scheduleAutoHide()
            }
            else -> onBack()
        }
    }

    LaunchedEffect(Unit) {
        scheduleAutoHide()
    }

    LaunchedEffect(showLightPanel) {
        if (showLightPanel) {
            runCatching { lightPanelFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(showHud) {
        if (showHud && !showLightPanel) {
            runCatching { hudFocusRequester.requestFocus() }
        } else if (!showHud) {
            runCatching { playerFocusRequester.requestFocus() }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(playerFocusRequester)
            .focusable()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        showHud = !showHud
                        if (showHud) scheduleAutoHide() else autoHideJob?.cancel()
                    },
                    onDoubleTap = {
                        toggleFullscreen()
                    }
                )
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
        val isLargeHud = !isCompact
        val hudPadding = if (isCompact) 14.dp else 28.dp
        val hudVerticalPadding = if (maxHeight < 500.dp) 10.dp else if (isCompact) 12.dp else 18.dp

        // Fullscreen Media3 RTSP Live Player
        RtspVideoSurface(
            rtspUrl = currentChannel.streamUrl(activeQuality),
            forceRtpTcp = forceRtpTcp,
            reconnectTrigger = reconnectCounter,
            muteAudio = appSettings.isMuted,
            volumeLevel = if (appSettings.isMuted) 0f else 1f,
            scaleMode = videoScaleMode,
            isPaused = isPaused,
            captureSnapshotTrigger = captureSnapshotTrigger,
            onStateChanged = { playbackState = it },
            onSnapshotCaptured = { bitmap ->
                if (bitmap == null) {
                    Toast.makeText(context, "Wait for video frame to load before taking snapshot", Toast.LENGTH_SHORT).show()
                } else {
                    coroutineScope.launch {
                        val saved = saveSnapshotBitmap(context, bitmap, currentChannel.channelNumber)
                        Toast.makeText(
                            context,
                            if (saved) "Snapshot saved to Pictures/CamDeckTV" else "Unable to save snapshot",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // PTZ Overlay Panel (when active)
        AnimatedVisibility(
            visible = showPtzPanel && currentChannel.supportsPtz && !showLightPanel,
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

        // Camera Light Control Overlay Panel (Intelligent Mode / White Light Mode / IR Mode)
        AnimatedVisibility(
            visible = showLightPanel,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(if (isCompact) Alignment.Center else Alignment.CenterEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = if (isCompact) 16.dp else 32.dp)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(TvSurface.copy(alpha = 0.95f))
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = lightModeAccentColor(activeLightMode),
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Light Control",
                                style = MaterialTheme.typography.titleMedium,
                                color = TvPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "CH ${currentChannel.channelNumber.toString().padStart(2, '0')} • ${currentChannel.name} • ${activeLightMode.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TvTextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (isLightBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = TvPrimary
                        )
                    }
                }

                CameraLightModeGroups(
                    activeMode = activeLightMode,
                    testTagPrefix = "live_light",
                    largeMode = isLargeHud,
                    firstItemFocusRequester = lightPanelFocusRequester,
                    onSelectMode = { mode ->
                        onSetCameraLightMode(currentChannel.channelNumber, mode)
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TvActionChip(
                        label = "Done",
                        icon = Icons.Rounded.Close,
                        largeMode = isLargeHud,
                        onClick = {
                            showLightPanel = false
                            scheduleAutoHide()
                        },
                        modifier = Modifier.testTag("close_light_panel_button")
                    )
                }
            }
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
                                colors = listOf(Color(0xEB050912), Color.Transparent)
                            )
                        )
                        .padding(horizontal = hudPadding, vertical = hudVerticalPadding),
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
                                text = "$resText${activeQuality.label} • ${if (appSettings.isMuted) "Muted" else "Audio On"} • ${activeLightMode.shortLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFCBD5E1),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!isCompact) {
                            Text(
                                text = "D-pad ◀ ▶ Channel • OK Controls",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                        TvActionChip(
                            label = if (isFullscreen) "Exit Full" else "Fullscreen",
                            icon = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                            selected = isFullscreen,
                            largeMode = isLargeHud,
                            onClick = ::toggleFullscreen,
                            modifier = Modifier.testTag("top_fullscreen_button")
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
                                colors = listOf(Color.Transparent, Color(0xEA050912), Color(0xFA050912))
                            )
                        )
                        .padding(horizontal = hudPadding, vertical = hudVerticalPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(if (isLargeHud) 10.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        contentPadding = PaddingValues(end = 12.dp)
                    ) {
                        item {
                            TvActionChip(
                                label = "Prev CH",
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                largeMode = isLargeHud,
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
                                largeMode = isLargeHud,
                                onClick = { switchChannel(+1) },
                                modifier = Modifier.testTag("next_channel_button")
                            )
                        }
                        item {
                            TvActionChip(
                                label = "Light: ${activeLightMode.shortLabel}",
                                icon = lightModeIcon(activeLightMode),
                                selected = showLightPanel || (!isLightOn && activeLightMode != CameraLightMode.OFF && activeLightMode != CameraLightMode.IR_DISABLE),
                                highlightAmber = isLightOn,
                                largeMode = isLargeHud,
                                onClick = {
                                    showLightPanel = !showLightPanel
                                    if (showLightPanel) {
                                        showPtzPanel = false
                                        autoHideJob?.cancel()
                                    } else {
                                        scheduleAutoHide()
                                    }
                                },
                                modifier = Modifier.testTag("camera_light_button")
                            )
                        }
                        item {
                            TvActionChip(
                                label = if (appSettings.isMuted) "Unmute" else "Mute",
                                icon = if (appSettings.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                selected = appSettings.isMuted,
                                largeMode = isLargeHud,
                                onClick = {
                                    onToggleMute()
                                    scheduleAutoHide()
                                },
                                modifier = Modifier.testTag("mute_toggle_button")
                            )
                        }
                        item {
                            TvActionChip(
                                label = if (activeQuality == StreamQuality.MAIN) "Main HD" else "Sub SD",
                                icon = if (activeQuality == StreamQuality.MAIN) Icons.Rounded.Hd else Icons.Rounded.Sd,
                                selected = activeQuality == StreamQuality.MAIN,
                                largeMode = isLargeHud,
                                onClick = {
                                    activeQuality = if (activeQuality == StreamQuality.MAIN) StreamQuality.SUB else StreamQuality.MAIN
                                    scheduleAutoHide()
                                },
                                modifier = Modifier.testTag("stream_quality_button")
                            )
                        }
                        item {
                            TvActionChip(
                                label = if (isPaused) "Play" else "Pause",
                                icon = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                selected = isPaused,
                                largeMode = isLargeHud,
                                onClick = {
                                    isPaused = !isPaused
                                    scheduleAutoHide()
                                },
                                modifier = Modifier.testTag("pause_play_button")
                            )
                        }
                        item {
                            TvActionChip(
                                label = "Snapshot",
                                icon = Icons.Rounded.CameraAlt,
                                largeMode = isLargeHud,
                                onClick = {
                                    captureSnapshotTrigger++
                                    scheduleAutoHide()
                                },
                                modifier = Modifier.testTag("snapshot_button")
                            )
                        }
                        item {
                            TvActionChip(
                                label = if (isFullscreen) "Exit Fullscreen" else "Fullscreen",
                                icon = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                selected = isFullscreen,
                                largeMode = isLargeHud,
                                onClick = ::toggleFullscreen,
                                modifier = Modifier.testTag("fullscreen_toggle_button")
                            )
                        }
                        item {
                            TvActionChip(
                                label = "Scale: ${videoScaleMode.label}",
                                icon = Icons.Rounded.AspectRatio,
                                selected = videoScaleMode != VideoScaleMode.FIT,
                                largeMode = isLargeHud,
                                onClick = {
                                    onCycleVideoScaleMode()
                                    scheduleAutoHide()
                                },
                                modifier = Modifier.testTag("scale_mode_button")
                            )
                        }
                        item {
                            TvActionChip(
                                label = if (forceRtpTcp) "RTP / TCP" else "RTP / UDP",
                                icon = Icons.Rounded.Security,
                                selected = forceRtpTcp,
                                largeMode = isLargeHud,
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
                                largeMode = isLargeHud,
                                onClick = {
                                    reconnectCounter++
                                    isPaused = false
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
                                    largeMode = isLargeHud,
                                    onClick = {
                                        showPtzPanel = !showPtzPanel
                                        if (showPtzPanel) {
                                            showLightPanel = false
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
                                largeMode = isLargeHud,
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("live_settings_button")
                            )
                        }
                    }

                    // Quick Channel Switcher Strip
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(if (isLargeHud) 10.dp else 8.dp),
                        contentPadding = PaddingValues(end = 16.dp)
                    ) {
                        items(channels, key = { it.channelNumber }) { channel ->
                            val isSelected = channel.channelNumber == currentChannel.channelNumber
                            Surface(
                                onClick = {
                                    activeChannelNumber = channel.channelNumber
                                    isPaused = false
                                    scheduleAutoHide()
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
                                colors = ClickableSurfaceDefaults.colors(
                                    containerColor = if (isSelected) Color(0xFF0C4A6E) else Color(0xFF142033),
                                    contentColor = if (isSelected) Color(0xFFBAE6FD) else TvTextPrimary,
                                    focusedContainerColor = TvPrimary,
                                    focusedContentColor = TvOnPrimary
                                ),
                                border = ClickableSurfaceDefaults.border(
                                    border = Border(
                                        BorderStroke(1.5.dp, if (isSelected) TvPrimary else Color(0xFF475569)),
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                    focusedBorder = Border(BorderStroke(3.dp, Color.White), shape = RoundedCornerShape(12.dp))
                                ),
                                scale = ClickableSurfaceDefaults.scale(focusedScale = if (isLargeHud) 1.07f else 1.05f)
                            ) {
                                val resolvedColor = TvLocalContentColor.current
                                CompositionLocalProvider(LocalContentColor provides resolvedColor) {
                                    Text(
                                        text = "CH ${channel.channelNumber.toString().padStart(2, '0')}  ${channel.name}",
                                        color = resolvedColor,
                                        style = if (isLargeHud) {
                                            MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        } else {
                                            MaterialTheme.typography.labelLarge
                                        },
                                        modifier = Modifier.padding(
                                            horizontal = if (isLargeHud) 16.dp else 14.dp,
                                            vertical = if (isLargeHud) 11.dp else 9.dp
                                        )
                                    )
                                }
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
            val resolvedColor = TvLocalContentColor.current
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = resolvedColor,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private suspend fun saveSnapshotBitmap(
    context: Context,
    bitmap: Bitmap,
    channelNumber: Int
): Boolean = withContext(Dispatchers.IO) {
    val fileName = "CamDeck_CH${channelNumber.toString().padStart(2, '0')}_${System.currentTimeMillis()}.png"
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/CamDeckTV")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "CamDeckTV")
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            true
        }
    }.getOrDefault(false)
}
