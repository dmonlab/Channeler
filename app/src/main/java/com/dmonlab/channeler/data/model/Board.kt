package com.dmonlab.channeler.data.model

/**
 * A single 4chan board.
 *
 * [description] comes from `/boards.json` `meta_description` when live data is
 * available and falls back to the curated sample copy otherwise. [isPinned] is local
 * UI state owned by the repository.
 */
data class Board(
    val code: String,
    val name: String,
    val category: String,
    val isNsfw: Boolean,
    val description: String,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
)
