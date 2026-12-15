package com.dmonlab.channeler.ui.boards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.data.model.Board
import com.dmonlab.channeler.data.repository.BoardRepository
import com.dmonlab.channeler.data.settings.AppSettingsRepository
import com.dmonlab.channeler.data.settings.BoardVisibility
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BoardsViewModel(
    private val boardRepository: BoardRepository,
    private val settingsRepository: AppSettingsRepository,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow<String?>(null)

    val uiState: StateFlow<BoardsUiState> = combine(
        boardRepository.boards,
        searchQuery,
        selectedCategory,
        settingsRepository.settings,
    ) { boards, query, category, settings ->
        val visibleBoards = BoardVisibility.apply(
            boards = boards,
            hiddenBoardCodes = settings.hiddenBoardCodes,
            showNsfwBoards = settings.showNsfwBoards,
        )
        val categories = visibleBoards.map { it.category }.distinct()
        val activeCategory = category?.takeIf { it in categories }
        val normalizedQuery = query.trim()

        val filteredBoards = visibleBoards
            .filter { board ->
                val matchesCategory = activeCategory == null || board.category == activeCategory
                val matchesQuery = normalizedQuery.isEmpty() ||
                    board.code.contains(normalizedQuery, ignoreCase = true) ||
                    board.name.contains(normalizedQuery, ignoreCase = true)
                matchesCategory && matchesQuery
            }
            .sortedWith(
                compareByDescending<Board> { it.isPinned }
                    .thenBy { it.name.lowercase() }
                    .thenBy { it.code },
            )

        BoardsUiState(
            query = query,
            selectedCategory = activeCategory,
            categories = categories,
            boards = filteredBoards,
            isLoading = false,
            showNsfwBoards = settings.showNsfwBoards,
            showNsfwToggleOnHome = settings.showNsfwToggleOnHome,
            hiddenBoardCount = boards.size - visibleBoards.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BoardsUiState(isLoading = true),
    )

    fun onQueryChange(newQuery: String) {
        searchQuery.value = newQuery
    }

    fun onCategorySelected(category: String?) {
        selectedCategory.value = category
    }

    fun onTogglePin(boardCode: String) {
        viewModelScope.launch {
            boardRepository.togglePinned(boardCode)
        }
    }

    fun setShowNsfwBoards(show: Boolean) {
        settingsRepository.setShowNsfwBoards(show)
    }

    fun clearFilters() {
        searchQuery.value = ""
        selectedCategory.value = null
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ChannelerApplication
                BoardsViewModel(
                    boardRepository = application.container.boardRepository,
                    settingsRepository = application.container.settingsRepository,
                )
            }
        }
    }
}
