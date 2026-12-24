package com.dmonlab.channeler.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import com.dmonlab.channeler.ui.theme.MotionSpecs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationTransitionsTest {

    @Test
    fun disabledAnimationsResolveImmediately() {
        val off = MotionSpecs(enabled = false, speed = 2f)
        assertEquals(0, NavigationTransitions.exitMillis(off))
        assertEquals(0, NavigationTransitions.enterMillis(off))
        assertEquals(0, NavigationTransitions.enterDelayMillis(off))
        assertEquals(EnterTransition.None, NavigationTransitions.enter(off))
        assertEquals(ExitTransition.None, NavigationTransitions.exit(off))
        assertEquals(EnterTransition.None, NavigationTransitions.popEnter(off))
        assertEquals(ExitTransition.None, NavigationTransitions.popExit(off))
    }

    @Test
    fun allNavigationUsesFadeThroughAndIsSpeedScaled() {
        val normal = MotionSpecs(enabled = true, speed = 1f)
        assertNotEquals(EnterTransition.None, NavigationTransitions.enter(normal))
        assertNotEquals(ExitTransition.None, NavigationTransitions.exit(normal))
        assertNotEquals(EnterTransition.None, NavigationTransitions.popEnter(normal))
        assertNotEquals(ExitTransition.None, NavigationTransitions.popExit(normal))

        assertEquals(90, NavigationTransitions.exitMillis(normal))
        assertEquals(210, NavigationTransitions.enterMillis(normal))
        assertEquals(90, NavigationTransitions.enterDelayMillis(normal))

        val fast = MotionSpecs(enabled = true, speed = 2f)
        assertEquals(45, NavigationTransitions.exitMillis(fast))
        assertEquals(105, NavigationTransitions.enterMillis(fast))
        assertEquals(45, NavigationTransitions.enterDelayMillis(fast))

        val slow = MotionSpecs(enabled = true, speed = 0.5f)
        assertEquals(180, NavigationTransitions.exitMillis(slow))
        assertEquals(420, NavigationTransitions.enterMillis(slow))
        assertEquals(180, NavigationTransitions.enterDelayMillis(slow))
    }

    @Test
    fun fadeThroughMatchesMaterial3Spec() {
        assertEquals(0.8f, NavigationTransitions.ENTER_START_SCALE, 0f)
        assertEquals(1.05f, NavigationTransitions.EXIT_TARGET_SCALE, 0f)
        assertEquals(90, NavigationTransitions.EXIT_DURATION_MILLIS)
        assertEquals(210, NavigationTransitions.ENTER_DURATION_MILLIS)
        assertEquals(90, NavigationTransitions.ENTER_DELAY_MILLIS)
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
