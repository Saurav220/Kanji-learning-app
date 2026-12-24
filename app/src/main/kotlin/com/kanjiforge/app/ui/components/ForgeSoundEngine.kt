package com.kanjiforge.app.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

enum class ForgeSoundCue {
    CARD_FLIP,
    CORRECT,
    WRONG,
    STROKE_SNAP,
    FORGE_IGNITE,
    HANKO_STAMP,
    LEVEL_UP,
}

interface ForgeSoundPlayer {
    fun play(cue: ForgeSoundCue, combo: Int = 0)
    fun setEnabled(enabled: Boolean)
    fun release()
}

object NoOpForgeSoundPlayer : ForgeSoundPlayer {
    override fun play(cue: ForgeSoundCue, combo: Int) = Unit
    override fun setEnabled(enabled: Boolean) = Unit
    override fun release() = Unit
}

val LocalSoundPlayer = staticCompositionLocalOf<ForgeSoundPlayer> { NoOpForgeSoundPlayer }

/**
 * Pure Kotlin 16-bit PCM synthesizer using Japanese Yo pentatonic notes and
 * percussion envelopes (koto pluck, bamboo snap, wood tap, muted taiko, hanko stamp).
 * Requires zero asset files, zero dependencies, and works 100% offline.
 */
class AndroidForgeSoundPlayer(
    context: Context,
    private val scope: CoroutineScope,
) : ForgeSoundPlayer {
    private val audioManager = runCatching {
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }.getOrNull()

    private val pcmCache = ConcurrentHashMap<Pair<ForgeSoundCue, Int>, ShortArray>()

    @Volatile
    private var enabled: Boolean = true

    override fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
    }

    override fun play(cue: ForgeSoundCue, combo: Int) {
        if (!enabled) return
        val ringer = runCatching { audioManager?.ringerMode }.getOrNull()
        if (ringer != null && ringer != AudioManager.RINGER_MODE_NORMAL) return

        val clampedCombo = when (cue) {
            ForgeSoundCue.CORRECT, ForgeSoundCue.STROKE_SNAP -> combo.coerceIn(0, 7)
            else -> 0
        }

        scope.launch(Dispatchers.IO) {
            runCatching {
                val samples = pcmCache.getOrPut(cue to clampedCombo) {
                    synthesize(cue, clampedCombo)
                }
                if (samples.isEmpty()) return@runCatching
                val bufferBytes = samples.size * 2
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                val track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(bufferBytes)
                    .build()
                try {
                    track.write(samples, 0, samples.size)
                    track.play()
                    val durationMs = ((samples.size * 1000L) / SAMPLE_RATE) + 40L
                    delay(durationMs)
                } finally {
                    runCatching { track.stop() }
                    runCatching { track.release() }
                }
            }
        }
    }

    override fun release() {
        pcmCache.clear()
    }

    private fun synthesize(cue: ForgeSoundCue, combo: Int): ShortArray = when (cue) {
        ForgeSoundCue.CORRECT -> {
            val freq = YO_PENTATONIC_HZ[combo.coerceIn(YO_PENTATONIC_HZ.indices)]
            kotoPluck(freq = freq, durationMs = 155, volume = 0.28)
        }
        ForgeSoundCue.STROKE_SNAP -> {
            val freq = STROKE_SCALE_HZ[combo.coerceIn(STROKE_SCALE_HZ.indices)]
            bambooSnap(freq = freq, durationMs = 55, volume = 0.22)
        }
        ForgeSoundCue.CARD_FLIP -> {
            woodTap(freq = 620.0, durationMs = 40, volume = 0.16)
        }
        ForgeSoundCue.WRONG -> {
            taikoThud(startFreq = 140.0, endFreq = 92.0, durationMs = 140, volume = 0.26)
        }
        ForgeSoundCue.FORGE_IGNITE -> {
            forgeIgnite(durationMs = 240, volume = 0.26)
        }
        ForgeSoundCue.HANKO_STAMP -> {
            hankoStamp(durationMs = 170, volume = 0.30)
        }
        ForgeSoundCue.LEVEL_UP -> {
            levelUpFanfare(volume = 0.26)
        }
    }

    private fun kotoPluck(freq: Double, durationMs: Int, volume: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = min(1.0, t / 0.004) * exp(-t * 16.0)
            val fundamental = sin(2.0 * PI * freq * t)
            val harmonic2 = 0.35 * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 24.0)
            val harmonic3 = 0.15 * sin(2.0 * PI * freq * 3.0 * t) * exp(-t * 36.0)
            toPcm16((fundamental + harmonic2 + harmonic3) * env * volume)
        }
    }

    private fun bambooSnap(freq: Double, durationMs: Int, volume: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = min(1.0, t / 0.002) * exp(-t * 58.0)
            val body = sin(2.0 * PI * freq * t) + 0.4 * sin(2.0 * PI * freq * 2.4 * t)
            toPcm16(body * env * volume)
        }
    }

    private fun woodTap(freq: Double, durationMs: Int, volume: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = min(1.0, t / 0.002) * exp(-t * 72.0)
            val wave = sin(2.0 * PI * freq * t)
            toPcm16(wave * env * volume)
        }
    }

    private fun taikoThud(startFreq: Double, endFreq: Double, durationMs: Int, volume: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        var phase = 0.0
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count.coerceAtLeast(1)
            val freq = startFreq + (endFreq - startFreq) * progress
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = min(1.0, t / 0.005) * exp(-t * 20.0)
            val wave = sin(phase) + 0.25 * sin(phase * 1.9)
            toPcm16(wave * env * volume)
        }
    }

    private fun forgeIgnite(durationMs: Int, volume: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val split = count / 3
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val wave = if (i < split) {
                val env = min(1.0, t / 0.005) * exp(-t * 8.0)
                (sin(2.0 * PI * 587.33 * t) + 0.65 * sin(2.0 * PI * 880.0 * t)) * env * 0.6
            } else {
                val t2 = (i - split).toDouble() / SAMPLE_RATE
                val env = min(1.0, t2 / 0.006) * exp(-t2 * 10.0)
                val tail = 0.35 * sin(2.0 * PI * 587.33 * t) * exp(-t * 11.0)
                (sin(2.0 * PI * 1174.66 * t2) + 0.35 * sin(2.0 * PI * 1760.0 * t2)) * env * 0.75 + tail
            }
            toPcm16(wave * volume)
        }
    }

    private fun hankoStamp(durationMs: Int, volume: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val thumpEnv = min(1.0, t / 0.003) * exp(-t * 18.0)
            val clickEnv = min(1.0, t / 0.001) * exp(-t * 80.0)
            val wave = sin(2.0 * PI * 115.0 * t) * thumpEnv + 0.45 * sin(2.0 * PI * 440.0 * t) * clickEnv
            toPcm16(wave * volume)
        }
    }

    private fun levelUpFanfare(volume: Double): ShortArray {
        val notes = doubleArrayOf(587.33, 783.99, 880.0, 1174.66)
        val stepSamples = (SAMPLE_RATE * 90) / 1000
        val tailSamples = (SAMPLE_RATE * 150) / 1000
        val total = stepSamples * 3 + tailSamples
        val buffer = DoubleArray(total)
        notes.forEachIndexed { idx, freq ->
            val start = idx * stepSamples
            val len = if (idx == notes.lastIndex) tailSamples else (SAMPLE_RATE * 140) / 1000
            for (j in 0 until len) {
                val pos = start + j
                if (pos >= total) break
                val t = j.toDouble() / SAMPLE_RATE
                val env = min(1.0, t / 0.005) * exp(-t * if (idx == notes.lastIndex) 9.0 else 15.0)
                buffer[pos] += (sin(2.0 * PI * freq * t) + 0.28 * sin(2.0 * PI * freq * 2.0 * t)) * env * 0.55
            }
        }
        return ShortArray(total) { i -> toPcm16(buffer[i] * volume) }
    }

    private fun toPcm16(sample: Double): Short {
        val clamped = sample.coerceIn(-0.98, 0.98)
        return (clamped * Short.MAX_VALUE).toInt().toShort()
    }

    companion object {
        private const val SAMPLE_RATE = 22_050
        private val YO_PENTATONIC_HZ = doubleArrayOf(
            587.33, // D5
            659.25, // E5
            783.99, // G5
            880.00, // A5
            987.77, // B5
            1174.66, // D6
            1318.51, // E6
            1567.98, // G6
        )
        private val STROKE_SCALE_HZ = doubleArrayOf(
            783.99, 830.61, 880.00, 987.77, 1046.50, 1174.66, 1244.51, 1318.51,
        )
    }
}
