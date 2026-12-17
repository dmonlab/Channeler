package com.dmonlab.channeler.ui.thread

import com.dmonlab.channeler.data.comment.ParsedComment
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.data.settings.CatalogSortMode
import com.dmonlab.channeler.data.settings.ThreadPostSort
import com.dmonlab.channeler.ui.catalog.CatalogSort
import com.dmonlab.channeler.ui.catalog.CatalogUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadSortingTest {
    private fun post(id: Long, time: Long, isOp: Boolean = false) = Post(
        boardCode = "g",
        postId = id,
        threadId = 1L,
        isOp = isOp,
        timestampSeconds = time,
        parsedComment = ParsedComment.Empty,
    )

    private fun state(sort: ThreadPostSort, descending: Boolean): ThreadUiState {
        val thread = ChanThread(
            boardCode = "g",
            threadId = 1L,
            op = post(1L, 10L, isOp = true),
            replies = listOf(post(20L, 30L), post(10L, 20L), post(30L, 40L)),
        )
        return ThreadUiState(
            boardCode = "g",
            threadId = 1L,
            thread = thread,
            postSort = sort,
            postSortDescending = descending,
        ).derive()
    }

    @Test
    fun postIdSortKeepsOpPinnedAndFlipsReplyOrder() {
        assertEquals(
            listOf(1L, 10L, 20L, 30L),
            state(ThreadPostSort.POST_ID, descending = false).filteredPosts.map { it.post.postId },
        )
        assertEquals(
            listOf(1L, 30L, 20L, 10L),
            state(ThreadPostSort.POST_ID, descending = true).filteredPosts.map { it.post.postId },
        )
    }

    @Test
    fun timeSortUsesTimestampRatherThanId() {
        val thread = ChanThread(
            boardCode = "g",
            threadId = 1L,
            op = post(1L, 100L, isOp = true),
            replies = listOf(post(9L, 50L), post(5L, 90L)),
        )
        val sorted = ThreadUiState(
            boardCode = "g",
            threadId = 1L,
            thread = thread,
            postSort = ThreadPostSort.TIME,
            postSortDescending = false,
        ).derive()
        assertEquals(listOf(1L, 9L, 5L), sorted.filteredPosts.map { it.post.postId })
    }

    @Test
    fun catalogSortDirectionAndReplyCountApply() {
        val threadA = com.dmonlab.channeler.data.model.CatalogThread(
            boardCode = "g",
            threadId = 1L,
            replies = 5,
            lastModifiedSeconds = 10L,
        )
        val threadB = com.dmonlab.channeler.data.model.CatalogThread(
            boardCode = "g",
            threadId = 2L,
            replies = 20,
            lastModifiedSeconds = 5L,
        )
        val base = CatalogUiState(
            boardCode = "g",
            threads = listOf(threadA, threadB),
            sort = CatalogSort.REPLY_COUNT,
            sortDescending = true,
        ).derive()
        assertEquals(listOf(2L, 1L), base.items.map { it.thread.threadId })

        val ascending = base.copy(sortDescending = false).derive()
        assertEquals(listOf(1L, 2L), ascending.items.map { it.thread.threadId })

        val bumpReverse = base.copy(sort = CatalogSort.BUMP, sortDescending = false).derive()
        assertEquals(listOf(2L, 1L), bumpReverse.items.map { it.thread.threadId })

        assertTrue(CatalogSort.REPLY_COUNT.toSetting() == CatalogSortMode.REPLIES)
    }
}
