package com.dmonlab.channeler.data.archive

import androidx.room.Entity
import com.dmonlab.channeler.data.comment.CommentParser
import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.model.Post

/**
 * Room row for a saved thread post snapshot.
 *
 * Raw/unfiltered values are persisted (including the raw `com` payload) so filter rules
 * are always applied at presentation time and editing/deleting rules never mutates or
 * destroys archived thread data. Parsed comment spans are rebuilt via [CommentParser]
 * when mapping back to the domain [Post].
 */
@Entity(
    tableName = ArchivedPostEntity.TABLE_NAME,
    primaryKeys = ["boardCode", "threadId", "postId"],
)
data class ArchivedPostEntity(
    val boardCode: String,
    val threadId: Long,
    val postId: Long,
    val isOp: Boolean,
    val authorName: String? = null,
    val subject: String? = null,
    val rawComment: String = "",
    val attachmentTim: Long? = null,
    val attachmentExt: String? = null,
    val attachmentWidth: Int? = null,
    val attachmentHeight: Int? = null,
    val attachmentThumbnailWidth: Int? = null,
    val attachmentThumbnailHeight: Int? = null,
    val attachmentFileSizeBytes: Long? = null,
    val attachmentOriginalFilename: String? = null,
    val attachmentIsSpoiler: Boolean = false,
    val timestampSeconds: Long = 0L,
    val dateText: String? = null,
    val isSticky: Boolean = false,
    val isClosed: Boolean = false,
    val isArchived: Boolean = false,
    val isSpoiler: Boolean = false,
    val capcode: String? = null,
    val tripcode: String? = null,
    val countryCode: String? = null,
    val countryName: String? = null,
    val replies: Int? = null,
    val images: Int? = null,
    val sortIndex: Int = 0,
    val savedAtMillis: Long = 0L,
) {
    companion object {
        const val TABLE_NAME = "archived_posts"
    }
}

internal fun Post.toArchivedPostEntity(
    boardCode: String,
    threadId: Long,
    sortIndex: Int,
    savedAtMillis: Long,
): ArchivedPostEntity = ArchivedPostEntity(
    boardCode = boardCode,
    threadId = threadId,
    postId = postId,
    isOp = isOp,
    authorName = authorName,
    subject = subject,
    rawComment = rawComment,
    attachmentTim = attachment?.tim,
    attachmentExt = attachment?.ext,
    attachmentWidth = attachment?.width,
    attachmentHeight = attachment?.height,
    attachmentThumbnailWidth = attachment?.thumbnailWidth,
    attachmentThumbnailHeight = attachment?.thumbnailHeight,
    attachmentFileSizeBytes = attachment?.fileSizeBytes,
    attachmentOriginalFilename = attachment?.originalFilename,
    attachmentIsSpoiler = attachment?.isSpoiler ?: false,
    timestampSeconds = timestampSeconds,
    dateText = dateText,
    isSticky = isSticky,
    isClosed = isClosed,
    isArchived = isArchived,
    isSpoiler = isSpoiler,
    capcode = capcode,
    tripcode = tripcode,
    countryCode = countryCode,
    countryName = countryName,
    replies = replies,
    images = images,
    sortIndex = sortIndex,
    savedAtMillis = savedAtMillis,
)

internal fun ArchivedPostEntity.toPost(): Post = Post(
    boardCode = boardCode,
    postId = postId,
    threadId = threadId,
    isOp = isOp,
    authorName = authorName,
    subject = subject,
    rawComment = rawComment,
    parsedComment = CommentParser.parse(rawComment),
    attachment = toAttachment(),
    timestampSeconds = timestampSeconds,
    dateText = dateText,
    isSticky = isSticky,
    isClosed = isClosed,
    isArchived = isArchived,
    isSpoiler = isSpoiler,
    capcode = capcode,
    tripcode = tripcode,
    countryCode = countryCode,
    countryName = countryName,
    replies = replies,
    images = images,
)

private fun ArchivedPostEntity.toAttachment(): AttachmentMetadata? {
    val tim = attachmentTim ?: return null
    val extension = attachmentExt?.takeIf { it.isNotBlank() } ?: return null
    return AttachmentMetadata(
        tim = tim,
        ext = extension,
        width = attachmentWidth,
        height = attachmentHeight,
        thumbnailWidth = attachmentThumbnailWidth,
        thumbnailHeight = attachmentThumbnailHeight,
        fileSizeBytes = attachmentFileSizeBytes,
        originalFilename = attachmentOriginalFilename,
        isSpoiler = attachmentIsSpoiler,
    )
}
