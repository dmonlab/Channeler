package com.dmonlab.channeler.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.ui.unit.LayoutDirection
import com.dmonlab.channeler.ui.theme.MotionSpecs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationTransitionsTest {

    @Test
    fun disabledAnimationsResolveImmediately() {
        val off = MotionSpecs(enabled = false, speed = 2f)
        assertEquals(0, NavigationTransitions.durationMillis(off))
        assertEquals(0, NavigationTransitions.predictiveBackExitFadeMillis(off))
        assertEquals(0, NavigationTransitions.predictiveBackEnterFadeMillis(off))
        assertEquals(EnterTransition.None, NavigationTransitions.enter(1f, off))
        assertEquals(ExitTransition.None, NavigationTransitions.exit(1f, off))
        assertEquals(EnterTransition.None, NavigationTransitions.popEnter(off))
        assertEquals(ExitTransition.None, NavigationTransitions.popExit(off))
    }

    @Test
    fun enabledTransitionsUseTemplateDurationsAndAreSpeedScaled() {
        val normal = MotionSpecs(enabled = true, speed = 1f)
        assertNotEquals(EnterTransition.None, NavigationTransitions.enter(1f, normal))
        assertNotEquals(ExitTransition.None, NavigationTransitions.exit(1f, normal))
        assertNotEquals(EnterTransition.None, NavigationTransitions.popEnter(normal))
        assertNotEquals(ExitTransition.None, NavigationTransitions.popExit(normal))

        assertEquals(280, NavigationTransitions.durationMillis(normal))
        assertEquals(105, NavigationTransitions.predictiveBackExitFadeMillis(normal))
        assertEquals(195, NavigationTransitions.predictiveBackEnterFadeMillis(normal))

        val fast = MotionSpecs(enabled = true, speed = 2f)
        assertEquals(140, NavigationTransitions.durationMillis(fast))
        assertEquals(52, NavigationTransitions.predictiveBackExitFadeMillis(fast))
        assertEquals(98, NavigationTransitions.predictiveBackEnterFadeMillis(fast))

        val slow = MotionSpecs(enabled = true, speed = 0.5f)
        assertEquals(560, NavigationTransitions.durationMillis(slow))
        assertEquals(210, NavigationTransitions.predictiveBackExitFadeMillis(slow))
        assertEquals(390, NavigationTransitions.predictiveBackEnterFadeMillis(slow))
    }

    @Test
    fun forwardSlideDirectionIsRtlAware() {
        assertEquals(1f, NavigationTransitions.direction(LayoutDirection.Ltr), 0f)
        assertEquals(-1f, NavigationTransitions.direction(LayoutDirection.Rtl), 0f)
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
