package com.dmonlab.channeler.ui.archives

import com.dmonlab.channeler.data.archive.ArchivedMedia
import com.dmonlab.channeler.data.archive.ArchivedThread
import com.dmonlab.channeler.data.filter.FilterRule
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.domain.filter.FilteredPost
import com.dmonlab.channeler.domain.filter.ThreadFilterResolver

/** Immutable UI state for the offline archived thread viewer. */
data class ArchivedThreadUiState(
    val boardCode: String,
    val threadId: Long,
    val isNsfwBoard: Boolean = false,
    val isLoading: Boolean = true,
    val thread: ArchivedThread? = null,
    val posts: List<Post> = emptyList(),
    val media: List<ArchivedMedia> = emptyList(),
    val filterRules: List<FilterRule> = emptyList(),
    val revealedPostIds: Set<Long> = emptySet(),
    val filteredPosts: List<FilteredPost> = emptyList(),
    val initialReadIndex: Int? = null,
) {
    val isMissing: Boolean get() = !isLoading && thread == null
    val hasPosts: Boolean get() = posts.isNotEmpty()
    val savedMediaCount: Int get() = media.size

    /**
     * Rebuilds a [ChanThread] display model from the saved snapshot. Filters are applied
     * afterwards at presentation time so raw stored posts never change.
     */
    val chanThread: ChanThread?
        get() {
            val archived = thread ?: return null
            if (posts.isEmpty()) return null
            val op = posts.firstOrNull { it.isOp } ?: posts.first()
            return ChanThread(
                boardCode = archived.boardCode,
                threadId = archived.threadId,
                op = op,
                replies = posts.filterNot { it.postId == op.postId },
                isSticky = archived.isSticky,
                isClosed = archived.isClosed,
                isArchived = archived.isThreadArchived,
                lastModifiedSeconds = archived.lastModifiedSeconds,
            )
        }

    /** Recomputes filtered posts after snapshot, filter rules or reveal changes. */
    fun derive(): ArchivedThreadUiState {
        val board = thread?.boardCode ?: boardCode
        return copy(
            filteredPosts = ThreadFilterResolver.resolve(
                posts = posts,
                boardCode = board,
                rules = filterRules,
                revealedPostIds = revealedPostIds,
            ),
        )
    }
}
