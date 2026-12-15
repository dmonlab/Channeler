package com.dmonlab.channeler.domain.filter

import com.dmonlab.channeler.data.filter.FilterRule
import com.dmonlab.channeler.data.filter.FilterVerdict
import com.dmonlab.channeler.data.model.CatalogThread
import com.dmonlab.channeler.data.model.Post

/** Catalog thread paired with its filter verdict and reveal state. */
data class FilteredCatalogThread(
    val thread: CatalogThread,
    val verdict: FilterVerdict = FilterVerdict.Empty,
    val isRevealed: Boolean = false,
) {
    val isHidden: Boolean get() = verdict.isHidden && !isRevealed
    val isCollapsed: Boolean get() = verdict.isCollapsed && !isRevealed
    val isHighlighted: Boolean get() = verdict.isHighlighted
    val matchedRuleNames: List<String> get() = verdict.matchedRuleNames
}

data class CatalogFilterResult(
    val items: List<FilteredCatalogThread>,
    val hiddenCount: Int,
)

/** Applies filter rules to catalog threads while preserving input order. */
object CatalogFilterResolver {

    fun apply(
        threads: List<CatalogThread>,
        rules: List<FilterRule>,
        revealedThreadIds: Set<Long> = emptySet(),
    ): CatalogFilterResult {
        val engine = FilterEngine(rules)
        val items = ArrayList<FilteredCatalogThread>(threads.size)
        var hiddenCount = 0
        for (thread in threads) {
            val verdict = engine.evaluateThread(thread)
            val revealed = thread.threadId in revealedThreadIds
            if (verdict.isHidden && !revealed) {
                hiddenCount++
                continue
            }
            items += FilteredCatalogThread(
                thread = thread,
                verdict = verdict,
                isRevealed = revealed,
            )
        }
        return CatalogFilterResult(items = items, hiddenCount = hiddenCount)
    }
}

/** Presentation state for a post after applying filter rules and reveal overrides. */
enum class PostFilterState {
    NORMAL,
    HIDDEN,
    COLLAPSED,
    HIGHLIGHTED,
}

/**
 * A post paired with its filter verdict.
 *
 * OP posts are never fully removed: a Hide match collapses the OP into a clearly marked
 * placeholder that can be revealed. Replies matched by Hide render as compact hidden
 * placeholder rows so LazyColumn indices stay 1:1 with thread posts.
 */
data class FilteredPost(
    val post: Post,
    val verdict: FilterVerdict = FilterVerdict.Empty,
    val isRevealed: Boolean = false,
) {
    val state: PostFilterState
        get() = when {
            post.isOp && verdict.isHidden -> PostFilterState.COLLAPSED
            verdict.isHidden -> if (isRevealed) PostFilterState.NORMAL else PostFilterState.HIDDEN
            verdict.isCollapsed -> if (isRevealed) PostFilterState.NORMAL else PostFilterState.COLLAPSED
            verdict.isHighlighted -> PostFilterState.HIGHLIGHTED
            else -> PostFilterState.NORMAL
        }

    val isHidden: Boolean get() = state == PostFilterState.HIDDEN
    val isCollapsed: Boolean get() = state == PostFilterState.COLLAPSED
    val isHighlighted: Boolean get() = state == PostFilterState.HIGHLIGHTED
    val isContentVisible: Boolean
        get() = state == PostFilterState.NORMAL || state == PostFilterState.HIGHLIGHTED
    val matchedRuleNames: List<String> get() = verdict.matchedRuleNames
}

object ThreadFilterResolver {

    fun resolve(
        posts: List<Post>,
        boardCode: String,
        rules: List<FilterRule>,
        revealedPostIds: Set<Long> = emptySet(),
    ): List<FilteredPost> {
        val engine = FilterEngine(rules)
        return posts.map { post ->
            FilteredPost(
                post = post,
                verdict = engine.evaluatePost(post, fallbackBoardCode = boardCode),
                isRevealed = post.postId in revealedPostIds,
            )
        }
    }

    /** Posts whose content is visible (used to build the thread media list). */
    fun visiblePosts(filteredPosts: List<FilteredPost>): List<Post> =
        filteredPosts.filter { it.isContentVisible }.map { it.post }

    /**
     * LazyColumn index of a post, accounting for header items above the post list.
     * Hidden posts keep their placeholder item, so this index stays aligned with quotes.
     */
    fun listIndexForPost(
        filteredPosts: List<FilteredPost>,
        postId: Long,
        headerItemCount: Int,
    ): Int {
        val index = filteredPosts.indexOfFirst { it.post.postId == postId }
        return if (index >= 0) index + headerItemCount else -1
    }
}
