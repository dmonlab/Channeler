package com.dmonlab.channeler.data.model

import com.dmonlab.channeler.data.comment.ParsedComment

/**
 * A single post in a 4chan thread.
 *
 * `rawComment` is the exact `com` payload from the API and `parsedComment` is the
 * safely decoded, structured representation used by Compose text rendering.
 */
data class Post(
    val boardCode: String,
    val postId: Long,
    val threadId: Long,
    val isOp: Boolean,
    val authorName: String? = null,
    val subject: String? = null,
    val rawComment: String = "",
    val parsedComment: ParsedComment = ParsedComment.Empty,
    val attachment: AttachmentMetadata? = null,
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
)
