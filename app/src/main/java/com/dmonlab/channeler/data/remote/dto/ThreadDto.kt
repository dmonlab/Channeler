package com.dmonlab.channeler.data.remote.dto

/** Response wrapper for `/{board}/thread/{threadId}.json`. */
data class ThreadResponseDto(
    val posts: List<PostDto> = emptyList(),
)
