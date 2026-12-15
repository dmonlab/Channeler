package com.dmonlab.channeler.ui.boards

import com.dmonlab.channeler.data.model.Board

/** Immutable UI state rendered by the board picker. */
data class BoardsUiState(
    val query: String = "",
    val selectedCategory: String? = null,
    val categories: List<String> = emptyList(),
    val boards: List<Board> = emptyList(),
    val isLoading: Boolean = false,
    val showNsfwBoards: Boolean = true,
    val showNsfwToggleOnHome: Boolean = true,
    val hiddenBoardCount: Int = 0,
) {
    val pinnedBoards: List<Board> get() = boards.filter { it.isPinned }
    val unpinnedBoards: List<Board> get() = boards.filterNot { it.isPinned }
    val hasActiveFilters: Boolean get() = query.isNotBlank() || selectedCategory != null
}
