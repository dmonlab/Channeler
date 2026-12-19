package com.dmonlab.channeler.ui.boards

import com.dmonlab.channeler.data.model.Board

/** Primary home-screen tab on the Boards page. */
enum class BoardHomeTab {
    BOARDS,
    PINNED,
}

/** Immutable UI state rendered by the board picker. */
data class BoardsUiState(
    val query: String = "",
    val homeTab: BoardHomeTab = BoardHomeTab.BOARDS,
    val selectedCategory: String? = null,
    val categories: List<String> = emptyList(),
    /** Stable category order across both tabs so tag colors never shift on tab switch. */
    val allCategories: List<String> = emptyList(),
    val boards: List<Board> = emptyList(),
    val isLoading: Boolean = false,
    val showNsfwBoards: Boolean = true,
    val showNsfwToggleOnHome: Boolean = true,
    val categoriesEnabled: Boolean = true,
    val pinnedAvailable: Boolean = false,
) {
    val pinnedBoards: List<Board> get() = boards.filter { it.isPinned }
    val unpinnedBoards: List<Board> get() = boards.filterNot { it.isPinned }
    val hasActiveFilters: Boolean get() = query.isNotBlank() || selectedCategory != null
    val isPinnedEmpty: Boolean
        get() = !isLoading && homeTab == BoardHomeTab.PINNED &&
            boards.isEmpty() && query.isBlank() && selectedCategory == null
}
