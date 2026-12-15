package com.dmonlab.channeler.data.model

import com.dmonlab.channeler.data.comment.ParsedComment

/** A thread summary returned by `/{board}/catalog.json`. */
data class CatalogThread(
    val boardCode: String,
    val threadId: Long,
    val authorName: String? = null,
    val subject: String? = null,
    val rawComment: String = "",
    val parsedComment: ParsedComment = ParsedComment.Empty,
    val attachment: AttachmentMetadata? = null,
    val replies: Int = 0,
    val images: Int = 0,
    val createdAtSeconds: Long = 0L,
    val lastModifiedSeconds: Long = 0L,
    val dateText: String? = null,
    val isSticky: Boolean = false,
    val isClosed: Boolean = false,
    val isArchived: Boolean = false,
    val isSpoiler: Boolean = false,
    val capcode: String? = null,
    val countryCode: String? = null,
) {
    /** Single-line excerpt of the OP comment for catalog cards and quick search. */
    val commentExcerpt: String get() = parsedComment.plainText
}
