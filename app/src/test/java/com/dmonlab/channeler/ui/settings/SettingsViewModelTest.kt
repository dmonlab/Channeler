package com.dmonlab.channeler.ui.settings

import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.fake.FakeBoardRepository
import com.dmonlab.channeler.data.settings.AppSettings
import com.dmonlab.channeler.data.settings.InMemorySettingsKeyValueStore
import com.dmonlab.channeler.data.settings.LayoutType
import com.dmonlab.channeler.data.settings.SharedPreferencesAppSettingsRepository
import com.dmonlab.channeler.data.settings.ThemeMode
import com.dmonlab.channeler.data.settings.ThemePalette
import com.dmonlab.channeler.ui.archives.FakeArchiveRepository
import com.dmonlab.channeler.ui.archives.FakeArchiveSyncPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class Harness {
        val store = InMemorySettingsKeyValueStore()
        val settingsRepository = SharedPreferencesAppSettingsRepository(store)
        val archivePreferences = FakeArchiveSyncPreferences()
        val archiveRepository = FakeArchiveRepository()
        val boardRepository = FakeBoardRepository()
        var archivePreferenceChanges = 0
        val viewModel = SettingsViewModel(
            settingsRepository = settingsRepository,
            archiveSyncPreferences = archivePreferences,
            archiveRepository = archiveRepository,
            boardRepository = boardRepository,
            onArchivePreferencesChanged = { archivePreferenceChanges++ },
        )
    }

    @Test
    fun observesSettingsBoardsAndArchivePreferences() = runTest {
        val harness = Harness()

        val state = harness.viewModel.uiState.value
        assertEquals(AppSettings(), state.settings)
        assertTrue(state.boards.isNotEmpty())
        assertTrue(state.backgroundSyncEnabled)
        assertFalse(state.wifiOnly)
        assertEquals(30, state.syncIntervalMinutes)
        assertEquals(100, state.maxArchivedThreads)
        assertTrue(state.saveAttachmentMedia)
        assertTrue(state.visibleBoardCount > 0)
    }

    @Test
    fun forwardsAppearanceAndMediaSettings() = runTest {
        val harness = Harness()

        harness.viewModel.setThemeMode(ThemeMode.DARK)
        harness.viewModel.setThemePalette(ThemePalette.BLUE)
        harness.viewModel.setUiScale(1.1f)
        harness.viewModel.setLayoutType(LayoutType.LIST)
        harness.viewModel.setFontScale(1.2f)
        harness.viewModel.setAnimationsEnabled(false)
        harness.viewModel.setAnimationSpeed(1.5f)
        harness.viewModel.setWindowBlurEnabled(false)
        harness.viewModel.setVideoMutedByDefault(false)

        val settings = harness.viewModel.uiState.value.settings
        assertEquals(ThemeMode.DARK, settings.themeMode)
        assertEquals(ThemePalette.BLUE, settings.themePalette)
        assertEquals(1.1f, settings.uiScale, 0.0001f)
        assertEquals(LayoutType.LIST, settings.layoutType)
        assertEquals(1.2f, settings.fontSizeScale, 0.0001f)
        assertFalse(settings.animationsEnabled)
        assertEquals(1.5f, settings.animationSpeed, 0.0001f)
        assertFalse(settings.windowBlurEnabled)
        assertFalse(settings.videoMutedByDefault)
    }

    @Test
    fun boardVisibilityAndNsfwControlsUpdateSettings() = runTest {
        val harness = Harness()

        harness.viewModel.setShowNsfwToggleOnHome(false)
        harness.viewModel.setShowNsfwBoards(false)
        harness.viewModel.setBoardVisible("g", false)

        val settings = harness.viewModel.uiState.value.settings
        assertFalse(settings.showNsfwToggleOnHome)
        assertFalse(settings.showNsfwBoards)
        assertEquals(setOf("g"), settings.hiddenBoardCodes)

        harness.viewModel.showAllBoards()
        assertTrue(harness.viewModel.uiState.value.settings.hiddenBoardCodes.isEmpty())
    }

    @Test
    fun downloadFolderSettingsForwardAndPersist() = runTest {
        val harness = Harness()

        harness.viewModel.setDownloadSubfolder("Channeler")
        harness.viewModel.setDownloadTreeUri("content://tree/42")

        assertEquals("Channeler", harness.store.getString("download_subfolder"))
        assertEquals("content://tree/42", harness.store.getString("download_tree_uri"))
        assertTrue(harness.viewModel.uiState.value.settings.hasCustomDownloadFolder)

        harness.viewModel.setDownloadTreeUri(null)
        assertNull(harness.viewModel.uiState.value.settings.downloadTreeUri)
    }

    @Test
    fun archiveControlsForwardSchedulePruneAndMediaMode() = runTest {
        val harness = Harness()

        harness.viewModel.setBackgroundSyncEnabled(false)
        harness.viewModel.setWifiOnly(true)
        harness.viewModel.setSyncInterval(10)
        harness.viewModel.setSaveAttachmentMedia(false)

        assertEquals(3, harness.archivePreferenceChanges)
        assertFalse(harness.archivePreferences.backgroundSyncEnabled.value)
        assertTrue(harness.archivePreferences.wifiOnly.value)
        assertEquals(15, harness.archivePreferences.syncIntervalMinutes.value)
        assertFalse(harness.archivePreferences.saveAttachmentMedia.value)

        harness.archiveRepository.pruneRemoved = 2
        harness.viewModel.setMaxArchivedThreads(50)
        assertEquals(4, harness.archivePreferenceChanges)
        assertEquals(50, harness.archivePreferences.maxArchivedThreads.value)
        assertEquals(listOf(50), harness.archiveRepository.pruneLimitCalls)
        val message = harness.viewModel.uiState.value.message
        assertEquals(R.string.settings_archive_pruned, message?.messageRes)
        assertEquals(listOf(2), message?.formatArgs)

        harness.viewModel.onMessageShown()
        assertNull(harness.viewModel.uiState.value.message)
    }

    @Test
    fun pruneWithoutLimitShowsNothingToPrune() = runTest {
        val harness = Harness()
        harness.archivePreferences.setMaxArchivedThreads(0)

        harness.viewModel.pruneArchivedThreads()

        assertEquals(
            R.string.settings_archive_no_prune,
            harness.viewModel.uiState.value.message?.messageRes,
        )
        assertTrue(harness.archiveRepository.pruneLimitCalls.isEmpty())
    }
}
