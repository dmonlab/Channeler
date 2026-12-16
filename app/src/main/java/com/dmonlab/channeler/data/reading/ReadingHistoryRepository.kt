package com.dmonlab.channeler.data.reading

import kotlinx.coroutines.flow.StateFlow

/**
 * Persisted reading/view state: per-thread read position, viewed threads, and viewed
 * media/post identities.
 *
 * All identity keys are plain strings so they survive app restarts and can be unit-tested
 * without Android. The repository is intentionally independent of the Room archive
 * database so recording a view can never disturb `ArchiveDatabase` snapshots.
 */
interface ReadingHistoryRepository {

    /** Keys (`boardCode/threadId`) of threads the user has opened. */
    val viewedThreads: StateFlow<Set<String>>

    /** Keys (`boardCode/tim`) of media opened in the full-screen viewer. */
    val viewedMedia: StateFlow<Set<String>>

    /** Keys (`boardCode/threadId/postId`) of posts the user has scrolled into view. */
    val viewedPosts: StateFlow<Set<String>>

    fun markThreadViewed(boardCode: String, threadId: Long)

    fun markMediaViewed(boardCode: String, tim: Long)

    fun markPostsViewed(boardCode: String, threadId: Long, postIds: Collection<Long>)

    /** Saves the first-visible list index so a thread can be reopened where it left off. */
    fun saveReadPosition(boardCode: String, threadId: Long, index: Int)

    fun clearReadPosition(boardCode: String, threadId: Long)

    /** Returns the saved first-visible index, or null when none is recorded. */
    fun readPosition(boardCode: String, threadId: Long): Int?

    companion object {
        fun threadKey(boardCode: String, threadId: Long): String = "$boardCode/$threadId"

        fun mediaKey(boardCode: String, tim: Long): String = "$boardCode/$tim"

        fun postKey(boardCode: String, threadId: Long, postId: Long): String =
            "$boardCode/$threadId/$postId"

        /** Extracts the viewed post ids belonging to one thread from the stored key set. */
        fun postIdsForThread(
            boardCode: String,
            threadId: Long,
            viewedPosts: Set<String>,
        ): Set<Long> {
            val prefix = "$boardCode/$threadId/"
            return viewedPosts.mapNotNull { key ->
                key.takeIf { it.startsWith(prefix) }
                    ?.removePrefix(prefix)
                    ?.toLongOrNull()
            }.toSet()
        }

        /** Extracts the viewed media tim values belonging to one board from the key set. */
        fun mediaTimsForBoard(
            boardCode: String,
            viewedMedia: Set<String>,
        ): Set<Long> {
            val prefix = "$boardCode/"
            return viewedMedia.mapNotNull { key ->
                key.takeIf { it.startsWith(prefix) }
                    ?.removePrefix(prefix)
                    ?.toLongOrNull()
            }.toSet()
        }
    }
}
