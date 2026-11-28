package com.example.ui.audio

import android.content.Context
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

data class SystemVolumeState(
    val currentStep: Int = 0,
    val maxStep: Int = 15,
    val isSystemMuted: Boolean = false
) {
    val percent: Int
        get() = if (maxStep <= 0 || isSystemMuted) 0 else ((currentStep.toFloat() / maxStep) * 100f).roundToInt()

    val fraction: Float
        get() = if (maxStep <= 0 || isSystemMuted) 0f else (currentStep.toFloat() / maxStep).coerceIn(0f, 1f)
}

/**
 * Observes and controls Android's STREAM_MUSIC hardware volume for both TV remotes and mobile devices.
 */
class SystemVolumeController(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _volumeState = MutableStateFlow(readState())
    val volumeState: StateFlow<SystemVolumeState> = _volumeState.asStateFlow()

    private val volumeObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            refresh()
        }
    }

    init {
        appContext.contentResolver.registerContentObserver(
            Settings.System.CONTENT_URI,
            true,
            volumeObserver
        )
    }

    fun refresh() {
        _volumeState.value = readState()
    }

    fun setVolumeFraction(fraction: Float) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (fraction.coerceIn(0f, 1f) * max).roundToInt()
        runCatching {
            if (target > 0 && isStreamMuted()) {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
            }
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
        refresh()
    }

    fun stepUp() {
        runCatching {
            audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, 0)
        }
        refresh()
    }

    fun stepDown() {
        runCatching {
            audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, 0)
        }
        refresh()
    }

    fun toggleMute() {
        runCatching {
            val direction = if (isStreamMuted()) AudioManager.ADJUST_UNMUTE else AudioManager.ADJUST_MUTE
            audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
        }
        refresh()
    }

    fun release() {
        runCatching {
            appContext.contentResolver.unregisterContentObserver(volumeObserver)
        }
    }

    private fun readState(): SystemVolumeState {
        val current = runCatching { audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
        val max = runCatching { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(15).coerceAtLeast(1)
        return SystemVolumeState(
            currentStep = current,
            maxStep = max,
            isSystemMuted = isStreamMuted() || current == 0
        )
    }

    private fun isStreamMuted(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching { audioManager.isStreamMute(AudioManager.STREAM_MUSIC) }.getOrDefault(false)
        } else {
            runCatching { audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0 }.getOrDefault(false)
        }
    }
}
