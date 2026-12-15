package com.dmonlab.channeler.data.model

/** A thread with its opening post and chronological replies. */
data class ChanThread(
    val boardCode: String,
    val threadId: Long,
    val op: Post,
    val replies: List<Post> = emptyList(),
    val isSticky: Boolean = false,
    val isClosed: Boolean = false,
    val isArchived: Boolean = false,
    val lastModifiedSeconds: Long? = null,
) {
    /** OP followed by replies in chronological order. */
    val posts: List<Post> get() = listOf(op) + replies
}
