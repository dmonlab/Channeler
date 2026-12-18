package com.dmonlab.channeler.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.dmonlab.channeler.data.settings.AppSettings
import com.dmonlab.channeler.data.settings.AppSettings.Companion.sanitizeScale

/** Base duration tokens (milliseconds at 1x speed) for duration-based transitions. */
object ExpressiveMotionTokens {
    const val FADE_MILLIS = 220
    const val SHORT_MILLIS = 160
    const val MEDIUM_MILLIS = 280
    const val LONG_MILLIS = 420
}

/**
 * Centralised Material 3 Expressive spring motion.
 *
 * Spatial surfaces (chips, toggles, selection pills, buttons) use snappy springs, larger
 * overlays (sheets, dialogs, the media viewer) use emphasized springs, and color/elevation
 * shifts use smooth non-bouncy springs. Stiffness scales with the square of the user's
 * animation speed multiplier (spring period ∝ 1/√stiffness), and turning animation effects
 * off resolves every transition with [snap] so state changes happen immediately without
 * leaving half-animated states behind.
 */
@Immutable
data class MotionSpecs(
    val enabled: Boolean = true,
    val speed: Float = AppSettings.DEFAULT_ANIMATION_SPEED,
) {
    // Resolve the speed once at construction so every spec/fade call below is a pure read
    // instead of re-running sanitization on each recomposition of animated list items.
    private val resolvedSpeed: Float = sanitizeScale(
        speed,
        AppSettings.MIN_ANIMATION_SPEED,
        AppSettings.MAX_ANIMATION_SPEED,
        AppSettings.DEFAULT_ANIMATION_SPEED,
    )

    private val speedSquared: Float = resolvedSpeed * resolvedSpeed

    /** Quick lightly bouncy press spring: scale 0.95 on press/release. */
    fun <T> press(): FiniteAnimationSpec<T> =
        if (!enabled) {
            snap()
        } else {
            spring(
                dampingRatio = 0.75f,
                stiffness = 300f * speedSquared,
            )
        }

    /** Medium-bouncy reveal spring for sheets, cards and overlays. */
    fun <T> expressiveReveal(): FiniteAnimationSpec<T> =
        if (!enabled) {
            snap()
        } else {
            spring(
                dampingRatio = 0.55f,
                stiffness = 260f * speedSquared,
            )
        }

    /** Non-bouncy standard state/progress/colour change spring. */
    fun <T> standard(): FiniteAnimationSpec<T> =
        if (!enabled) {
            snap()
        } else {
            spring(
                dampingRatio = 1f,
                stiffness = 420f * speedSquared,
            )
        }

    /** Quick 180ms fade for small content swaps. */
    fun <T> quickFade(): FiniteAnimationSpec<T> = fade(180)

    /** Snappy spatial spring for chips, toggles, buttons and selection indicators. */
    fun <T> snappy(): FiniteAnimationSpec<T> =
        if (!enabled) {
            snap()
        } else {
            spring(
                dampingRatio = 0.72f,
                stiffness = 1400f * speedSquared,
            )
        }

    /** Emphasized spring for sheets, dialogs, overlays and navigation transitions. */
    fun <T> emphasized(): FiniteAnimationSpec<T> =
        if (!enabled) {
            snap()
        } else {
            spring(
                dampingRatio = 0.82f,
                stiffness = 380f * speedSquared,
            )
        }

    /** Smooth non-bouncy spring for color, elevation and alpha shifts. */
    fun <T> smooth(): FiniteAnimationSpec<T> =
        if (!enabled) {
            snap()
        } else {
            spring(
                dampingRatio = 1f,
                stiffness = 620f * speedSquared,
            )
        }

    /** Fast spring for small icon/tint state changes. */
    fun <T> quick(): FiniteAnimationSpec<T> =
        if (!enabled) {
            snap()
        } else {
            spring(
                dampingRatio = 0.68f,
                stiffness = 1900f * speedSquared,
            )
        }

    /** Scaled fade/tween spec; collapses to [snap] when animations are disabled. */
    fun <T> fade(baseMillis: Int = ExpressiveMotionTokens.FADE_MILLIS): FiniteAnimationSpec<T> =
        if (!enabled) {
            snap()
        } else {
            tween(
                durationMillis = durationMillis(baseMillis),
                easing = FastOutSlowInEasing,
            )
        }

    /** Scaled duration in milliseconds; `0` when animations are disabled. */
    fun durationMillis(baseMillis: Int): Int {
        if (!enabled) return 0
        return (baseMillis / resolvedSpeed).toInt().coerceAtLeast(1)
    }

    fun durationMillis(baseMillis: Long): Long {
        if (!enabled) return 0L
        return (baseMillis / resolvedSpeed).toLong().coerceAtLeast(1L)
    }
}

/** Motion specs for the current app settings, available to any composable. */
val LocalMotionSpecs = staticCompositionLocalOf { MotionSpecs() }
