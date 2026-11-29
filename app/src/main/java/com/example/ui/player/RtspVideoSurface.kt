package com.example.ui.player

import android.graphics.Bitmap
import android.media.audiofx.LoudnessEnhancer
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.rtsp.RtspMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.VideoScaleMode
import com.example.ui.theme.TvErrorCrimson
import com.example.ui.theme.TvPrimary
import com.example.ui.theme.TvTextSecondary

sealed interface StreamPlaybackState {
    data object Connecting : StreamPlaybackState
    data object Buffering : StreamPlaybackState
    data class Playing(val width: Int, val height: Int) : StreamPlaybackState
    data class Error(val message: String) : StreamPlaybackState
}

@OptIn(UnstableApi::class)
@Composable
fun RtspVideoSurface(
    rtspUrl: String,
    forceRtpTcp: Boolean,
    reconnectTrigger: Int = 0,
    muteAudio: Boolean = false,
    volumeLevel: Float = 1.0f, // 0.0f..2.0f (>1.0f applies LoudnessEnhancer gain boost)
    scaleMode: VideoScaleMode = VideoScaleMode.FIT,
    isPaused: Boolean = false,
    captureSnapshotTrigger: Int = 0,
    compactErrorOverlay: Boolean = false,
    onStateChanged: (StreamPlaybackState) -> Unit = {},
    onAudioAvailabilityChanged: (Boolean) -> Unit = {},
    onSnapshotCaptured: (Bitmap?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var playbackState by remember { mutableStateOf<StreamPlaybackState>(StreamPlaybackState.Connecting) }
    var videoResolution by remember { mutableStateOf(0 to 0) }
    var audioSessionId by remember { mutableIntStateOf(C.AUDIO_SESSION_ID_UNSET) }
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

    val exoPlayer = remember(context, compactErrorOverlay) {
        val trackSelector = DefaultTrackSelector(context).apply {
            if (compactErrorOverlay) {
                parameters = buildUponParameters()
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                    .build()
            }
        }
        val loadControl = if (compactErrorOverlay) {
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 450,
                    /* maxBufferMs = */ 1200,
                    /* bufferForPlaybackMs = */ 200,
                    /* bufferForPlaybackAfterRebufferMs = */ 400
                )
                .setTargetBufferBytes(512 * 1024)
                .setBackBuffer(0, false)
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()
        } else {
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 1200,
                    /* maxBufferMs = */ 2500,
                    /* bufferForPlaybackMs = */ 350,
                    /* bufferForPlaybackAfterRebufferMs = */ 700
                )
                .setBackBuffer(0, false)
                .build()
        }

        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .build()
    }

    var loudnessEnhancer by remember { mutableStateOf<LoudnessEnhancer?>(null) }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                val next = when (state) {
                    Player.STATE_BUFFERING -> StreamPlaybackState.Buffering
                    Player.STATE_READY -> StreamPlaybackState.Playing(videoResolution.first, videoResolution.second)
                    Player.STATE_ENDED -> StreamPlaybackState.Error("Stream ended by DVR")
                    else -> StreamPlaybackState.Connecting
                }
                playbackState = next
                onStateChanged(next)
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                videoResolution = videoSize.width to videoSize.height
                if (playbackState is StreamPlaybackState.Playing || exoPlayer.playbackState == Player.STATE_READY) {
                    val next = StreamPlaybackState.Playing(videoSize.width, videoSize.height)
                    playbackState = next
                    onStateChanged(next)
                }
            }

            override fun onAudioSessionIdChanged(newSessionId: Int) {
                audioSessionId = newSessionId
            }

            override fun onTracksChanged(tracks: Tracks) {
                val hasAudio = tracks.groups.any { it.type == C.TRACK_TYPE_AUDIO && it.length > 0 }
                onAudioAvailabilityChanged(hasAudio)
            }

            override fun onPlayerError(error: PlaybackException) {
                val cleanMsg = error.cause?.localizedMessage ?: error.localizedMessage ?: "RTSP stream unavailable"
                val next = StreamPlaybackState.Error(cleanMsg)
                playbackState = next
                onStateChanged(next)
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            runCatching { loudnessEnhancer?.release() }
            loudnessEnhancer = null
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    val needsBoost = !muteAudio && volumeLevel > 1.01f

    // Only allocate native LoudnessEnhancer DSP when audio is unmuted and boost > 100%
    DisposableEffect(audioSessionId, needsBoost) {
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = if (needsBoost && audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId != 0) {
            runCatching { LoudnessEnhancer(audioSessionId) }.getOrNull()
        } else {
            null
        }
        onDispose {
            runCatching { loudnessEnhancer?.release() }
            loudnessEnhancer = null
        }
    }

    // Apply deep volume control and skip audio track decoding on muted multi-view tiles
    LaunchedEffect(muteAudio, volumeLevel, loudnessEnhancer, compactErrorOverlay) {
        val disableAudio = muteAudio || volumeLevel <= 0.001f
        if (compactErrorOverlay) {
            val alreadyDisabled = exoPlayer.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_AUDIO)
            if (alreadyDisabled != disableAudio) {
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, disableAudio)
                    .build()
            }
        }
        if (disableAudio) {
            exoPlayer.volume = 0f
            runCatching { loudnessEnhancer?.enabled = false }
        } else {
            val clamped = volumeLevel.coerceIn(0f, 2f)
            exoPlayer.volume = clamped.coerceAtMost(1f)
            val enhancer = loudnessEnhancer
            if (enhancer != null) {
                runCatching {
                    if (clamped > 1.01f) {
                        val boostMb = ((clamped - 1f) * 1200f).toInt().coerceIn(0, 1200)
                        enhancer.setTargetGain(boostMb)
                        enhancer.enabled = true
                    } else {
                        enhancer.setTargetGain(0)
                        enhancer.enabled = false
                    }
                }
            }
        }
    }

    LaunchedEffect(rtspUrl, forceRtpTcp, reconnectTrigger) {
        playbackState = StreamPlaybackState.Connecting
        onStateChanged(StreamPlaybackState.Connecting)

        val mediaSourceFactory = RtspMediaSource.Factory()
            .setForceUseRtpTcp(forceRtpTcp)
            .setTimeoutMs(8000L)

        val mediaItem = MediaItem.fromUri(rtspUrl)
        val mediaSource = mediaSourceFactory.createMediaSource(mediaItem)
        exoPlayer.setMediaSource(mediaSource)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = !isPaused
    }

    LaunchedEffect(isPaused) {
        exoPlayer.playWhenReady = !isPaused
    }

    LaunchedEffect(captureSnapshotTrigger) {
        if (captureSnapshotTrigger > 0) {
            val surface = playerViewRef?.videoSurfaceView
            when (surface) {
                is SurfaceView -> {
                    if (surface.holder.surface.isValid && surface.width > 0 && surface.height > 0) {
                        val bitmap = runCatching {
                            Bitmap.createBitmap(surface.width, surface.height, Bitmap.Config.ARGB_8888)
                        }.getOrNull()
                        if (bitmap == null) {
                            onSnapshotCaptured(null)
                        } else {
                            runCatching {
                                PixelCopy.request(
                                    surface,
                                    bitmap,
                                    { result ->
                                        if (result == PixelCopy.SUCCESS) {
                                            onSnapshotCaptured(bitmap)
                                        } else {
                                            bitmap.recycle()
                                            onSnapshotCaptured(null)
                                        }
                                    },
                                    Handler(Looper.getMainLooper())
                                )
                            }.onFailure {
                                bitmap.recycle()
                                onSnapshotCaptured(null)
                            }
                        }
                    } else {
                        onSnapshotCaptured(null)
                    }
                }
                is TextureView -> {
                    val bitmap = runCatching { surface.bitmap }.getOrNull()
                    onSnapshotCaptured(bitmap)
                }
                else -> onSnapshotCaptured(null)
            }
        }
    }

    val targetResizeMode = when (scaleMode) {
        VideoScaleMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        VideoScaleMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        VideoScaleMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
    }

    Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val view = LayoutInflater.from(ctx).inflate(
                    R.layout.rtsp_surface_player_view,
                    null,
                    false
                ) as PlayerView
                view.player = exoPlayer
                view.resizeMode = targetResizeMode
                view.isClickable = false
                view.isFocusable = false
                view.isFocusableInTouchMode = false
                playerViewRef = view
                view
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
                if (view.resizeMode != targetResizeMode) {
                    view.resizeMode = targetResizeMode
                }
                playerViewRef = view
            }
        )

        when (val state = playbackState) {
            is StreamPlaybackState.Connecting,
            is StreamPlaybackState.Buffering -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(16.dp)
                ) {
                    CircularProgressIndicator(
                        color = TvPrimary,
                        strokeWidth = if (compactErrorOverlay) 2.5.dp else 3.5.dp,
                        modifier = Modifier.size(if (compactErrorOverlay) 28.dp else 44.dp)
                    )
                    if (!compactErrorOverlay) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (state is StreamPlaybackState.Connecting) "Connecting RTSP feed..." else "Buffering live video...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvTextSecondary
                        )
                    }
                }
            }

            is StreamPlaybackState.Error -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xCC0B1220))
                        .padding(if (compactErrorOverlay) 12.dp else 32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VideocamOff,
                        contentDescription = null,
                        tint = TvErrorCrimson,
                        modifier = Modifier.size(if (compactErrorOverlay) 28.dp else 48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (compactErrorOverlay) "Feed Offline" else "Unable to Play RTSP Stream",
                        style = if (compactErrorOverlay) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    if (!compactErrorOverlay) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            is StreamPlaybackState.Playing -> Unit
        }
    }
}
