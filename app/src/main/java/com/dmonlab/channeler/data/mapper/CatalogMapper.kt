package com.dmonlab.channeler.data.mapper

import com.dmonlab.channeler.data.comment.CommentParser
import com.dmonlab.channeler.data.comment.HtmlEntities
import com.dmonlab.channeler.data.model.CatalogThread
import com.dmonlab.channeler.data.remote.dto.PostDto

/** Maps catalog page thread entries to [CatalogThread] domain models. */
class CatalogMapper {

    fun toDomain(boardCode: String, dto: PostDto): CatalogThread {
        val rawComment = dto.com.orEmpty()
        return CatalogThread(
            boardCode = boardCode,
            threadId = dto.no,
            authorName = dto.name?.let { HtmlEntities.decode(it).trim() }?.takeIf { it.isNotEmpty() },
            subject = dto.sub?.let { HtmlEntities.decode(it).trim() }?.takeIf { it.isNotEmpty() },
            rawComment = rawComment,
            parsedComment = CommentParser.parse(rawComment),
            attachment = dto.toAttachment(),
            replies = dto.replies ?: 0,
            images = dto.images ?: 0,
            createdAtSeconds = dto.time ?: 0L,
            lastModifiedSeconds = dto.lastModified ?: dto.time ?: 0L,
            dateText = dto.now,
            isSticky = dto.sticky == 1,
            isClosed = dto.closed == 1,
            isArchived = dto.archived == 1,
            isSpoiler = dto.spoiler == 1,
            capcode = dto.capcode,
            countryCode = dto.country?.trim()?.takeIf { it.isNotEmpty() },
        )
    }
}
