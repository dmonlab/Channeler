package com.dmonlab.channeler.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import com.dmonlab.channeler.ui.theme.MotionSpecs

/**
 * Material 3 fade-through navigation motion used for every normal route change.
 *
 * Forward navigation, pop, and predictive-pop all use the same non-directional
 * fade-through pattern as bottom-navigation destination switches (matching
 * androidx.compose.material3 FadeThroughNavigationTransitions):
 * - the outgoing screen fades out over 90 ms and scales to 105%
 * - the incoming screen fades in and scales from 80% to 100% over 210 ms after 90 ms
 *
 * There is no horizontal slide. Durations honor the app's animation speed scale;
 * disabling animations resolves every route transition immediately.
 */
object NavigationTransitions {

    const val EXIT_DURATION_MILLIS = 90
    const val ENTER_DURATION_MILLIS = 210
    const val ENTER_DELAY_MILLIS = 90
    const val ENTER_START_SCALE = 0.8f
    const val EXIT_TARGET_SCALE = 1.05f

    fun exitMillis(motionSpecs: MotionSpecs): Int =
        motionSpecs.durationMillis(EXIT_DURATION_MILLIS)

    fun enterMillis(motionSpecs: MotionSpecs): Int =
        motionSpecs.durationMillis(ENTER_DURATION_MILLIS)

    fun enterDelayMillis(motionSpecs: MotionSpecs): Int =
        motionSpecs.durationMillis(ENTER_DELAY_MILLIS)

    private fun exitSpec(motionSpecs: MotionSpecs): FiniteAnimationSpec<Float> =
        tween(
            durationMillis = exitMillis(motionSpecs),
            easing = LinearEasing,
        )

    private fun enterFadeSpec(motionSpecs: MotionSpecs): FiniteAnimationSpec<Float> =
        tween(
            durationMillis = enterMillis(motionSpecs),
            delayMillis = enterDelayMillis(motionSpecs),
            easing = LinearEasing,
        )

    /** Incoming screen: fade in and scale from 80% after the outgoing screen exits. */
    fun enter(motionSpecs: MotionSpecs): EnterTransition {
        if (!motionSpecs.enabled) return EnterTransition.None
        return fadeIn(animationSpec = enterFadeSpec(motionSpecs)) +
            scaleIn(initialScale = ENTER_START_SCALE)
    }

    /** Outgoing screen: fade out and scale to 105% before the incoming screen appears. */
    fun exit(motionSpecs: MotionSpecs): ExitTransition {
        if (!motionSpecs.enabled) return ExitTransition.None
        return fadeOut(animationSpec = exitSpec(motionSpecs)) +
            scaleOut(targetScale = EXIT_TARGET_SCALE)
    }

    /** Back navigation uses the same fade-through motion as forward navigation. */
    fun popEnter(motionSpecs: MotionSpecs): EnterTransition = enter(motionSpecs)

    fun popExit(motionSpecs: MotionSpecs): ExitTransition = exit(motionSpecs)
}
