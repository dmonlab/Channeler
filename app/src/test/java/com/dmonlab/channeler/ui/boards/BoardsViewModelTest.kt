package com.dmonlab.channeler.ui.boards

import com.dmonlab.channeler.data.fake.FakeBoardRepository
import com.dmonlab.channeler.data.settings.InMemorySettingsKeyValueStore
import com.dmonlab.channeler.data.settings.SharedPreferencesAppSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BoardsViewModelTest {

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
        val boardRepository = FakeBoardRepository()
        val viewModel = BoardsViewModel(
            boardRepository = boardRepository,
            settingsRepository = settingsRepository,
        )
    }

    @Test
    fun homeNsfwToggleIsShownByDefaultAndTogglingNsfwUpdatesState() = runTest(UnconfinedTestDispatcher()) {
        val harness = Harness()
        val collector = backgroundScope.launch {
            harness.viewModel.uiState.collect { }
        }

        val initial = harness.viewModel.uiState.value
        assertTrue(initial.showNsfwToggleOnHome)
        assertTrue(initial.showNsfwBoards)
        assertTrue(initial.boards.any { it.isNsfw })
        assertTrue(initial.pinnedBoards.isNotEmpty())
        assertTrue(initial.unpinnedBoards.isNotEmpty())

        harness.viewModel.setShowNsfwBoards(false)
        val hidden = harness.viewModel.uiState.value
        assertFalse(hidden.showNsfwBoards)
        assertFalse(hidden.boards.any { it.isNsfw })
        assertFalse(harness.settingsRepository.settings.value.showNsfwBoards)

        harness.viewModel.setShowNsfwBoards(true)
        assertTrue(harness.viewModel.uiState.value.boards.any { it.isNsfw })
        collector.cancel()
    }

    @Test
    fun settingsCanHideHomeNsfwToggleWithoutChangingNsfwVisibility() = runTest(UnconfinedTestDispatcher()) {
        val harness = Harness()
        val collector = backgroundScope.launch {
            harness.viewModel.uiState.collect { }
        }

        harness.settingsRepository.setShowNsfwToggleOnHome(false)

        val state = harness.viewModel.uiState.value
        assertFalse(state.showNsfwToggleOnHome)
        assertTrue(state.showNsfwBoards)
        assertTrue(state.boards.any { it.isNsfw })
        collector.cancel()
    }

    @Test
    fun pinTogglePersistsToSettingsAndSurvivesReload() = runTest(UnconfinedTestDispatcher()) {
        val store = InMemorySettingsKeyValueStore()
        val settingsRepository = SharedPreferencesAppSettingsRepository(store)
        val boardRepository = FakeBoardRepository(settingsRepository)
        val viewModel = BoardsViewModel(boardRepository, settingsRepository)
        val collector = backgroundScope.launch {
            viewModel.uiState.collect { }
        }

        viewModel.onTogglePin("g")
        assertFalse("g" in settingsRepository.settings.value.pinnedBoardCodes)
        val unpinnedState = viewModel.uiState.value
        assertFalse(unpinnedState.pinnedBoards.any { it.code == "g" })
        assertTrue(unpinnedState.unpinnedBoards.any { it.code == "g" })

        viewModel.onTogglePin("pol")
        assertTrue("pol" in settingsRepository.settings.value.pinnedBoardCodes)

        val restartedSettings = SharedPreferencesAppSettingsRepository(store)
        val restartedRepository = FakeBoardRepository(restartedSettings)
        val restartedViewModel = BoardsViewModel(restartedRepository, restartedSettings)
        val restartedCollector = backgroundScope.launch {
            restartedViewModel.uiState.collect { }
        }
        val restartedState = restartedViewModel.uiState.value
        assertFalse(restartedState.pinnedBoards.any { it.code == "g" })
        assertTrue(restartedState.pinnedBoards.any { it.code == "pol" })
        assertTrue(restartedState.pinnedBoards.any { it.code == "a" })
        collector.cancel()
        restartedCollector.cancel()
    }

    @Test
    fun searchCategoryAndClearFiltersDriveBoardList() = runTest(UnconfinedTestDispatcher()) {
        val harness = Harness()
        val collector = backgroundScope.launch {
            harness.viewModel.uiState.collect { }
        }

        harness.viewModel.onQueryChange("tech")
        assertTrue(harness.viewModel.uiState.value.boards.any { it.code == "g" })
        assertTrue(harness.viewModel.uiState.value.hasActiveFilters)

        harness.viewModel.onQueryChange("")
        harness.viewModel.onCategorySelected("Creative")
        val creative = harness.viewModel.uiState.value
        assertEquals("Creative", creative.selectedCategory)
        assertTrue(creative.boards.isNotEmpty())
        assertTrue(creative.boards.all { it.category == "Creative" })

        harness.viewModel.clearFilters()
        val cleared = harness.viewModel.uiState.value
        assertFalse(cleared.hasActiveFilters)
        assertEquals("", cleared.query)
        collector.cancel()
    }
}
