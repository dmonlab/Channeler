package com.dmonlab.channeler.ui.boards

import com.dmonlab.channeler.data.model.Board

/** Primary home-screen tab on the Boards page. */
enum class BoardHomeTab {
    ALL_BOARDS,
    FAVORITES,
}

/** Immutable UI state rendered by the board picker. */
data class BoardsUiState(
    val query: String = "",
    val homeTab: BoardHomeTab = BoardHomeTab.ALL_BOARDS,
    val selectedCategory: String? = null,
    val categories: List<String> = emptyList(),
    val boards: List<Board> = emptyList(),
    val isLoading: Boolean = false,
    val showNsfwBoards: Boolean = true,
    val showNsfwToggleOnHome: Boolean = true,
    val categoriesEnabled: Boolean = true,
    val hiddenBoardCount: Int = 0,
    val favoritesAvailable: Boolean = false,
) {
    val pinnedBoards: List<Board> get() = boards.filter { it.isPinned }
    val unpinnedBoards: List<Board> get() = boards.filterNot { it.isPinned }
    val hasActiveFilters: Boolean get() = query.isNotBlank() || selectedCategory != null
    val isFavoritesEmpty: Boolean
        get() = !isLoading && homeTab == BoardHomeTab.FAVORITES &&
            pinnedBoards.isEmpty() && query.isBlank() && selectedCategory == null
}
