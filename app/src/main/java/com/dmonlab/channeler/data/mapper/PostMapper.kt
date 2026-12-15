package com.dmonlab.channeler.data.mapper

import com.dmonlab.channeler.data.comment.CommentParser
import com.dmonlab.channeler.data.comment.HtmlEntities
import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.data.remote.dto.PostDto

/** Maps post DTOs from thread JSON to [Post] domain models. */
class PostMapper {

    fun toDomain(
        boardCode: String,
        dto: PostDto,
        threadId: Long,
        isOp: Boolean,
    ): Post {
        val rawComment = dto.com.orEmpty()
        return Post(
            boardCode = boardCode,
            postId = dto.no,
            threadId = threadId,
            isOp = isOp,
            authorName = dto.name?.let { HtmlEntities.decode(it).trim() }?.takeIf { it.isNotEmpty() },
            subject = dto.sub?.let { HtmlEntities.decode(it).trim() }?.takeIf { it.isNotEmpty() },
            rawComment = rawComment,
            parsedComment = CommentParser.parse(rawComment),
            attachment = dto.toAttachment(),
            timestampSeconds = dto.time ?: 0L,
            dateText = dto.now,
            isSticky = dto.sticky == 1,
            isClosed = dto.closed == 1,
            isArchived = dto.archived == 1,
            isSpoiler = dto.spoiler == 1,
            capcode = dto.capcode,
            tripcode = dto.tripcode?.let { HtmlEntities.decode(it).trim() }?.takeIf { it.isNotEmpty() },
            countryCode = dto.country?.trim()?.takeIf { it.isNotEmpty() },
            countryName = dto.countryName?.trim()?.takeIf { it.isNotEmpty() },
            replies = dto.replies,
            images = dto.images,
        )
    }
}

/** Converts attachment fields shared by catalog entries and posts. */
internal fun PostDto.toAttachment(): AttachmentMetadata? {
    val tim = tim ?: return null
    val extension = ext?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return AttachmentMetadata(
        tim = tim,
        ext = extension,
        width = w,
        height = h,
        thumbnailWidth = tnW,
        thumbnailHeight = tnH,
        fileSizeBytes = fsize,
        originalFilename = filename?.let { HtmlEntities.decode(it).trim() }?.takeIf { it.isNotEmpty() },
        isSpoiler = spoiler == 1,
    )
}
