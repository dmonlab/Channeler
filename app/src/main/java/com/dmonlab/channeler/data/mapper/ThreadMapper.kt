package com.dmonlab.channeler.data.mapper

import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.data.remote.dto.ThreadResponseDto

/** Maps `/{board}/thread/{id}.json` payloads to [ChanThread]. */
class ThreadMapper(
    private val postMapper: PostMapper = PostMapper(),
) {
    /**
     * Returns null for an empty payload, which the repository treats as a deleted or
     * archived thread (alongside an explicit HTTP 404).
     */
    fun toDomain(boardCode: String, threadId: Long, dto: ThreadResponseDto): ChanThread? {
        val posts = dto.posts
            .filter { it.no > 0L }
            .distinctBy { it.no }
        if (posts.isEmpty()) return null

        val opDto = posts.firstOrNull { it.resto == null || it.resto == 0L } ?: posts.first()
        val replyDtos = posts.filterNot { it.no == opDto.no }

        val op = postMapper.toDomain(boardCode, opDto, threadId, isOp = true)
        val replies = replyDtos
            .map { postMapper.toDomain(boardCode, it, threadId, isOp = false) }
            .sortedWith(compareBy<Post> { it.timestampSeconds }.thenBy { it.postId })

        return ChanThread(
            boardCode = boardCode,
            threadId = threadId,
            op = op,
            replies = replies,
            isSticky = opDto.sticky == 1,
            isClosed = opDto.closed == 1,
            isArchived = opDto.archived == 1,
            lastModifiedSeconds = opDto.lastModified,
        )
    }
}
