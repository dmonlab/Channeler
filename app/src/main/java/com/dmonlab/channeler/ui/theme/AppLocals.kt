package com.dmonlab.channeler.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import com.dmonlab.channeler.data.reading.ReadingHistoryRepository
import com.dmonlab.channeler.data.settings.AppSettings
import com.dmonlab.channeler.data.settings.AppSettings.Companion.sanitizeScale

/**
 * Animation preferences exposed through composition. `speed` multiplies animation speed
 * (2x runs twice as fast); when `enabled` is false durations collapse to 0 so transitions
 * and viewer fades happen instantly.
 */
data class AnimationSettings(
    val enabled: Boolean = true,
    val speed: Float = 1f,
) {
    private val safeSpeed: Float
        get() = sanitizeScale(
            speed,
            AppSettings.MIN_ANIMATION_SPEED,
            AppSettings.MAX_ANIMATION_SPEED,
            AppSettings.DEFAULT_ANIMATION_SPEED,
        )

    /** Scaled duration in milliseconds; `0` when animations are disabled. */
    fun durationMillis(baseMillis: Int): Int {
        if (!enabled) return 0
        return (baseMillis / safeSpeed).toInt().coerceAtLeast(1)
    }

    fun durationMillis(baseMillis: Long): Long {
        if (!enabled) return 0L
        return (baseMillis / safeSpeed).toLong().coerceAtLeast(1L)
    }
}

/** Current persisted app settings, available to any composable. */
val LocalAppSettings = staticCompositionLocalOf { AppSettings() }

/** Current animation settings, available to any composable. */
val LocalAnimationSettings = staticCompositionLocalOf { AnimationSettings() }

/** True when OS animators are disabled (reduced motion). Freezes ambient shimmer only. */
val LocalSystemReducedMotion = staticCompositionLocalOf { false }

/**
 * Persisted reading/view history, available to any composable that tracks read position,
 * viewed threads or viewed media. Null outside the app root (previews/tests).
 */
val LocalReadingHistory = staticCompositionLocalOf<ReadingHistoryRepository?> { null }
