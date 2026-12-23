package com.example.domain

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes the 8-second upbeat splash soundtrack in memory (zero external audio files):
 * - light cheerful melody throughout
 * - soft auto engine putter (2-4s)
 * - two short auto horn beeps (~3.25s)
 * - school bell shimmer (~4.75s)
 * - sparkle ascending chime on logo bounce (~6.35s)
 */
object SplashAudioPlayer {
    private const val SAMPLE_RATE = 22_050
    private const val DURATION_SECONDS = 8.0

    suspend fun playSplashSoundtrack() = withContext(Dispatchers.IO) {
        val totalSamples = (SAMPLE_RATE * DURATION_SECONDS).toInt()
        val pcm = ShortArray(totalSamples)

        // Generate the PCM buffer off the main thread
        val melodyNotes = listOf(
            // (startSec, freqHz, durSec, amp)
            0.15 to 523.25, 0.45 to 659.25, 0.75 to 783.99, 1.05 to 659.25,
            1.35 to 880.00, 1.65 to 783.99,
            2.00 to 523.25, 2.28 to 587.33, 2.56 to 659.25, 2.84 to 783.99,
            3.12 to 659.25, 3.68 to 783.99, 3.96 to 880.00,
            4.25 to 783.99, 4.55 to 659.25, 5.20 to 698.46, 5.50 to 783.99,
            5.80 to 880.00,
            6.10 to 523.25, 6.40 to 659.25, 6.70 to 783.99, 7.00 to 1046.50
        )

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var sample = 0.0

            // 1. Light upbeat plucked melody
            for ((start, freq) in melodyNotes) {
                val dt = t - start
                if (dt in 0.0..0.34) {
                    val env = exp(-dt * 9.5) * (dt / 0.008).coerceAtMost(1.0)
                    sample += 0.14 * env * (sin(2.0 * PI * freq * dt) + 0.25 * sin(4.0 * PI * freq * dt))
                }
            }

            // 2. Soft engine putter (1.9s -> 4.2s)
            if (t in 1.9..4.2) {
                val fadeIn = ((t - 1.9) / 0.3).coerceIn(0.0, 1.0)
                val fadeOut = ((4.2 - t) / 0.4).coerceIn(0.0, 1.0)
                val chug = 0.5 + 0.5 * sin(2.0 * PI * 14.0 * t)
                val tone = sin(2.0 * PI * (68.0 + 6.0 * chug) * t)
                sample += 0.06 * fadeIn * fadeOut * chug * tone
            }

            // 3. Two short friendly horn beeps (3.22s & 3.44s)
            for (beepStart in listOf(3.22, 3.44)) {
                val dt = t - beepStart
                if (dt in 0.0..0.14) {
                    val env = (dt / 0.012).coerceAtMost(1.0) * ((0.14 - dt) / 0.02).coerceAtMost(1.0)
                    sample += 0.18 * env * (
                        0.6 * sin(2.0 * PI * 440.0 * dt) +
                            0.4 * sin(2.0 * PI * 554.37 * dt)
                        )
                }
            }

            // 4. School bell shimmer (4.70s -> 5.45s)
            if (t in 4.70..5.45) {
                val dt = t - 4.70
                val ringMod = 0.6 + 0.4 * sin(2.0 * PI * 18.0 * dt)
                val env = exp(-dt * 4.2)
                sample += 0.16 * env * ringMod * (
                    sin(2.0 * PI * 1318.5 * dt) +
                        0.55 * sin(2.0 * PI * 2637.0 * dt)
                    )
            }

            // 5. Sparkle ascending chime on logo reveal (6.30s -> 7.60s)
            val sparkles = listOf(6.30 to 1046.5, 6.42 to 1318.5, 6.54 to 1568.0, 6.66 to 2093.0)
            for ((start, freq) in sparkles) {
                val dt = t - start
                if (dt in 0.0..0.75) {
                    val env = exp(-dt * 5.2) * (dt / 0.008).coerceAtMost(1.0)
                    sample += 0.16 * env * sin(2.0 * PI * freq * dt)
                }
            }

            // Soft master fade-out at end
            val tailFade = if (t > 7.55) ((8.0 - t) / 0.45).coerceIn(0.0, 1.0) else 1.0
            val clamped = (sample * tailFade).coerceIn(-0.92, 0.92)
            pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }

        if (!coroutineContext.isActive) return@withContext

        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, totalSamples * 2))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()

            val startMs = System.currentTimeMillis()
            while (coroutineContext.isActive && System.currentTimeMillis() - startMs < 7950L) {
                Thread.sleep(60L)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            // Fail silently on headless / muted devices
        } finally {
            runCatching {
                track?.stop()
                track?.release()
            }
        }
    }
}
