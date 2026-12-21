package com.dmonlab.channeler.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import com.dmonlab.channeler.ui.theme.MotionSpecs

/**
 * Material 3 Expressive shared-axis X navigation transitions.
 *
 * Destinations are opaque and slide edge-to-edge instead of cross-fading, so the
 * predictive back gesture (which seeks the pop transition by drag progress) previews
 * the previous screen sliding in cleanly rather than a ghosted double exposure of two
 * translucent screens.
 */
object NavigationTransitions {

    fun durationMillis(
        initialRoute: String?,
        targetRoute: String?,
        motionSpecs: MotionSpecs,
    ): Int {
        if (!motionSpecs.enabled) return 0
        return motionSpecs.durationMillis(
            AppRoutes.navigationTransitionMillis(initialRoute, targetRoute),
        )
    }

    /** Forward navigation: the target enters from the end, the current screen exits to the start. */
    fun enter(
        initialRoute: String?,
        targetRoute: String?,
        motionSpecs: MotionSpecs,
    ): EnterTransition {
        if (!motionSpecs.enabled) return EnterTransition.None
        return slideInHorizontally(
            animationSpec = motionSpecs.sharedAxis(durationMillis(initialRoute, targetRoute, motionSpecs)),
            initialOffsetX = { it },
        )
    }

    fun exit(
        initialRoute: String?,
        targetRoute: String?,
        motionSpecs: MotionSpecs,
    ): ExitTransition {
        if (!motionSpecs.enabled) return ExitTransition.None
        return slideOutHorizontally(
            animationSpec = motionSpecs.sharedAxis(durationMillis(initialRoute, targetRoute, motionSpecs)),
            targetOffsetX = { -it },
        )
    }

    /** Back navigation (including the predictive back preview): the target enters from the start. */
    fun popEnter(
        initialRoute: String?,
        targetRoute: String?,
        motionSpecs: MotionSpecs,
    ): EnterTransition {
        if (!motionSpecs.enabled) return EnterTransition.None
        return slideInHorizontally(
            animationSpec = motionSpecs.sharedAxis(durationMillis(initialRoute, targetRoute, motionSpecs)),
            initialOffsetX = { -it },
        )
    }

    fun popExit(
        initialRoute: String?,
        targetRoute: String?,
        motionSpecs: MotionSpecs,
    ): ExitTransition {
        if (!motionSpecs.enabled) return ExitTransition.None
        return slideOutHorizontally(
            animationSpec = motionSpecs.sharedAxis(durationMillis(initialRoute, targetRoute, motionSpecs)),
            targetOffsetX = { it },
        )
    }
}
