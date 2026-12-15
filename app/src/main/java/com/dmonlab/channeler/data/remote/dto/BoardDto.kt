package com.dmonlab.channeler.data.remote.dto

import com.squareup.moshi.Json

/** Response wrapper for `https://a.4cdn.org/boards.json`. */
data class BoardsResponseDto(
    val boards: List<BoardDto> = emptyList(),
)

data class BoardDto(
    val board: String = "",
    val title: String = "",
    @Json(name = "ws_board") val wsBoard: Int = 1,
    val pages: Int = 10,
    @Json(name = "meta_description") val metaDescription: String? = null,
    @Json(name = "is_archived") val isArchived: Int? = null,
)
