package com.dmonlab.channeler.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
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
 * Bottom-navigation destination switches use the Material 3 fade-through top-level
 * pattern (matching androidx.compose.material3 FadeThroughNavigationTransitions):
 * the outgoing screen fades out over 90 ms and scales to 105%, then the incoming
 * screen fades in and scales from 80% to 100% over 210 ms after a 90 ms delay.
 * Other forward navigation uses an RTL-aware edge-to-edge horizontal slide
 * (280 ms, FastOutSlowIn).
 * Pop and predictive-pop transitions follow the Android full-screen surface predictive
 * back spec over 300 ms with cubic-bezier (0.1, 0.1, 0, 1):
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
    const val TOP_LEVEL_EXIT_DURATION_MILLIS = 90
    const val TOP_LEVEL_ENTER_DURATION_MILLIS = 210
    const val TOP_LEVEL_ENTER_DELAY_MILLIS = 90
    const val TOP_LEVEL_ENTER_START_SCALE = 0.8f
    const val TOP_LEVEL_EXIT_TARGET_SCALE = 1.05f

    private val PredictiveBackEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

    fun direction(layoutDirection: LayoutDirection): Float =
        if (layoutDirection == LayoutDirection.Ltr) 1f else -1f

    /** True when navigating between two distinct top-level bottom-bar destinations. */
    fun isTopLevelSwitch(initialRoute: String?, targetRoute: String?): Boolean =
        initialRoute != null &&
            targetRoute != null &&
            initialRoute != targetRoute &&
            AppRoutes.isTopLevel(initialRoute) &&
            AppRoutes.isTopLevel(targetRoute)

    fun durationMillis(motionSpecs: MotionSpecs): Int =
        motionSpecs.durationMillis(FORWARD_DURATION_MILLIS)

    fun topLevelExitMillis(motionSpecs: MotionSpecs): Int =
        motionSpecs.durationMillis(TOP_LEVEL_EXIT_DURATION_MILLIS)

    fun topLevelEnterMillis(motionSpecs: MotionSpecs): Int =
        motionSpecs.durationMillis(TOP_LEVEL_ENTER_DURATION_MILLIS)

    fun topLevelEnterDelayMillis(motionSpecs: MotionSpecs): Int =
        motionSpecs.durationMillis(TOP_LEVEL_ENTER_DELAY_MILLIS)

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

    private fun topLevelExitSpec(motionSpecs: MotionSpecs): FiniteAnimationSpec<Float> =
        tween(
            durationMillis = topLevelExitMillis(motionSpecs),
            easing = LinearEasing,
        )

    private fun topLevelEnterFadeSpec(motionSpecs: MotionSpecs): FiniteAnimationSpec<Float> =
        tween(
            durationMillis = topLevelEnterMillis(motionSpecs),
            delayMillis = topLevelEnterDelayMillis(motionSpecs),
            easing = LinearEasing,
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

    /** Bottom-navigation switch: Material 3 top-level fade-through. */
    fun topLevelEnter(motionSpecs: MotionSpecs): EnterTransition {
        if (!motionSpecs.enabled) return EnterTransition.None
        return fadeIn(animationSpec = topLevelEnterFadeSpec(motionSpecs)) +
            scaleIn(initialScale = TOP_LEVEL_ENTER_START_SCALE)
    }

    fun topLevelExit(motionSpecs: MotionSpecs): ExitTransition {
        if (!motionSpecs.enabled) return ExitTransition.None
        return fadeOut(animationSpec = topLevelExitSpec(motionSpecs)) +
            scaleOut(targetScale = TOP_LEVEL_EXIT_TARGET_SCALE)
    }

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
}
