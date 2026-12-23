package com.dmonlab.channeler.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import com.dmonlab.channeler.ui.theme.MotionSpecs

/**
 * Material 3 Expressive navigation motion following the m3e-template spec.
 *
 * Forward navigation uses an RTL-aware edge-to-edge horizontal slide (280 ms,
 * FastOutSlowIn). Channeler app-specific override: bottom-navigation destinations
 * also slide laterally by tab order instead of M3's top-level fade-through, so
 * moving to a later tab slides forward and returning to an earlier tab — including
 * Home — slides in reverse. Pop and predictive-pop transitions for pushed screens
 * follow the Android full-screen surface predictive back spec over 300 ms with
 * cubic-bezier (0.1, 0.1, 0, 1):
 * - exiting page scales 100% -> 90% and fades out over the first 35% of progress
 * - entering page scales 110% -> 100% and fades in after the 35% progress threshold
 *
 * Destinations sit on opaque surfaces so predictive-back previews never expose the
 * window background. Durations honor the app's animation speed scale; disabling
 * animations resolves every route transition immediately.
 */
object NavigationTransitions {

    const val FORWARD_DURATION_MILLIS = 280
    const val PREDICTIVE_BACK_DURATION_MILLIS = 300
    const val FADE_THROUGH_THRESHOLD = 0.35f

    private val PredictiveBackEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

    fun direction(layoutDirection: LayoutDirection): Float =
        if (layoutDirection == LayoutDirection.Ltr) 1f else -1f

    /**
     * Transition direction for a route pair. Lateral moves between bottom-bar destinations
     * follow the tab order; hierarchical navigation keeps the layout's forward direction.
     */
    fun direction(
        initialRoute: String?,
        targetRoute: String?,
        layoutDirection: LayoutDirection,
    ): Float {
        val base = direction(layoutDirection)
        return if (isReverseTabSwitch(initialRoute, targetRoute)) -base else base
    }

    fun isTabSwitch(initialRoute: String?, targetRoute: String?): Boolean {
        val initialIndex = tabIndex(initialRoute)
        val targetIndex = tabIndex(targetRoute)
        return initialIndex >= 0 && targetIndex >= 0 && initialIndex != targetIndex
    }

    /** Slide direction for a pop between top-level tabs, or null for hierarchical pops. */
    fun popSlideDirection(
        initialRoute: String?,
        targetRoute: String?,
        layoutDirection: LayoutDirection,
    ): Float? =
        if (isTabSwitch(initialRoute, targetRoute)) {
            direction(initialRoute, targetRoute, layoutDirection)
        } else {
            null
        }

    private fun isReverseTabSwitch(initialRoute: String?, targetRoute: String?): Boolean {
        val initialIndex = tabIndex(initialRoute)
        val targetIndex = tabIndex(targetRoute)
        return initialIndex >= 0 && targetIndex >= 0 && targetIndex < initialIndex
    }

    private fun tabIndex(route: String?): Int =
        TopLevelDestination.entries.indexOfFirst { it.route == route }

    fun durationMillis(motionSpecs: MotionSpecs): Int =
        motionSpecs.durationMillis(FORWARD_DURATION_MILLIS)

    fun predictiveBackExitFadeMillis(motionSpecs: MotionSpecs): Int {
        if (!motionSpecs.enabled) return 0
        val total = motionSpecs.durationMillis(PREDICTIVE_BACK_DURATION_MILLIS)
        return (total * FADE_THROUGH_THRESHOLD).toInt().coerceAtLeast(1)
    }

    fun predictiveBackEnterFadeMillis(motionSpecs: MotionSpecs): Int {
        if (!motionSpecs.enabled) return 0
        val total = motionSpecs.durationMillis(PREDICTIVE_BACK_DURATION_MILLIS)
        return (total - predictiveBackExitFadeMillis(motionSpecs)).coerceAtLeast(1)
    }

    private fun forwardSlideSpec(motionSpecs: MotionSpecs): FiniteAnimationSpec<IntOffset> =
        tween(
            durationMillis = durationMillis(motionSpecs),
            easing = FastOutSlowInEasing,
        )

    private fun predictiveBackScaleSpec(motionSpecs: MotionSpecs): FiniteAnimationSpec<Float> =
        tween(
            durationMillis = motionSpecs.durationMillis(PREDICTIVE_BACK_DURATION_MILLIS),
            easing = PredictiveBackEasing,
        )

    private fun predictiveBackExitFadeSpec(motionSpecs: MotionSpecs): FiniteAnimationSpec<Float> =
        tween(
            durationMillis = predictiveBackExitFadeMillis(motionSpecs),
            easing = PredictiveBackEasing,
        )

    private fun predictiveBackEnterFadeSpec(motionSpecs: MotionSpecs): FiniteAnimationSpec<Float> =
        tween(
            durationMillis = predictiveBackEnterFadeMillis(motionSpecs),
            delayMillis = predictiveBackExitFadeMillis(motionSpecs),
            easing = PredictiveBackEasing,
        )

    /** Forward navigation: target enters from the end, current screen exits to the start. */
    fun enter(
        direction: Float,
        motionSpecs: MotionSpecs,
    ): EnterTransition {
        if (!motionSpecs.enabled) return EnterTransition.None
        return slideInHorizontally(
            animationSpec = forwardSlideSpec(motionSpecs),
            initialOffsetX = { fullWidth -> (fullWidth * direction).toInt() },
        )
    }

    fun exit(
        direction: Float,
        motionSpecs: MotionSpecs,
    ): ExitTransition {
        if (!motionSpecs.enabled) return ExitTransition.None
        return slideOutHorizontally(
            animationSpec = forwardSlideSpec(motionSpecs),
            targetOffsetX = { fullWidth -> (-fullWidth * direction).toInt() },
        )
    }

    /** Back navigation (including predictive preview): full-screen surface scale/fade. */
    fun popEnter(motionSpecs: MotionSpecs): EnterTransition {
        if (!motionSpecs.enabled) return EnterTransition.None
        return scaleIn(
            animationSpec = predictiveBackScaleSpec(motionSpecs),
            initialScale = 1.1f,
        ) + fadeIn(animationSpec = predictiveBackEnterFadeSpec(motionSpecs))
    }

    fun popExit(motionSpecs: MotionSpecs): ExitTransition {
        if (!motionSpecs.enabled) return ExitTransition.None
        return scaleOut(
            animationSpec = predictiveBackScaleSpec(motionSpecs),
            targetScale = 0.9f,
        ) + fadeOut(animationSpec = predictiveBackExitFadeSpec(motionSpecs))
    }

    /**
     * Pop between top-level tabs slides laterally in tab order (e.g. selecting Home from
     * another tab or returning to an earlier tab), while pushed-screen pops keep the
     * full-screen surface scale/fade spec.
     */
    fun popEnter(
        initialRoute: String?,
        targetRoute: String?,
        layoutDirection: LayoutDirection,
        motionSpecs: MotionSpecs,
    ): EnterTransition {
        val slideDirection = popSlideDirection(initialRoute, targetRoute, layoutDirection)
        return if (slideDirection != null) {
            enter(direction = slideDirection, motionSpecs = motionSpecs)
        } else {
            popEnter(motionSpecs)
        }
    }

    fun popExit(
        initialRoute: String?,
        targetRoute: String?,
        layoutDirection: LayoutDirection,
        motionSpecs: MotionSpecs,
    ): ExitTransition {
        val slideDirection = popSlideDirection(initialRoute, targetRoute, layoutDirection)
        return if (slideDirection != null) {
            exit(direction = slideDirection, motionSpecs = motionSpecs)
        } else {
            popExit(motionSpecs)
        }
    }
}
