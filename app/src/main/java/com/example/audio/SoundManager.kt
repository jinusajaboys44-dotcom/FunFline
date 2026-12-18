package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SfxType {
    TAP,
    MOVE,
    CAPTURE,
    BALL_HIT,
    CORRECT,
    WRONG,
    CHECK,
    UNDO,
    WIN,
    LOSE,
    EXPLOSION
}

interface GameAudioController {
    fun playSfx(type: SfxType)
}

object NoOpAudioController : GameAudioController {
    override fun playSfx(type: SfxType) = Unit
}

val LocalSoundManager = staticCompositionLocalOf<GameAudioController> { NoOpAudioController }

/**
 * Lightweight 100% offline procedural SFX & looping ambient music engine using AudioTrack.
 * Requires zero bundled MP3 assets and zero Android permissions.
 */
class SoundManager : GameAudioController {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var sfxEnabled: Boolean = true

    @Volatile
    private var musicEnabled: Boolean = true

    @Volatile
    private var isForeground: Boolean = false

    private val sfxCache = HashMap<SfxType, ShortArray>()
    private var musicJob: Job? = null
    private var released = false

    init {
        // Pre-warm lightweight SFX buffers off the main thread
        scope.launch {
            SfxType.entries.forEach { type ->
                sfxCache[type] = generateSfxSamples(type)
            }
        }
    }

    fun updatePreferences(sfxOn: Boolean, musicOn: Boolean) {
        sfxEnabled = sfxOn
        val musicChanged = musicEnabled != musicOn
        musicEnabled = musicOn
        if (musicChanged) {
            syncMusicPlayback()
        }
    }

    fun onResume() {
        isForeground = true
        syncMusicPlayback()
    }

    fun onPause() {
        isForeground = false
        stopMusicLoop()
    }

    fun release() {
        released = true
        isForeground = false
        stopMusicLoop()
        scope.cancel()
        sfxCache.clear()
    }

    override fun playSfx(type: SfxType) {
        if (released || !sfxEnabled) return
        scope.launch {
            runCatching {
                val samples = sfxCache[type] ?: generateSfxSamples(type).also { sfxCache[type] = it }
                val byteCount = samples.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteCount)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.setNotificationMarkerPosition(samples.size)
                track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                    override fun onMarkerReached(t: AudioTrack?) {
                        runCatching {
                            t?.stop()
                            t?.release()
                        }
                    }

                    override fun onPeriodicNotification(t: AudioTrack?) = Unit
                })
                track.play()
                // Fallback safety release in case marker callback is skipped on some devices
                val durationMs = (samples.size * 1000L / sampleRate) + 180L
                kotlinx.coroutines.delay(durationMs)
                runCatching {
                    if (track.state != AudioTrack.STATE_UNINITIALIZED) {
                        track.stop()
                        track.release()
                    }
                }
            }
        }
    }

    private fun syncMusicPlayback() {
        if (released) return
        if (musicEnabled && isForeground) {
            startMusicLoop()
        } else {
            stopMusicLoop()
        }
    }

    private fun startMusicLoop() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()

                // Cozy 16-beat lo-fi arcade loop (~112 BPM) in C major / A minor
                val beatSamples = (sampleRate * 0.28).toInt()
                val melody = doubleArrayOf(
                    523.25, 0.0, 659.25, 587.33, 523.25, 0.0, 392.00, 440.00,
                    493.88, 0.0, 587.33, 523.25, 440.00, 0.0, 392.00, 0.0,
                    349.23, 440.00, 523.25, 0.0, 587.33, 523.25, 440.00, 392.00,
                    392.00, 493.88, 587.33, 659.25, 587.33, 523.25, 493.88, 392.00
                )
                val bass = doubleArrayOf(
                    130.81, 130.81, 130.81, 130.81, 130.81, 130.81, 130.81, 130.81,
                    110.00, 110.00, 110.00, 110.00, 110.00, 110.00, 110.00, 110.00,
                    174.61, 174.61, 174.61, 174.61, 174.61, 174.61, 174.61, 174.61,
                    196.00, 196.00, 196.00, 196.00, 146.83, 146.83, 196.00, 196.00
                )
                val chordNotes = listOf(
                    doubleArrayOf(261.63, 329.63, 392.00), // C
                    doubleArrayOf(220.00, 261.63, 329.63), // Am
                    doubleArrayOf(174.61, 220.00, 261.63), // F
                    doubleArrayOf(196.00, 246.94, 293.66)  // G
                )

                val chunk = ShortArray(beatSamples)
                var step = 0
                while (isActive && musicEnabled && isForeground && !released) {
                    val mFreq = melody[step]
                    val bFreq = bass[step]
                    val chord = chordNotes[(step / 8) % chordNotes.size]
                    val stepPhase = (step % 8).toDouble()

                    for (i in 0 until beatSamples) {
                        val t = i.toDouble() / sampleRate
                        val progress = i.toDouble() / beatSamples

                        // Warm plucked melody voice (sine + gentle 2nd harmonic)
                        val mSample = if (mFreq > 0.0) {
                            val env = exp(-t * 9.5) * (1.0 - exp(-t * 140.0))
                            (sin(2.0 * PI * mFreq * t) * 0.78 + sin(4.0 * PI * mFreq * t) * 0.22) * env * 0.14
                        } else 0.0

                        // Soft pulsing bass on even beats
                        val bEnv = if (step % 2 == 0) exp(-t * 5.0) else exp(-(t + 0.12) * 5.0) * 0.55
                        val bSample = sin(2.0 * PI * bFreq * t) * bEnv * 0.09

                        // Airy pad chord sustained across bar
                        val padEnv = 0.028 * (0.75 + 0.25 * sin(2.0 * PI * (stepPhase + progress) / 8.0))
                        val pad = (
                            sin(2.0 * PI * chord[0] * t) +
                                sin(2.0 * PI * chord[1] * t) +
                                sin(2.0 * PI * chord[2] * t)
                            ) * padEnv

                        val mixed = (mSample + bSample + pad).coerceIn(-0.9, 0.9)
                        chunk[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
                    }

                    track.write(chunk, 0, chunk.size)
                    step = (step + 1) % melody.size
                }
            } catch (_: Throwable) {
                // Gracefully ignore audio errors on headless/emulator or restricted devices
            } finally {
                runCatching {
                    track?.pause()
                    track?.flush()
                    track?.stop()
                    track?.release()
                }
            }
        }
    }

    private fun stopMusicLoop() {
        musicJob?.cancel()
        musicJob = null
    }

    private fun generateSfxSamples(type: SfxType): ShortArray {
        return when (type) {
            SfxType.TAP -> toneSequence(listOf(620.0 to 0.045), volume = 0.26, decay = 36.0)
            SfxType.MOVE -> toneSweep(320.0, 175.0, durationSec = 0.075, volume = 0.34, decay = 28.0)
            SfxType.CAPTURE -> toneSequence(
                listOf(420.0 to 0.045, 290.0 to 0.08),
                volume = 0.38,
                decay = 22.0
            )
            SfxType.BALL_HIT -> percussiveClick(freq = 760.0, durationSec = 0.06, volume = 0.42)
            SfxType.CORRECT -> toneSequence(
                listOf(523.25 to 0.07, 659.25 to 0.11),
                volume = 0.34,
                decay = 16.0
            )
            SfxType.WRONG -> toneSweep(210.0, 125.0, durationSec = 0.18, volume = 0.30, decay = 12.0, buzzy = true)
            SfxType.CHECK -> toneSequence(
                listOf(740.0 to 0.08, 554.37 to 0.10, 740.0 to 0.12),
                volume = 0.30,
                decay = 16.0
            )
            SfxType.UNDO -> toneSweep(520.0, 310.0, durationSec = 0.11, volume = 0.28, decay = 18.0)
            SfxType.WIN -> toneSequence(
                listOf(523.25 to 0.09, 659.25 to 0.09, 783.99 to 0.09, 1046.50 to 0.24),
                volume = 0.36,
                decay = 11.0
            )
            SfxType.LOSE -> toneSequence(
                listOf(392.00 to 0.12, 349.23 to 0.12, 311.13 to 0.24),
                volume = 0.30,
                decay = 10.0
            )
            SfxType.EXPLOSION -> explosionBurst(durationSec = 0.48, volume = 0.50)
        }
    }

    private fun toneSweep(
        startFreq: Double,
        endFreq: Double,
        durationSec: Double,
        volume: Double,
        decay: Double,
        buzzy: Boolean = false
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val frac = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * frac
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * decay) * (1.0 - exp(-t * 260.0))
            val wave = if (buzzy) {
                (sin(phase) * 0.65 + sin(phase * 2.0) * 0.35)
            } else {
                sin(phase)
            }
            out[i] = (wave * env * volume * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun toneSequence(
        notes: List<Pair<Double, Double>>,
        volume: Double,
        decay: Double
    ): ShortArray {
        val total = notes.sumOf { (sampleRate * it.second).toInt() }
        val out = ShortArray(total)
        var cursor = 0
        for ((freq, dur) in notes) {
            val len = (sampleRate * dur).toInt()
            for (i in 0 until len) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * decay) * (1.0 - exp(-t * 220.0))
                val wave = sin(2.0 * PI * freq * t) * 0.8 + sin(4.0 * PI * freq * t) * 0.2
                out[cursor + i] = (wave * env * volume * Short.MAX_VALUE)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
            cursor += len
        }
        return out
    }

    private fun percussiveClick(freq: Double, durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 68.0)
            val noise = (Random.nextDouble() * 2.0 - 1.0) * 0.45
            val click = sin(2.0 * PI * freq * t) * 0.55
            out[i] = ((click + noise) * env * volume * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    private fun explosionBurst(durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var lowPass = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 5.2)
            val raw = Random.nextDouble() * 2.0 - 1.0
            // Simple dynamic low-pass filter sweep for punchy boom
            val alpha = (0.35 - 0.25 * (i.toDouble() / count)).coerceAtLeast(0.06)
            lowPass += alpha * (raw - lowPass)
            val rumble = sin(2.0 * PI * (95.0 - 55.0 * (i.toDouble() / count)) * t) * 0.5
            out[i] = ((lowPass * 0.8 + rumble) * env * volume * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }
}
