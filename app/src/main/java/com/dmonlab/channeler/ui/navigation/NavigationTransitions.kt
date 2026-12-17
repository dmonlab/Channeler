package com.dmonlab.channeler.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import com.dmonlab.channeler.ui.theme.MotionSpecs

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

    fun enter(
        initialRoute: String?,
        targetRoute: String?,
        motionSpecs: MotionSpecs,
    ): EnterTransition {
        if (!motionSpecs.enabled) return EnterTransition.None
        return fadeIn(animationSpec = motionSpecs.fade(durationMillis(initialRoute, targetRoute, motionSpecs)))
    }

    fun exit(
        initialRoute: String?,
        targetRoute: String?,
        motionSpecs: MotionSpecs,
    ): ExitTransition {
        if (!motionSpecs.enabled) return ExitTransition.None
        return fadeOut(animationSpec = motionSpecs.fade(durationMillis(initialRoute, targetRoute, motionSpecs)))
    }
}
