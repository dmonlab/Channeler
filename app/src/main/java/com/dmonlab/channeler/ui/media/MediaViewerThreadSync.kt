package com.dmonlab.channeler.ui.media

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import com.dmonlab.channeler.domain.filter.FilteredPost
import com.dmonlab.channeler.domain.filter.PostFilterState
import com.dmonlab.channeler.domain.filter.ThreadFilterResolver
import com.dmonlab.channeler.ui.theme.LocalAppSettings
import kotlinx.coroutines.flow.first
import java.util.Locale

/** Which reply the open media viewer is currently showing. */
@Immutable
data class MediaViewerThreadFocus(
    val boardCode: String,
    val threadId: Long,
    val postId: Long,
) {
    fun matches(boardCode: String, threadId: Long): Boolean =
        this.threadId == threadId && this.boardCode == normalizeBoardCode(boardCode)

    companion object {
        fun normalizeBoardCode(raw: String): String =
            raw.trim().trim('/').lowercase(Locale.US)
    }
}

/**
 * App-shell-owned bridge between the full-screen viewer and the thread screen behind it.
 * The viewer publishes the settled page's post; the matching thread screen observes it.
 */
@Stable
class MediaViewerThreadSyncState {
    var focus: MediaViewerThreadFocus? by mutableStateOf(null)
        private set

    /** Increments whenever the viewer moves to a different post; reset per session. */
    var revision by mutableIntStateOf(0)
        private set

    fun update(boardCode: String, threadId: Long, postId: Long) {
        val next = MediaViewerThreadFocus(
            boardCode = MediaViewerThreadFocus.normalizeBoardCode(boardCode),
            threadId = threadId,
            postId = postId,
        )
        if (focus == next) return
        focus = next
        revision++
    }

    fun clear() {
        focus = null
        revision = 0
    }
}

val LocalMediaViewerThreadSync = staticCompositionLocalOf<MediaViewerThreadSyncState?> { null }

/**
 * Keeps the thread list on the viewer's current reply when the user has enabled the
 * setting. The initial tapped post stays put (its thumbnail is already visible); after
 * each swipe the new reply is positioned instantly at the top behind the overlay so its
 * thumbnail is composed and ready for the reverse shared-element transition.
 */
@Composable
fun MediaViewerThreadSyncEffect(
    listState: LazyListState,
    boardCode: String,
    threadId: Long,
    filteredPosts: List<FilteredPost>,
    headerItemCount: Int,
) {
    val settings = LocalAppSettings.current
    val syncState = LocalMediaViewerThreadSync.current ?: return
    val focus = syncState.focus
        ?.takeIf { settings.syncThreadWithMediaViewer && it.matches(boardCode, threadId) }
    val targetPostId = focus?.postId
    val revision = syncState.revision

    LaunchedEffect(targetPostId, revision, filteredPosts, headerItemCount) {
        val postId = targetPostId ?: return@LaunchedEffect
        // Revision 1 is the thumbnail the user tapped; it is already on screen.
        if (revision <= 1) return@LaunchedEffect
        val target = filteredPosts.firstOrNull { it.post.postId == postId }
            ?: return@LaunchedEffect
        if (target.state == PostFilterState.HIDDEN ||
            target.state == PostFilterState.COLLAPSED
        ) {
            return@LaunchedEffect
        }
        if (listState.layoutInfo.totalItemsCount == 0) {
            snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > 0 }
        }
        val index = ThreadFilterResolver.listIndexForPost(
            filteredPosts = filteredPosts,
            postId = postId,
            headerItemCount = headerItemCount,
        )
        if (index >= 0) listState.scrollToItem(index)
    }
}
