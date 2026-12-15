package com.dmonlab.channeler.data.repository

/**
 * Placeholder interface reserved for future posting capability (Milestone 4).
 *
 * No posting UI or implementation is shipping in Milestone 1. Keeping the boundary
 * here makes it easy to add thread/reply submission later without reshaping the
 * board picker or navigation shell.
 */
interface PostRepository {

    // suspend fun submitThread(
    //     boardCode: String,
    //     subject: String?,
    //     comment: String,
    //     ...attachments
    // ): Result<Unit>

    // suspend fun submitReply(
    //     boardCode: String,
    //     threadId: Long,
    //     comment: String,
    //     ...attachments
    // ): Result<Unit>
}
