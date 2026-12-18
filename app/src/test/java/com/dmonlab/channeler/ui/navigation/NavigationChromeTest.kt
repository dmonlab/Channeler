package com.dmonlab.channeler.ui.navigation

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationChromeTest {

    @Test
    fun shellUsesFourTopLevelDestinations() {
        val routes = TopLevelDestination.entries.map { it.route }
        assertEquals(
            listOf(AppRoutes.BOARDS, AppRoutes.ARCHIVES, AppRoutes.FILTERS, AppRoutes.SETTINGS),
            routes,
        )
        assertTrue(AppRoutes.isTopLevel(AppRoutes.FILTERS))
        assertTrue(AppRoutes.isTopLevel(AppRoutes.ARCHIVES))
        assertTrue(AppRoutes.isTopLevel(AppRoutes.SETTINGS))
        assertFalse(AppRoutes.isTopLevel(AppRoutes.THREAD_LIST))
    }

    @Test
    fun archivesFiltersAndSettingsAreDistinctPushedRoutes() {
        assertTrue(AppRoutes.ARCHIVES != AppRoutes.BOARDS)
        assertTrue(AppRoutes.FILTERS != AppRoutes.BOARDS)
        assertTrue(AppRoutes.SETTINGS != AppRoutes.BOARDS)
        assertTrue(AppRoutes.FILTERS != AppRoutes.SETTINGS)
    }

    @Test
    fun shellScrollPaddingUsesSystemBottomInsetOnlyPlusCallerGap() {
        val insets = ShellChromeInsets(bottom = 24.dp)
        assertEquals(24.dp, insets.scrollContentBottomPadding())
        assertEquals(48.dp, insets.scrollContentBottomPadding(24.dp))

        val noChrome = ShellChromeInsets()
        assertEquals(24.dp, noChrome.scrollContentBottomPadding(24.dp))
        assertEquals(
            24.dp,
            ShellChromeInsets(bottom = (-8).dp).scrollContentBottomPadding(24.dp),
        )
        assertEquals(
            24.dp,
            ShellChromeInsets(bottom = Float.NaN.dp).scrollContentBottomPadding(24.dp),
        )
        assertEquals(
            24.dp,
            ShellChromeInsets(bottom = 24.dp).scrollContentBottomPadding((-4).dp),
        )
    }

    @Test
    fun archivesAndSettingsUseShorterNavigationFadeThanOtherRoutes() {
        val shortFade = AppRoutes.navigationFadeMillis(AppRoutes.ARCHIVES)
        assertEquals(shortFade, AppRoutes.navigationFadeMillis(AppRoutes.SETTINGS))
        assertTrue(shortFade > 0)
        assertTrue(AppRoutes.navigationFadeMillis(AppRoutes.BOARDS) > shortFade)
        assertTrue(AppRoutes.navigationFadeMillis(AppRoutes.FILTERS) > shortFade)
    }

    @Test
    fun compactFadeRouteOnlyMatchesArchivesAndSettings() {
        assertTrue(AppRoutes.isCompactFadeRoute(AppRoutes.ARCHIVES))
        assertTrue(AppRoutes.isCompactFadeRoute(AppRoutes.SETTINGS))
        assertFalse(AppRoutes.isCompactFadeRoute(AppRoutes.BOARDS))
        assertFalse(AppRoutes.isCompactFadeRoute(AppRoutes.FILTERS))
        assertFalse(AppRoutes.isCompactFadeRoute(null))
    }

    @Test
    fun routeBuildersEncodeBoardCodesAndThreadIds() {
        assertEquals("threads/g", AppRoutes.threadList("g"))
        assertEquals("thread/g/123", AppRoutes.threadDetail("g", 123L))
        assertEquals("archive_thread/vg/456", AppRoutes.archivedThread("vg", 456L))
    }
}
