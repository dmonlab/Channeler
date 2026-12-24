package com.dmonlab.channeler.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSettingsTest {

    @Test
    fun defaultsAreSaneForV1() {
        val settings = AppSettings()
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals(ThemePalette.DYNAMIC, settings.themePalette)
        assertEquals(1f, settings.uiScale)
        assertEquals(CardLayout.CLASSIC, settings.cardLayout)
        assertEquals(1f, settings.fontSizeScale)
        assertTrue(settings.animationsEnabled)
        assertEquals(1f, settings.animationSpeed)
        assertTrue(settings.videoMutedByDefault)
        assertTrue(settings.showNsfwToggleOnHome)
        assertTrue(settings.showNsfwBoards)
        assertEquals(NsfwStartupMode.REMEMBER, settings.nsfwStartupMode)
        assertTrue(settings.blurNsfwMediaPreviews)
        assertTrue(settings.boardCategoriesEnabled)
        assertEquals(null, settings.customBoardCategories)
        assertEquals(StartupScreen.PINNED, settings.startupScreen)
        assertFalse(settings.rememberLastScreen)
        assertTrue(settings.hiddenBoardCodes.isEmpty())
        assertEquals("4Chan", settings.effectiveDownloadSubfolder)
        assertFalse(settings.hasCustomDownloadFolder)
        assertEquals(ReplyLayout.CARDS, settings.replyLayout)
        assertTrue(settings.syncThreadWithMediaViewer)
        assertTrue(settings.boardLayoutOverrides.isEmpty())
        assertEquals(ThreadControlsPlacement.OVERFLOW, settings.threadControlsPlacement)
        assertFalse(settings.threadAutoRefreshEnabled)
        assertEquals(
            AppSettings.DEFAULT_THREAD_AUTO_REFRESH_INTERVAL_SECONDS,
            settings.threadAutoRefreshIntervalSeconds,
        )
    }

    @Test
    fun sanitizeClampsThreadAutoRefreshInterval() {
        assertEquals(
            AppSettings.MIN_THREAD_AUTO_REFRESH_INTERVAL_SECONDS,
            AppSettings(threadAutoRefreshIntervalSeconds = 1).sanitize().threadAutoRefreshIntervalSeconds,
        )
        assertEquals(
            AppSettings.MAX_THREAD_AUTO_REFRESH_INTERVAL_SECONDS,
            AppSettings(threadAutoRefreshIntervalSeconds = 9_999).sanitize().threadAutoRefreshIntervalSeconds,
        )
        assertEquals(
            120,
            AppSettings(threadAutoRefreshIntervalSeconds = 120).sanitize().threadAutoRefreshIntervalSeconds,
        )
    }

    @Test
    fun sanitizeClampsScalesSpeedsAndHandlesInvalidFloats() {
        val clamped = AppSettings(
            uiScale = 99f,
            fontSizeScale = 0.01f,
            animationSpeed = 42f,
        ).sanitize()
        assertEquals(AppSettings.MAX_UI_SCALE, clamped.uiScale)
        assertEquals(AppSettings.MIN_FONT_SCALE, clamped.fontSizeScale)
        assertEquals(AppSettings.MAX_ANIMATION_SPEED, clamped.animationSpeed)

        val invalid = AppSettings(
            uiScale = Float.NaN,
            fontSizeScale = Float.POSITIVE_INFINITY,
            animationSpeed = Float.NaN,
        ).sanitize()
        assertEquals(AppSettings.DEFAULT_UI_SCALE, invalid.uiScale)
        assertEquals(AppSettings.DEFAULT_FONT_SCALE, invalid.fontSizeScale)
        assertEquals(AppSettings.DEFAULT_ANIMATION_SPEED, invalid.animationSpeed)
    }

    @Test
    fun sanitizeSubfolderStripsTraversalAndFallsBackWhenBlank() {
        assertEquals("4Chan", AppSettings.sanitizeSubfolder(""))
        assertEquals("4Chan", AppSettings.sanitizeSubfolder("   "))
        assertEquals("4Chan", AppSettings.sanitizeSubfolder(".."))
        assertEquals("My Folder", AppSettings.sanitizeSubfolder("  My Folder  "))
        assertEquals("etcpasswd", AppSettings.sanitizeSubfolder("../../etc/passwd"))
        assertFalse(AppSettings.sanitizeSubfolder("a/b:c*d?e").contains("/"))
        assertEquals(
            "a".repeat(AppSettings.MAX_SUBFOLDER_LENGTH),
            AppSettings.sanitizeSubfolder("a".repeat(120)),
        )
    }

    @Test
    fun storedSubfolderKeepsTypingStateWhileEffectiveSubfolderFallsBack() {
        val settings = AppSettings(downloadSubfolder = "").sanitize()
        assertEquals("", settings.downloadSubfolder)
        assertEquals("4Chan", settings.effectiveDownloadSubfolder)

        val sanitized = AppSettings(downloadSubfolder = "My/Weird:Folder").sanitize()
        assertEquals("MyWeirdFolder", sanitized.downloadSubfolder)
        assertEquals("MyWeirdFolder", sanitized.effectiveDownloadSubfolder)
    }

    @Test
    fun sanitizeBoardCodesNormalizesCaseSlashesAndDropsBlanks() {
        val codes = AppSettings.sanitizeBoardCodes(setOf(" /G/ ", "pol", "", "  ", "B/"))
        assertEquals(setOf("g", "pol", "b"), codes)
    }

    @Test
    fun hasCustomDownloadFolderReflectsTreeUri() {
        assertTrue(AppSettings(downloadTreeUri = "content://tree/1").hasCustomDownloadFolder)
        assertFalse(AppSettings(downloadTreeUri = null).hasCustomDownloadFolder)
        assertFalse(AppSettings(downloadTreeUri = "   ").sanitize().hasCustomDownloadFolder)
    }
}
