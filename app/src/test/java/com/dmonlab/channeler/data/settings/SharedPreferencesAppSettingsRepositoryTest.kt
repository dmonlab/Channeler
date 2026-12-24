package com.dmonlab.channeler.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedPreferencesAppSettingsRepositoryTest {

    @Test
    fun loadsDefaultsWhenStoreIsEmpty() {
        val repository = SharedPreferencesAppSettingsRepository(InMemorySettingsKeyValueStore())
        assertEquals(AppSettings(), repository.settings.value)
    }

    @Test
    fun settingsUpdatesAreEmittedAndPersistedAcrossRestarts() {
        val store = InMemorySettingsKeyValueStore()
        val repository = SharedPreferencesAppSettingsRepository(store)

        repository.setThemeMode(ThemeMode.DARK)
        repository.setThemePalette(ThemePalette.DYNAMIC)
        repository.setUiScale(1.15f)
        repository.setCardLayout(CardLayout.LIST)
        repository.setReplyLayout(ReplyLayout.FLAT)
        repository.setBoardCardLayout("/G/", CardLayout.GALLERY)
        repository.setBoardReplyLayout("g", ReplyLayout.MINIMAL)
        repository.setBoardCardLayout("pol", CardLayout.COMPACT)
        repository.setThumbnailAspectMode(ThumbnailAspectMode.FULL_ASPECT)
        repository.setFontScale(1.2f)
        repository.setAnimationsEnabled(false)
        repository.setAnimationSpeed(2f)
        repository.setVideoMutedByDefault(false)
        repository.setHighQualityImagePreviews(true)
        repository.setSyncThreadWithMediaViewer(false)
        repository.setShowNsfwToggleOnHome(false)
        repository.setShowNsfwBoards(false)
        repository.setBlurNsfwMediaPreviews(false)
        repository.setBoardCategoriesEnabled(false)
        repository.setStartupScreen(StartupScreen.LAST_PAGE)
        repository.setCustomBoardCategories(
            listOf(BoardCategory("Favorites", setOf(" /G/ ", "pol"))),
        )
        repository.setHiddenBoardCodes(setOf(" /G/ ", "pol"))
        repository.setPinnedBoardCodes(setOf(" /G/ ", "pol"))
        repository.setDownloadSubfolder("My Folder")
        repository.setDownloadTreeUri("content://com.android.externalstorage.documents/tree/primary%3ADownload")

        val live = repository.settings.value
        assertEquals(ThemeMode.DARK, live.themeMode)
        assertEquals(ThemePalette.DYNAMIC, live.themePalette)
        assertEquals(1.15f, live.uiScale, 0.0001f)
        assertEquals(CardLayout.LIST, live.cardLayout)
        assertEquals(ReplyLayout.FLAT, live.replyLayout)
        assertEquals(CardLayout.GALLERY, live.cardLayoutFor("g"))
        assertEquals(ReplyLayout.MINIMAL, live.replyLayoutFor("G"))
        assertEquals(CardLayout.COMPACT, live.cardLayoutFor("pol"))
        assertEquals(ReplyLayout.FLAT, live.replyLayoutFor("pol"))
        assertTrue(live.hasBoardLayoutOverride("g"))
        assertFalse(live.hasBoardLayoutOverride("a"))
        assertEquals(ThumbnailAspectMode.FULL_ASPECT, live.thumbnailAspectMode)
        assertEquals(1.2f, live.fontSizeScale, 0.0001f)
        assertFalse(live.animationsEnabled)
        assertEquals(2f, live.animationSpeed, 0.0001f)
        assertFalse(live.videoMutedByDefault)
        assertTrue(live.highQualityImagePreviews)
        assertFalse(live.syncThreadWithMediaViewer)
        assertFalse(live.showNsfwToggleOnHome)
        assertFalse(live.showNsfwBoards)
        assertFalse(live.blurNsfwMediaPreviews)
        assertFalse(live.boardCategoriesEnabled)
        assertEquals(StartupScreen.LAST_PAGE, live.startupScreen)
        assertEquals(
            listOf(BoardCategory("Favorites", setOf("g", "pol"))),
            live.customBoardCategories,
        )
        assertEquals(setOf("g", "pol"), live.hiddenBoardCodes)
        assertEquals(setOf("g", "pol"), live.pinnedBoardCodes)
        assertEquals("My Folder", live.downloadSubfolder)
        assertTrue(live.hasCustomDownloadFolder)

        // A second repository over the same store simulates an app restart.
        val restarted = SharedPreferencesAppSettingsRepository(store).settings.value
        assertEquals(live, restarted)
    }

    @Test
    fun threadAutoRefreshSettingsPersistAndClampInterval() {
        val store = InMemorySettingsKeyValueStore()
        val repository = SharedPreferencesAppSettingsRepository(store)
        assertFalse(repository.settings.value.threadAutoRefreshEnabled)
        assertEquals(
            AppSettings.DEFAULT_THREAD_AUTO_REFRESH_INTERVAL_SECONDS,
            repository.settings.value.threadAutoRefreshIntervalSeconds,
        )

        repository.setThreadAutoRefreshEnabled(true)
        repository.setThreadAutoRefreshInterval(120)
        val enabled = repository.settings.value
        assertTrue(enabled.threadAutoRefreshEnabled)
        assertEquals(120, enabled.threadAutoRefreshIntervalSeconds)

        val restarted = SharedPreferencesAppSettingsRepository(store).settings.value
        assertTrue(restarted.threadAutoRefreshEnabled)
        assertEquals(120, restarted.threadAutoRefreshIntervalSeconds)

        repository.setThreadAutoRefreshInterval(1)
        assertEquals(
            AppSettings.MIN_THREAD_AUTO_REFRESH_INTERVAL_SECONDS,
            repository.settings.value.threadAutoRefreshIntervalSeconds,
        )
        repository.setThreadAutoRefreshInterval(9_999)
        assertEquals(
            AppSettings.MAX_THREAD_AUTO_REFRESH_INTERVAL_SECONDS,
            repository.settings.value.threadAutoRefreshIntervalSeconds,
        )
        repository.setThreadAutoRefreshEnabled(false)
        assertFalse(SharedPreferencesAppSettingsRepository(store).settings.value.threadAutoRefreshEnabled)
    }

    @Test
    fun threadControlsPlacementPersistsAndDefaultsToOverflow() {
        val store = InMemorySettingsKeyValueStore()
        val repository = SharedPreferencesAppSettingsRepository(store)
        assertEquals(ThreadControlsPlacement.OVERFLOW, repository.settings.value.threadControlsPlacement)

        repository.setThreadControlsPlacement(ThreadControlsPlacement.TOP)
        assertEquals(ThreadControlsPlacement.TOP, repository.settings.value.threadControlsPlacement)
        assertEquals(
            ThreadControlsPlacement.TOP,
            SharedPreferencesAppSettingsRepository(store).settings.value.threadControlsPlacement,
        )

        store.putString("thread_controls_placement", "BOGUS")
        assertEquals(
            ThreadControlsPlacement.OVERFLOW,
            SharedPreferencesAppSettingsRepository(store).settings.value.threadControlsPlacement,
        )
    }

    @Test
    fun nsfwStartupModeControlsToggleStateOnLaunch() {
        val rememberStore = InMemorySettingsKeyValueStore()
        val rememberRepo = SharedPreferencesAppSettingsRepository(rememberStore)
        assertEquals(NsfwStartupMode.REMEMBER, rememberRepo.settings.value.nsfwStartupMode)

        rememberRepo.setShowNsfwBoards(false)
        assertFalse(SharedPreferencesAppSettingsRepository(rememberStore).settings.value.showNsfwBoards)
        rememberStore.putBoolean("show_nsfw_boards", true)
        assertTrue(SharedPreferencesAppSettingsRepository(rememberStore).settings.value.showNsfwBoards)

        // On always launches on, even when the last remembered state was off.
        val onRepo = SharedPreferencesAppSettingsRepository(rememberStore)
        onRepo.setNsfwStartupMode(NsfwStartupMode.ON)
        rememberStore.putBoolean("show_nsfw_boards", false)
        val restartedOn = SharedPreferencesAppSettingsRepository(rememberStore)
        assertEquals(NsfwStartupMode.ON, restartedOn.settings.value.nsfwStartupMode)
        assertTrue(restartedOn.settings.value.showNsfwBoards)

        // Off always launches off, even when the last remembered state was on.
        val offRepo = SharedPreferencesAppSettingsRepository(rememberStore)
        offRepo.setNsfwStartupMode(NsfwStartupMode.OFF)
        rememberStore.putBoolean("show_nsfw_boards", true)
        val restartedOff = SharedPreferencesAppSettingsRepository(rememberStore)
        assertEquals(NsfwStartupMode.OFF, restartedOff.settings.value.nsfwStartupMode)
        assertFalse(restartedOff.settings.value.showNsfwBoards)

        // Remember restores the last persisted toggle state.
        val rememberAgain = SharedPreferencesAppSettingsRepository(rememberStore)
        rememberAgain.setNsfwStartupMode(NsfwStartupMode.REMEMBER)
        val restartedRemember = SharedPreferencesAppSettingsRepository(rememberStore)
        assertEquals(NsfwStartupMode.REMEMBER, restartedRemember.settings.value.nsfwStartupMode)
        assertTrue(restartedRemember.settings.value.showNsfwBoards)
    }

    @Test
    fun nsfwToggleChangesAreRememberedWhileForcedStartupModeIsActive() {
        val store = InMemorySettingsKeyValueStore()
        val repository = SharedPreferencesAppSettingsRepository(store)
        repository.setNsfwStartupMode(NsfwStartupMode.ON)

        // Toggling during the session still records the last state for Remember mode.
        repository.setShowNsfwBoards(false)

        val restartedOn = SharedPreferencesAppSettingsRepository(store)
        assertTrue(restartedOn.settings.value.showNsfwBoards)

        restartedOn.setNsfwStartupMode(NsfwStartupMode.REMEMBER)
        assertFalse(
            SharedPreferencesAppSettingsRepository(store).settings.value.showNsfwBoards,
        )
    }

    @Test
    fun customBoardCategoriesCanBeResetToDefaults() {
        val store = InMemorySettingsKeyValueStore()
        val repository = SharedPreferencesAppSettingsRepository(store)
        assertNull(repository.settings.value.customBoardCategories)

        repository.setCustomBoardCategories(listOf(BoardCategory("Favorites", setOf("g"))))
        assertEquals(
            listOf(BoardCategory("Favorites", setOf("g"))),
            repository.settings.value.customBoardCategories,
        )

        repository.resetBoardCategories()
        assertNull(repository.settings.value.customBoardCategories)
        assertNull(store.getString("custom_board_categories"))
    }

    @Test
    fun invalidPersistedValuesAreSanitizedOnLoad() {
        val store = InMemorySettingsKeyValueStore()
        store.putString("theme_mode", "NOT_A_MODE")
        store.putString("theme_palette", "NOT_A_PALETTE")
        store.putString("layout_type", "BOGUS")
        store.putString("card_layout", "BOGUS")
        store.putFloat("ui_scale", 0f)
        store.putFloat("font_scale", 99f)
        store.putFloat("animation_speed", -5f)
        store.putStringSet("hidden_board_codes", setOf(" /G/ ", "", "Pol"))
        store.putStringSet("pinned_board_codes", setOf(" /B/ ", "", "Pol"))
        store.putString("download_subfolder", "bad/name:*")
        store.putString("download_tree_uri", "   ")

        val settings = SharedPreferencesAppSettingsRepository(store).settings.value

        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals(ThemePalette.DYNAMIC, settings.themePalette)
        assertEquals(CardLayout.CLASSIC, settings.cardLayout)
        assertEquals(AppSettings.MIN_UI_SCALE, settings.uiScale, 0.0001f)
        assertEquals(AppSettings.MAX_FONT_SCALE, settings.fontSizeScale, 0.0001f)
        assertEquals(AppSettings.MIN_ANIMATION_SPEED, settings.animationSpeed, 0.0001f)
        assertEquals(setOf("g", "pol"), settings.hiddenBoardCodes)
        assertEquals(setOf("b", "pol"), settings.pinnedBoardCodes)
        assertEquals("badname", settings.downloadSubfolder)
        assertNull(settings.downloadTreeUri)
    }

    @Test
    fun boardVisibilityTogglesUpdateHiddenSet() {
        val repository = SharedPreferencesAppSettingsRepository(InMemorySettingsKeyValueStore())

        repository.setBoardVisible("/G/", false)
        assertEquals(setOf("g"), repository.settings.value.hiddenBoardCodes)

        repository.setBoardVisible("g", true)
        assertTrue(repository.settings.value.hiddenBoardCodes.isEmpty())

        repository.setBoardVisible("pol", false)
        repository.setBoardVisible("b", false)
        assertEquals(setOf("pol", "b"), repository.settings.value.hiddenBoardCodes)

        repository.setHiddenBoardCodes(emptySet())
        assertTrue(repository.settings.value.hiddenBoardCodes.isEmpty())

        // Blank codes are ignored.
        repository.setBoardVisible(" ", false)
        assertTrue(repository.settings.value.hiddenBoardCodes.isEmpty())
    }

    @Test
    fun pinnedBoardCodesPersistIncludingEmptySelectionAndSingleToggles() {
        val store = InMemorySettingsKeyValueStore()
        val repository = SharedPreferencesAppSettingsRepository(store)

        assertEquals(AppSettings.DEFAULT_PINNED_BOARD_CODES, repository.settings.value.pinnedBoardCodes)

        repository.setBoardPinned("/G/", false)
        assertEquals(setOf("vg", "a"), repository.settings.value.pinnedBoardCodes)
        assertEquals(setOf("vg", "a"), store.stringSets["pinned_board_codes"])

        repository.setBoardPinned("pol", true)
        assertEquals(setOf("vg", "a", "pol"), repository.settings.value.pinnedBoardCodes)

        // Persisting an empty set (all defaults unpinned) must not fall back to defaults.
        repository.setBoardPinned("vg", false)
        repository.setBoardPinned("a", false)
        repository.setBoardPinned("pol", false)
        assertTrue(repository.settings.value.pinnedBoardCodes.isEmpty())
        assertEquals(emptySet<String>(), store.stringSets["pinned_board_codes"])

        val restarted = SharedPreferencesAppSettingsRepository(store)
        assertTrue(restarted.settings.value.pinnedBoardCodes.isEmpty())
    }

    @Test
    fun downloadSubfolderAndTreeUriCanBeUpdatedAndCleared() {
        val store = InMemorySettingsKeyValueStore()
        val repository = SharedPreferencesAppSettingsRepository(store)

        repository.setDownloadSubfolder("Pics")
        assertEquals("Pics", repository.settings.value.effectiveDownloadSubfolder)

        repository.setDownloadTreeUri("content://tree/abc")
        assertNotNull(repository.settings.value.downloadTreeUri)

        repository.setDownloadTreeUri(null)
        assertNull(repository.settings.value.downloadTreeUri)
        assertFalse(repository.settings.value.hasCustomDownloadFolder)
        assertNull(store.getString("download_tree_uri"))
    }

    @Test
    fun legacyRememberLastScreenMigratesToStartupScreen() {
        val legacyTrue = InMemorySettingsKeyValueStore().apply {
            putBoolean("remember_last_screen", true)
        }
        assertEquals(
            StartupScreen.LAST_PAGE,
            SharedPreferencesAppSettingsRepository(legacyTrue).settings.value.startupScreen,
        )

        val legacyFalse = InMemorySettingsKeyValueStore().apply {
            putBoolean("remember_last_screen", false)
        }
        assertEquals(
            StartupScreen.PINNED,
            SharedPreferencesAppSettingsRepository(legacyFalse).settings.value.startupScreen,
        )

        val legacyNames = InMemorySettingsKeyValueStore().apply {
            putString("home_startup_screen", "FAVORITES")
        }
        assertEquals(
            StartupScreen.PINNED,
            SharedPreferencesAppSettingsRepository(legacyNames).settings.value.startupScreen,
        )
        val legacyBoards = InMemorySettingsKeyValueStore().apply {
            putString("home_startup_screen", "ALL_BOARDS")
        }
        assertEquals(
            StartupScreen.BOARDS,
            SharedPreferencesAppSettingsRepository(legacyBoards).settings.value.startupScreen,
        )

        val repository = SharedPreferencesAppSettingsRepository(InMemorySettingsKeyValueStore())
        repository.setStartupScreen(StartupScreen.BOARDS)
        assertEquals(StartupScreen.BOARDS, repository.settings.value.startupScreen)
    }

    @Test
    fun legacyLayoutTypeMigratesToCardLayout() {
        val legacyList = InMemorySettingsKeyValueStore().apply {
            putString("layout_type", "LIST")
        }
        assertEquals(
            CardLayout.LIST,
            SharedPreferencesAppSettingsRepository(legacyList).settings.value.cardLayout,
        )

        val legacyGrid = InMemorySettingsKeyValueStore().apply {
            putString("layout_type", "GRID")
        }
        assertEquals(
            CardLayout.CLASSIC,
            SharedPreferencesAppSettingsRepository(legacyGrid).settings.value.cardLayout,
        )

        val explicit = InMemorySettingsKeyValueStore().apply {
            putString("layout_type", "LIST")
            putString("card_layout", "GALLERY")
        }
        assertEquals(
            CardLayout.GALLERY,
            SharedPreferencesAppSettingsRepository(explicit).settings.value.cardLayout,
        )
    }

    @Test
    fun clearingBothBoardOverridesRemovesTheEntry() {
        val store = InMemorySettingsKeyValueStore()
        val repository = SharedPreferencesAppSettingsRepository(store)
        repository.setBoardCardLayout("g", CardLayout.GALLERY)
        repository.setBoardReplyLayout("g", ReplyLayout.FLAT)
        assertEquals(CardLayout.GALLERY, repository.settings.value.boardLayoutOverrides["g"]?.cardLayout)
        assertEquals(ReplyLayout.FLAT, repository.settings.value.boardLayoutOverrides["g"]?.replyLayout)

        repository.setBoardCardLayout("g", null)
        assertEquals(
            BoardLayoutOverride(replyLayout = ReplyLayout.FLAT),
            repository.settings.value.boardLayoutOverrides["g"],
        )

        repository.setBoardReplyLayout("g", null)
        assertFalse(repository.settings.value.hasBoardLayoutOverride("g"))
        assertFalse(repository.settings.value.boardLayoutOverrides.containsKey("g"))

        // Explicit reset clears both fields regardless of current values.
        repository.setBoardCardLayout("a", CardLayout.LIST)
        repository.setBoardReplyLayout("a", ReplyLayout.MINIMAL)
        repository.resetBoardLayoutOverride("a")
        assertTrue(repository.settings.value.boardLayoutOverrides.isEmpty())
        assertTrue(
            SharedPreferencesAppSettingsRepository(store)
                .settings.value.boardLayoutOverrides.isEmpty(),
        )
    }

    @Test
    fun resetAppearanceRestoresAppearanceDefaultsOnly() {
        val repository = SharedPreferencesAppSettingsRepository(InMemorySettingsKeyValueStore())
        repository.setThemeMode(ThemeMode.DARK)
        repository.setThemePalette(ThemePalette.DYNAMIC)
        repository.setUiScale(1.25f)
        repository.setCardLayout(CardLayout.LIST)
        repository.setReplyLayout(ReplyLayout.COMPACT)
        repository.setFontScale(1.4f)
        repository.setAnimationsEnabled(false)
        repository.setAnimationSpeed(0.5f)
        repository.setVideoMutedByDefault(false)
        repository.setSyncThreadWithMediaViewer(false)
        repository.setDownloadSubfolder("Pics")

        repository.resetAppearance()

        val settings = repository.settings.value
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals(ThemePalette.DYNAMIC, settings.themePalette)
        assertEquals(AppSettings.DEFAULT_UI_SCALE, settings.uiScale, 0.0001f)
        assertEquals(CardLayout.CLASSIC, settings.cardLayout)
        assertEquals(ReplyLayout.CARDS, settings.replyLayout)
        assertEquals(AppSettings.DEFAULT_FONT_SCALE, settings.fontSizeScale, 0.0001f)
        assertTrue(settings.animationsEnabled)
        assertEquals(AppSettings.DEFAULT_ANIMATION_SPEED, settings.animationSpeed, 0.0001f)
        // Non-appearance preferences stay untouched.
        assertFalse(settings.videoMutedByDefault)
        assertFalse(settings.syncThreadWithMediaViewer)
        assertEquals("Pics", settings.downloadSubfolder)
    }
}
