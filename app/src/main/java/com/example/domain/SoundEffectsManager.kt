package com.example.domain

import android.media.AudioManager
import android.media.ToneGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Lightweight, zero-asset sound feedback manager for driver interactions.
 * Uses Android's built-in ToneGenerator and fails silently on headless/muted devices.
 */
object SoundEffectsManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun playTap(enabled: Boolean = true) {
        if (!enabled) return
        playTone(ToneGenerator.TONE_PROP_BEEP, 35, 30)
    }

    fun playSuccess(enabled: Boolean = true) {
        if (!enabled) return
        scope.launch {
            playToneSync(ToneGenerator.TONE_PROP_ACK, 80, 50)
        }
    }

    fun playSave(enabled: Boolean = true) {
        if (!enabled) return
        scope.launch {
            playToneSync(ToneGenerator.TONE_PROP_BEEP2, 70, 45)
        }
    }

    fun playPayment(enabled: Boolean = true) {
        if (!enabled) return
        scope.launch {
            playToneSync(ToneGenerator.TONE_PROP_BEEP, 65, 50)
            delay(85)
            playToneSync(ToneGenerator.TONE_PROP_ACK, 120, 60)
        }
    }

    fun playError(enabled: Boolean = true) {
        if (!enabled) return
        scope.launch {
            playToneSync(ToneGenerator.TONE_PROP_NACK, 140, 50)
        }
    }

    private fun playTone(toneType: Int, durationMs: Int, volume: Int) {
        scope.launch {
            playToneSync(toneType, durationMs, volume)
        }
    }

    private fun playToneSync(toneType: Int, durationMs: Int, volume: Int) {
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, volume)
            try {
                tg.startTone(toneType, durationMs)
                Thread.sleep((durationMs + 25).toLong())
            } finally {
                tg.release()
            }
        }
    }
}
