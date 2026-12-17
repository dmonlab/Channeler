package com.dmonlab.channeler.ui.thread

import com.dmonlab.channeler.data.archive.ArchivedThreadStatus
import com.dmonlab.channeler.data.filter.FilterRule
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.DataError
import com.dmonlab.channeler.data.model.DataErrorKind
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.data.settings.ThreadPostSort
import com.dmonlab.channeler.data.watch.WatchStatus
import com.dmonlab.channeler.domain.filter.FilteredPost
import com.dmonlab.channeler.domain.filter.ThreadFilterResolver
import com.dmonlab.channeler.ui.archives.ArchivesMessage
import com.dmonlab.channeler.ui.components.UiNotice

/** Immutable UI state for the thread detail screen. */
data class ThreadUiState(
    val boardCode: String,
    val threadId: Long,
    val isNsfwBoard: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val thread: ChanThread? = null,
    val error: DataError? = null,
    val servedFromCache: Boolean = false,
    val notice: UiNotice? = null,
    val loadCompletedVersion: Int = 0,
    val refreshSuccessVersion: Int = 0,
    val filterRules: List<FilterRule> = emptyList(),
    val postSort: ThreadPostSort = ThreadPostSort.POST_ID,
    val postSortDescending: Boolean = false,
    val revealedPostIds: Set<Long> = emptySet(),
    val filteredPosts: List<FilteredPost> = emptyList(),
    val isWatched: Boolean = false,
    val watchStatus: WatchStatus? = null,
    val isArchived: Boolean = false,
    val archiveStatus: ArchivedThreadStatus? = null,
    val isArchiveSyncing: Boolean = false,
    val archiveMessage: ArchivesMessage? = null,
    val initialReadIndex: Int? = null,
    val viewedPostIds: Set<Long> = emptySet(),
    val viewedMediaTims: Set<Long> = emptySet(),
) {
    val posts: List<Post> get() = thread?.posts.orEmpty()
    val isNotFound: Boolean get() = error?.kind == DataErrorKind.NOT_FOUND
    val hasContent: Boolean get() = thread != null
    val hiddenPostCount: Int get() = filteredPosts.count { it.isHidden }
    val collapsedPostCount: Int get() = filteredPosts.count { it.isCollapsed }
    val hasFilteredPosts: Boolean get() = hiddenPostCount + collapsedPostCount > 0

    /** Recomputes [filteredPosts] after thread, rules or revealed-post changes. */
    fun derive(): ThreadUiState {
        val currentThread = thread ?: return copy(filteredPosts = emptyList())
        val board = currentThread.boardCode.ifBlank { boardCode }
        val comparator = when (postSort) {
            ThreadPostSort.POST_ID -> compareBy<Post> { it.postId }
            ThreadPostSort.TIME -> compareBy<Post> { it.timestampSeconds }
                .thenBy { it.postId }
        }
        val orderedReplies = currentThread.posts
            .filterNot { it.isOp }
            .sortedWith(if (postSortDescending) comparator.reversed() else comparator)
        val orderedPosts = currentThread.posts.filter { it.isOp } + orderedReplies
        return copy(
            filteredPosts = ThreadFilterResolver.resolve(
                posts = orderedPosts,
                boardCode = board,
                rules = filterRules,
                revealedPostIds = revealedPostIds,
            ),
        )
    }
}
