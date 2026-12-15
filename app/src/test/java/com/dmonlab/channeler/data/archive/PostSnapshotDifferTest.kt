package com.dmonlab.channeler.data.archive

import com.dmonlab.channeler.data.comment.CommentParser
import com.dmonlab.channeler.data.model.Post
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PostSnapshotDifferTest {

    private fun post(id: Long, isOp: Boolean = false) = Post(
        boardCode = "g",
        postId = id,
        threadId = 100L,
        isOp = isOp,
        rawComment = "comment $id",
        parsedComment = CommentParser.parse("comment $id"),
    )

    @Test
    fun initialDiffAddsEveryIncomingPostInOrder() {
        val posts = listOf(post(1L, isOp = true), post(2L), post(3L))

        val diff = PostSnapshotDiffer.diff(existingPostIds = emptyList(), incomingPosts = posts)

        assertEquals(listOf(1L, 2L, 3L), diff.newPosts.map { it.postId })
        assertEquals(3, diff.addedCount)
        assertEquals(3, diff.totalPostCount)
        assertEquals(0, diff.existingPostCount)
    }

    @Test
    fun incrementalDiffAppendsOnlyNewPostsAndIgnoresDuplicates() {
        val existing = listOf(1L, 2L)
        val incoming = listOf(
            post(1L, isOp = true),
            post(2L),
            post(3L),
            post(3L),
            post(4L),
        )

        val diff = PostSnapshotDiffer.diff(existingPostIds = existing, incomingPosts = incoming)

        assertEquals(listOf(3L, 4L), diff.newPosts.map { it.postId })
        assertEquals(2, diff.addedCount)
        assertEquals(4, diff.totalPostCount)
        assertEquals(2, diff.existingPostCount)
    }

    @Test
    fun diffWithNoNewPostsReturnsEmptyAppendList() {
        val diff = PostSnapshotDiffer.diff(
            existingPostIds = listOf(1L, 2L),
            incomingPosts = listOf(post(1L, isOp = true), post(2L)),
        )

        assertTrue(diff.newPosts.isEmpty())
        assertEquals(0, diff.addedCount)
        assertEquals(2, diff.totalPostCount)
    }
}
