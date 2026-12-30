package com.example.audio

import java.util.Locale

/**
 * Pure helper utilities for the gradual sleep timer shared by music and noise beds.
 */
object SleepTimerHelper {
    const val FADE_WINDOW_SECONDS = 30
    val OPTIONS_MINUTES: List<Int?> = listOf(null, 15, 30, 60)

    /**
     * Smoothly attenuates audio gain during the final [fadeWindowSeconds] of the timer
     * using a gentle ease-out curve so sleep is never interrupted by an abrupt silence.
     */
    fun fadeMultiplier(
        remainingSeconds: Int,
        fadeWindowSeconds: Int = FADE_WINDOW_SECONDS
    ): Float {
        if (fadeWindowSeconds <= 0) return if (remainingSeconds > 0) 1f else 0f
        if (remainingSeconds <= 0) return 0f
        if (remainingSeconds >= fadeWindowSeconds) return 1f
        val linear = remainingSeconds.toFloat() / fadeWindowSeconds.toFloat()
        // Slightly curved fade sounds more natural to the human ear than linear dB drop
        return (linear * linear).coerceIn(0f, 1f)
    }

    fun formatCountdown(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.ROOT, "%d:%02d", mins, secs)
    }
}
