package com.example.ui.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesizes and plays a crisp, unmistakable multi-burst emergency pea-whistle sound
 * without relying on bundled binary audio files or media-stream volume alone.
 */
object EmergencyWhistlePlayer {

    private const val SAMPLE_RATE_HZ = 44100
    private val playerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    @Volatile
    private var activeJob: Job? = null

    @Volatile
    private var activeAudioTrack: AudioTrack? = null

    @Volatile
    private var activeEnhancer: LoudnessEnhancer? = null

    @Volatile
    private var cachedPcm: ShortArray? = null

    fun playEmergencyWhistle(context: Context) {
        val appContext = context.applicationContext
        stopWhistle()

        activeJob = playerScope.launch {
            _isPlaying.value = true
            val pcm = cachedPcm ?: synthesizeWhistlePcm().also { cachedPcm = it }
            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

            val alarmVolume = audioManager?.getStreamVolume(AudioManager.STREAM_ALARM) ?: 1
            val usage = if (alarmVolume > 0) {
                AudioAttributes.USAGE_ALARM
            } else {
                // Fallback if user completely muted STREAM_ALARM so whistle can still be heard
                AudioAttributes.USAGE_MEDIA
            }

            val focusRequest = requestTransientFocus(audioManager, usage)
            var track: AudioTrack? = null
            var enhancer: LoudnessEnhancer? = null

            try {
                val attributes = AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE_HZ)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                val bufferSizeBytes = pcm.size * 2
                track = AudioTrack.Builder()
                    .setAudioAttributes(attributes)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(bufferSizeBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                if (track.state != AudioTrack.STATE_INITIALIZED) {
                    throw IllegalStateException("AudioTrack failed to initialize")
                }

                track.write(pcm, 0, pcm.size)
                activeAudioTrack = track

                enhancer = runCatching {
                    LoudnessEnhancer(track.audioSessionId).apply {
                        setTargetGain(650) // +6.5 dB crisp clarity without clipping
                        enabled = true
                    }
                }.getOrNull()
                activeEnhancer = enhancer

                track.play()

                val durationMs = ((pcm.size.toDouble() / SAMPLE_RATE_HZ) * 1000.0).roundToInt() + 120L
                val startedAt = System.currentTimeMillis()
                while (isActive && System.currentTimeMillis() - startedAt < durationMs) {
                    if (track.playState != AudioTrack.PLAYSTATE_PLAYING) break
                    delay(80L)
                }
            } catch (_: Throwable) {
                playFallbackTone(alarmVolume)
            } finally {
                runCatching { enhancer?.release() }
                runCatching {
                    if (track?.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track?.release()
                }
                if (activeAudioTrack === track) activeAudioTrack = null
                if (activeEnhancer === enhancer) activeEnhancer = null
                abandonFocus(audioManager, focusRequest)
                _isPlaying.value = false
            }
        }
    }

    fun stopWhistle() {
        activeJob?.cancel()
        activeJob = null
        runCatching { activeEnhancer?.release() }
        activeEnhancer = null
        runCatching {
            activeAudioTrack?.let { track ->
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
                track.release()
            }
        }
        activeAudioTrack = null
        _isPlaying.value = false
    }

    /**
     * Synthesizes a 4-blast dual-chamber emergency pea-whistle pattern (~3.4 seconds)
     * with 38 Hz pea-flutter modulation and cosine edge envelopes to eliminate clicks.
     */
    internal fun synthesizeWhistlePcm(): ShortArray {
        val totalSeconds = 3.40
        val totalSamples = (totalSeconds * SAMPLE_RATE_HZ).roundToInt()
        val output = ShortArray(totalSamples)

        // Timed emergency whistle cadence: 2 sharp short blasts + 2 strong long blasts
        val bursts = listOf(
            0.02f to 0.42f,
            0.54f to 0.94f,
            1.08f to 1.98f,
            2.18f to 3.30f
        )

        val rng = Random(42)
        var phase1 = 0.0
        var phase2 = 0.0
        var phaseHarmonic = 0.0
        val twoPi = 2.0 * PI

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE_HZ
            var burstGain = 0.0

            for ((startSec, endSec) in bursts) {
                if (t >= startSec && t <= endSec) {
                    val elapsed = t - startSec
                    val remaining = endSec - t
                    val attack = (elapsed / 0.018).coerceIn(0.0, 1.0)
                    val release = (remaining / 0.028).coerceIn(0.0, 1.0)
                    // Smooth raised-cosine fade in/out
                    val smoothAttack = 0.5 - 0.5 * cos(PI * attack)
                    val smoothRelease = 0.5 - 0.5 * cos(PI * release)
                    burstGain = smoothAttack * smoothRelease
                    break
                }
            }

            if (burstGain <= 0.0001) {
                output[i] = 0
                continue
            }

            // Classic pea-whistle trill (~38 Hz flutter in both amplitude and frequency)
            val flutterWave = sin(twoPi * 38.0 * t + 0.35 * sin(twoPi * 6.5 * t))
            val peaAmpMod = 0.78 + 0.22 * flutterWave
            val freq1 = 2780.0 + 72.0 * flutterWave
            val freq2 = 3095.0 + 62.0 * sin(twoPi * 38.0 * t + 0.9)

            phase1 += twoPi * freq1 / SAMPLE_RATE_HZ
            phase2 += twoPi * freq2 / SAMPLE_RATE_HZ
            phaseHarmonic += twoPi * (freq1 * 2.0) / SAMPLE_RATE_HZ

            val airNoise = (rng.nextDouble() * 2.0 - 1.0) * 0.045
            val rawWave = (
                0.56 * sin(phase1) +
                    0.34 * sin(phase2) +
                    0.10 * sin(phaseHarmonic) +
                    airNoise
                ) * burstGain * peaAmpMod

            val clamped = rawWave.coerceIn(-0.96, 0.96)
            output[i] = (clamped * 29500.0).roundToInt().toShort()
        }

        return output
    }

    private fun requestTransientFocus(audioManager: AudioManager?, usage: Int): Any? {
        if (audioManager == null) return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(usage)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .setAcceptsDelayedFocusGain(false)
                .build()
            runCatching { audioManager.requestAudioFocus(req) }
            req
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                audioManager.requestAudioFocus(
                    null,
                    if (usage == AudioAttributes.USAGE_ALARM) AudioManager.STREAM_ALARM else AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
            null
        }
    }

    private fun abandonFocus(audioManager: AudioManager?, focusRequest: Any?) {
        if (audioManager == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest is AudioFocusRequest) {
            runCatching { audioManager.abandonAudioFocusRequest(focusRequest) }
        }
    }

    private fun playFallbackTone(alarmVolume: Int) {
        val streamType = if (alarmVolume > 0) AudioManager.STREAM_ALARM else AudioManager.STREAM_MUSIC
        runCatching {
            val toneGen = ToneGenerator(streamType, 100)
            try {
                toneGen.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 1600)
                Thread.sleep(1700)
            } finally {
                toneGen.release()
            }
        }
    }
}
