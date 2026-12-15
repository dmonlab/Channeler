package com.dmonlab.channeler.data.remote.dto

/** One page object inside `/{board}/catalog.json` (the response is an array of pages). */
data class CatalogPageDto(
    val page: Int = 1,
    val threads: List<PostDto> = emptyList(),
)
