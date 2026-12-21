package com.dmonlab.channeler.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import com.dmonlab.channeler.ui.theme.ExpressiveMotionTokens
import com.dmonlab.channeler.ui.theme.MotionSpecs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationTransitionsTest {

    @Test
    fun disabledAnimationsResolveImmediatelyWithoutFade() {
        val off = MotionSpecs(enabled = false, speed = 2f)
        assertEquals(0, NavigationTransitions.durationMillis(AppRoutes.BOARDS, AppRoutes.ARCHIVES, off))
        assertEquals(EnterTransition.None, NavigationTransitions.enter(AppRoutes.BOARDS, AppRoutes.ARCHIVES, off))
        assertEquals(ExitTransition.None, NavigationTransitions.exit(AppRoutes.BOARDS, AppRoutes.ARCHIVES, off))
        assertEquals(EnterTransition.None, NavigationTransitions.popEnter(AppRoutes.ARCHIVES, AppRoutes.BOARDS, off))
        assertEquals(ExitTransition.None, NavigationTransitions.popExit(AppRoutes.ARCHIVES, AppRoutes.BOARDS, off))
    }

    @Test
    fun enabledTransitionsUseSharedAxisSlidesAndAreSpeedScaled() {
        val normal = MotionSpecs(enabled = true, speed = 1f)
        val enter = NavigationTransitions.enter(AppRoutes.BOARDS, AppRoutes.ARCHIVES, normal)
        val exit = NavigationTransitions.exit(AppRoutes.BOARDS, AppRoutes.ARCHIVES, normal)
        val popEnter = NavigationTransitions.popEnter(AppRoutes.ARCHIVES, AppRoutes.BOARDS, normal)
        val popExit = NavigationTransitions.popExit(AppRoutes.ARCHIVES, AppRoutes.BOARDS, normal)
        assertNotEquals(EnterTransition.None, enter)
        assertNotEquals(ExitTransition.None, exit)
        assertNotEquals(EnterTransition.None, popEnter)
        assertNotEquals(ExitTransition.None, popExit)
        assertEquals(
            ExpressiveMotionTokens.SHORT_MILLIS,
            NavigationTransitions.durationMillis(AppRoutes.BOARDS, AppRoutes.ARCHIVES, normal),
        )

        val fast = MotionSpecs(enabled = true, speed = 2f)
        assertEquals(
            ExpressiveMotionTokens.SHORT_MILLIS / 2,
            NavigationTransitions.durationMillis(AppRoutes.BOARDS, AppRoutes.ARCHIVES, fast),
        )
        val slow = MotionSpecs(enabled = true, speed = 0.5f)
        assertEquals(
            ExpressiveMotionTokens.SHORT_MILLIS * 2,
            NavigationTransitions.durationMillis(AppRoutes.BOARDS, AppRoutes.ARCHIVES, slow),
        )
    }

    @Test
    fun archivesAndSettingsPairsUseMatchedCompactDuration() {
        val millis = AppRoutes.navigationTransitionMillis(AppRoutes.BOARDS, AppRoutes.SETTINGS)
        assertEquals(ExpressiveMotionTokens.SHORT_MILLIS, millis)
        assertEquals(
            millis,
            AppRoutes.navigationTransitionMillis(AppRoutes.SETTINGS, AppRoutes.BOARDS),
        )
        assertEquals(
            ExpressiveMotionTokens.SHORT_MILLIS,
            AppRoutes.navigationTransitionMillis(AppRoutes.ARCHIVES, AppRoutes.SETTINGS),
        )
        // Other route pairs keep the regular navigation fade.
        assertEquals(
            ExpressiveMotionTokens.FADE_MILLIS,
            AppRoutes.navigationTransitionMillis(AppRoutes.BOARDS, AppRoutes.THREAD_LIST),
        )
    }

    @Test
    fun shellTopBarIsAlwaysPresentAndBackOnlyOnPushedRoutes() {
        assertTrue(ShellTopBar.showsTopBar(AppRoutes.BOARDS))
        assertTrue(ShellTopBar.showsTopBar(AppRoutes.ARCHIVES))
        assertTrue(ShellTopBar.showsTopBar(AppRoutes.SETTINGS))
        assertTrue(ShellTopBar.showsTopBar(null))

        assertEquals(false, ShellTopBar.canNavigateBack(AppRoutes.BOARDS))
        assertEquals(false, ShellTopBar.canNavigateBack(null))
        assertEquals(false, ShellTopBar.canNavigateBack(AppRoutes.ARCHIVES))
        assertEquals(false, ShellTopBar.canNavigateBack(AppRoutes.SETTINGS))
        assertEquals(false, ShellTopBar.canNavigateBack(AppRoutes.FILTERS))
        assertTrue(ShellTopBar.canNavigateBack(AppRoutes.THREAD_LIST))
        assertTrue(ShellTopBar.canNavigateBack(AppRoutes.THREAD_DETAIL))
        assertTrue(ShellTopBar.canNavigateBack(AppRoutes.ARCHIVED_THREAD))

        assertTrue(ShellTopBar.showsBottomBar(AppRoutes.BOARDS))
        assertTrue(ShellTopBar.showsBottomBar(AppRoutes.ARCHIVES))
        assertTrue(ShellTopBar.showsBottomBar(AppRoutes.THREAD_LIST))
        assertEquals(false, ShellTopBar.showsBottomBar(AppRoutes.THREAD_DETAIL))
        assertEquals(AppRoutes.BOARDS, ShellTopBar.activeBottomRoute(AppRoutes.THREAD_LIST))
    }
}
