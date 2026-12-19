package com.dmonlab.channeler.ui.boards

import com.dmonlab.channeler.data.fake.FakeBoardRepository
import com.dmonlab.channeler.data.settings.InMemorySettingsKeyValueStore
import com.dmonlab.channeler.data.settings.SharedPreferencesAppSettingsRepository
import com.dmonlab.channeler.data.settings.StartupScreen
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
import org.junit.Assert.assertNull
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
        harness.settingsRepository.setStartupScreen(StartupScreen.BOARDS)
        val collector = backgroundScope.launch {
            harness.viewModel.uiState.collect { }
        }

        val initial = harness.viewModel.uiState.value
        assertTrue(initial.showNsfwToggleOnHome)
        assertTrue(initial.showNsfwBoards)
        assertTrue(initial.boards.any { it.isNsfw })
        assertTrue(initial.pinnedBoards.isEmpty())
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
        harness.settingsRepository.setStartupScreen(StartupScreen.BOARDS)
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
        viewModel.onHomeTabSelected(BoardHomeTab.BOARDS)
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
        harness.viewModel.onHomeTabSelected(BoardHomeTab.BOARDS)
        val collector = backgroundScope.launch {
            harness.viewModel.uiState.collect { }
        }

        harness.viewModel.onQueryChange("rand")
        assertTrue(harness.viewModel.uiState.value.boards.any { it.code == "b" })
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

    @Test
    fun categoryVisibilityAndCustomAssignmentsDriveBoardScreen() = runTest(UnconfinedTestDispatcher()) {
        val harness = Harness()
        harness.viewModel.onHomeTabSelected(BoardHomeTab.BOARDS)
        val collector = backgroundScope.launch {
            harness.viewModel.uiState.collect { }
        }

        harness.settingsRepository.setBoardCategoriesEnabled(false)
        val hiddenCategories = harness.viewModel.uiState.value
        assertFalse(hiddenCategories.categoriesEnabled)
        assertTrue(hiddenCategories.categories.isEmpty())
        assertTrue(hiddenCategories.allCategories.isNotEmpty())
        assertTrue(hiddenCategories.boards.any { it.category == "Creative" })

        harness.settingsRepository.setBoardCategoriesEnabled(true)
        harness.settingsRepository.setCustomBoardCategories(
            listOf(
                com.dmonlab.channeler.data.settings.BoardCategory("Favorites", setOf("g", "lit")),
            ),
        )
        val customized = harness.viewModel.uiState.value
        assertEquals(listOf("Favorites"), customized.categories)
        harness.viewModel.onCategorySelected("Favorites")
        assertEquals(setOf("lit"), harness.viewModel.uiState.value.boards.map { it.code }.toSet())
        harness.viewModel.onHomeTabSelected(BoardHomeTab.PINNED)
        val pinned = harness.viewModel.uiState.value
        assertNull(pinned.selectedCategory)
        assertTrue(pinned.boards.isNotEmpty())
        assertTrue(pinned.boards.all { it.isPinned })
        assertTrue(pinned.boards.any { it.code == "g" })
        assertEquals("Favorites", pinned.categories.single())

        harness.settingsRepository.resetBoardCategories()
        harness.viewModel.onHomeTabSelected(BoardHomeTab.BOARDS)
        assertTrue(harness.viewModel.uiState.value.categories.contains("Creative"))
        collector.cancel()
    }

    @Test
    fun defaultsToPinnedWhenPinnedBoardsExistAndFallsBackWhenEmpty() = runTest(UnconfinedTestDispatcher()) {
        val store = InMemorySettingsKeyValueStore()
        val settingsRepository = SharedPreferencesAppSettingsRepository(store)
        val repository = FakeBoardRepository(settingsRepository)
        val viewModel = BoardsViewModel(repository, settingsRepository)
        val collector = backgroundScope.launch {
            viewModel.uiState.collect { }
        }

        val initial = viewModel.uiState.value
        assertEquals(BoardHomeTab.PINNED, initial.homeTab)
        assertTrue(initial.boards.isNotEmpty())
        assertTrue(initial.boards.all { it.isPinned })

        viewModel.onHomeTabSelected(BoardHomeTab.BOARDS)
        val boards = viewModel.uiState.value
        assertEquals(BoardHomeTab.BOARDS, boards.homeTab)
        assertTrue(boards.boards.isNotEmpty())
        assertTrue(boards.boards.none { it.isPinned })

        settingsRepository.setStartupScreen(StartupScreen.BOARDS)
        val alwaysBoards = viewModel.uiState.value
        assertEquals(BoardHomeTab.BOARDS, alwaysBoards.homeTab)
        collector.cancel()

        val emptyStore = InMemorySettingsKeyValueStore()
        val emptySettings = SharedPreferencesAppSettingsRepository(emptyStore)
        emptySettings.setPinnedBoardCodes(emptySet())
        val emptyRepository = FakeBoardRepository(emptySettings)
        val emptyViewModel = BoardsViewModel(emptyRepository, emptySettings)
        val emptyCollector = backgroundScope.launch {
            emptyViewModel.uiState.collect { }
        }
        val fallback = emptyViewModel.uiState.value
        assertEquals(BoardHomeTab.BOARDS, fallback.homeTab)
        assertTrue(fallback.boards.isNotEmpty())
        emptyCollector.cancel()
    }
}
