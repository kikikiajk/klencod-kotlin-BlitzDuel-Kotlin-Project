package com.blitzduel.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight zero-asset sound synthesizer generating crisp arcade SFX in PCM.
 * Pre-generates buffers lazily off the main thread so gameplay taps feel instant.
 */
class SoundEffects {
    private val sampleRate = 22050
    private val executor = Executors.newSingleThreadExecutor()
    private val cache = mutableMapOf<Effect, ShortArray>()

    @Volatile
    var enabled: Boolean = true

    enum class Effect {
        TAP,
        JUMP,
        DOUBLE_JUMP,
        STAR,
        SUPER_GEM,
        BOMB,
        LIGHTNING_GO,
        FAKE_FLASH,
        FALSE_START,
        CRASH,
        ROUND_WIN,
        MATCH_WIN,
        COUNTDOWN_BEEP
    }

    init {
        executor.execute {
            Effect.entries.forEach { effect ->
                cache[effect] = synthesize(effect)
            }
        }
    }

    fun play(effect: Effect) {
        if (!enabled) return
        executor.execute {
            val pcm = cache[effect] ?: synthesize(effect).also { cache[effect] = it }
            playPcm(pcm)
        }
    }

    fun release() {
        executor.shutdownNow()
    }

    private fun playPcm(pcm: ShortArray) {
        val byteSize = pcm.size * 2
        if (byteSize <= 0) return
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(byteSize)
                .build()

            track.write(pcm, 0, pcm.size)
            track.setNotificationMarkerPosition(pcm.size)
            track.setPlaybackPositionUpdateListener(object :
                AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(t: AudioTrack?) {
                    try {
                        t?.stop()
                        t?.release()
                    } catch (_: IllegalStateException) {
                    }
                }

                override fun onPeriodicNotification(t: AudioTrack?) = Unit
            })
            track.play()
        } catch (_: Throwable) {
            // Audio device unavailable (e.g., muted headless env) — ignore safely.
        }
    }

    private fun synthesize(effect: Effect): ShortArray = when (effect) {
        Effect.TAP -> sweep(startHz = 540.0, endHz = 780.0, durationMs = 55, volume = 0.25)
        Effect.JUMP -> sweep(startHz = 280.0, endHz = 620.0, durationMs = 110, volume = 0.30)
        Effect.DOUBLE_JUMP -> sweep(startHz = 520.0, endHz = 1040.0, durationMs = 130, volume = 0.32)
        Effect.STAR -> sequence(
            listOf(
                ToneSpec(784.0, 70, 0.28),
                ToneSpec(1046.5, 95, 0.30)
            )
        )
        Effect.SUPER_GEM -> sequence(
            listOf(
                ToneSpec(880.0, 60, 0.28),
                ToneSpec(1174.7, 60, 0.28),
                ToneSpec(1568.0, 120, 0.32)
            )
        )
        Effect.BOMB -> sweep(startHz = 190.0, endHz = 55.0, durationMs = 240, volume = 0.45, wave = Wave.SQUARE)
        Effect.LIGHTNING_GO -> sequence(
            listOf(
                ToneSpec(880.0, 55, 0.36),
                ToneSpec(1320.0, 140, 0.38)
            )
        )
        Effect.FAKE_FLASH -> sweep(startHz = 420.0, endHz = 290.0, durationMs = 120, volume = 0.28, wave = Wave.TRIANGLE)
        Effect.FALSE_START -> sequence(
            listOf(
                ToneSpec(185.0, 120, 0.38, Wave.SQUARE),
                ToneSpec(145.0, 190, 0.38, Wave.SQUARE)
            )
        )
        Effect.CRASH -> sweep(startHz = 240.0, endHz = 60.0, durationMs = 280, volume = 0.42, wave = Wave.SQUARE)
        Effect.ROUND_WIN -> sequence(
            listOf(
                ToneSpec(523.25, 85, 0.30),
                ToneSpec(659.25, 85, 0.30),
                ToneSpec(783.99, 170, 0.34)
            )
        )
        Effect.MATCH_WIN -> sequence(
            listOf(
                ToneSpec(523.25, 95, 0.32),
                ToneSpec(659.25, 95, 0.32),
                ToneSpec(783.99, 95, 0.32),
                ToneSpec(1046.50, 260, 0.38)
            )
        )
        Effect.COUNTDOWN_BEEP -> sweep(startHz = 660.0, endHz = 660.0, durationMs = 90, volume = 0.24)
    }

    private enum class Wave { SINE, SQUARE, TRIANGLE }

    private data class ToneSpec(
        val freqHz: Double,
        val durationMs: Int,
        val volume: Double,
        val wave: Wave = Wave.SINE
    )

    private fun sweep(
        startHz: Double,
        endHz: Double,
        durationMs: Int,
        volume: Double,
        wave: Wave = Wave.SINE
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - t) * (if (t < 0.05) t / 0.05 else 1.0)
            val raw = sampleWave(phase, wave)
            out[i] = (raw * volume * env * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    private fun sequence(tones: List<ToneSpec>): ShortArray {
        val buffers = tones.map { spec ->
            val count = (sampleRate * spec.durationMs) / 1000
            val out = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / count.coerceAtLeast(1)
                val phase = 2.0 * PI * spec.freqHz * i / sampleRate
                val attack = if (t < 0.04) t / 0.04 else 1.0
                val decay = exp(-2.4 * t)
                val raw = sampleWave(phase, spec.wave)
                out[i] = (raw * spec.volume * attack * decay * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
            out
        }
        val total = buffers.sumOf { it.size }
        val result = ShortArray(total)
        var offset = 0
        for (b in buffers) {
            b.copyInto(result, offset)
            offset += b.size
        }
        return result
    }

    private fun sampleWave(phase: Double, wave: Wave): Double = when (wave) {
        Wave.SINE -> sin(phase)
        Wave.SQUARE -> if (sin(phase) >= 0.0) 0.7 else -0.7
        Wave.TRIANGLE -> {
            val normalized = (phase / (2.0 * PI)) % 1.0
            val p = if (normalized < 0) normalized + 1.0 else normalized
            4.0 * kotlin.math.abs(p - 0.5) - 1.0
        }
    }
}
