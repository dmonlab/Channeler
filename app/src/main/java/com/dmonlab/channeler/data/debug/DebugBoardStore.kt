package com.dmonlab.channeler.data.debug

import com.dmonlab.channeler.data.comment.CommentParser
import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.model.CatalogThread
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.Post
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.concurrent.atomic.AtomicLong

object DebugBoard {
    const val CODE = "dbg"
    const val NAME = "Debug Board"
    const val CATEGORY = "Developer"
    const val DESCRIPTION = "Local playground for testing posting, sorting and watchers."
}

/**
 * In-memory 4chan-style board used by Developer settings. Nothing is sent to the network;
 * submissions appear immediately in its threads and catalog so posting flows can be
 * exercised without CAPTCHA, Pass, rate limits or downtime.
 */
class DebugBoardStore {
    private val nextPostId = AtomicLong(2_000_001L)
    private val _threads = MutableStateFlow(seedThreads())

    fun catalogThreads(): List<CatalogThread> = _threads.value.map { thread ->
        val op = thread.op
        val last = thread.replies.lastOrNull() ?: op
        CatalogThread(
            boardCode = DebugBoard.CODE,
            threadId = thread.threadId,
            authorName = op.authorName,
            subject = op.subject,
            rawComment = op.rawComment,
            parsedComment = op.parsedComment,
            attachment = op.attachment,
            replies = thread.replies.size,
            images = thread.posts.count { it.attachment != null },
            createdAtSeconds = op.timestampSeconds,
            lastModifiedSeconds = last.timestampSeconds,
            isClosed = false,
        )
    }

    fun getThread(threadId: Long): ChanThread? = _threads.value.firstOrNull { it.threadId == threadId }

    @Synchronized
    fun submitThread(subject: String?, name: String?, comment: String): PostResultIds {
        val threadId = nextPostId.getAndIncrement()
        val now = System.currentTimeMillis() / 1000L
        val op = createPost(
            postId = threadId,
            threadId = threadId,
            isOp = true,
            name = name,
            subject = subject,
            comment = comment,
            timestampSeconds = now,
        )
        val thread = ChanThread(
            boardCode = DebugBoard.CODE,
            threadId = threadId,
            op = op,
            replies = emptyList(),
            lastModifiedSeconds = now,
        )
        _threads.value = listOf(thread) + _threads.value
        return PostResultIds(threadId = threadId, postId = threadId)
    }

    @Synchronized
    fun submitReply(threadId: Long, name: String?, comment: String): PostResultIds? {
        val current = _threads.value.firstOrNull { it.threadId == threadId } ?: return null
        val postId = nextPostId.getAndIncrement()
        val now = System.currentTimeMillis() / 1000L
        val reply = createPost(
            postId = postId,
            threadId = threadId,
            isOp = false,
            name = name,
            subject = null,
            comment = comment,
            timestampSeconds = now,
        )
        val updated = current.copy(
            replies = current.replies + reply,
            lastModifiedSeconds = now,
        )
        _threads.value = _threads.value.map { if (it.threadId == threadId) updated else it }
        return PostResultIds(threadId = threadId, postId = postId)
    }

    private fun createPost(
        postId: Long,
        threadId: Long,
        isOp: Boolean,
        name: String?,
        subject: String?,
        comment: String,
        timestampSeconds: Long,
    ): Post {
        val html = comment.replace("\r\n", "\n").replace("\n", "<br>")
        return Post(
            boardCode = DebugBoard.CODE,
            postId = postId,
            threadId = threadId,
            isOp = isOp,
            authorName = name?.takeIf { it.isNotBlank() } ?: "Debug Poster",
            subject = subject?.takeIf { it.isNotBlank() },
            rawComment = html,
            parsedComment = CommentParser.parse(html),
            timestampSeconds = timestampSeconds,
        )
    }

    private fun seedThreads(): List<ChanThread> {
        val now = System.currentTimeMillis() / 1000L
        fun seed(
            threadId: Long,
            subject: String,
            opComment: String,
            replies: List<Pair<String, String>>,
        ): ChanThread {
            val op = createPost(
                postId = threadId,
                threadId = threadId,
                isOp = true,
                name = "Debug Poster",
                subject = subject,
                comment = opComment,
                timestampSeconds = now - 3_600L,
            )
            var replyId = threadId + 1
            val replyPosts = replies.mapIndexed { index, (name, comment) ->
                createPost(
                    postId = replyId++,
                    threadId = threadId,
                    isOp = false,
                    name = name,
                    subject = null,
                    comment = comment,
                    timestampSeconds = now - 1_800L + index * 120L,
                )
            }
            return ChanThread(
                boardCode = DebugBoard.CODE,
                threadId = threadId,
                op = op,
                replies = replyPosts,
                lastModifiedSeconds = replyPosts.lastOrNull()?.timestampSeconds ?: op.timestampSeconds,
            )
        }
        return listOf(
            seed(
                threadId = 900_001L,
                subject = "Debug thread — try replying here",
                opComment = "Reply to this thread to test the posting indicator and jump countdown.",
                replies = listOf(
                    "Anonymous" to "First placeholder reply.",
                    "Anonymous" to ">>900001<br>Quoting the OP for watcher tests.",
                ),
            ),
            seed(
                threadId = 900_010L,
                subject = "Second placeholder thread",
                opComment = "More local activity for sorting and thread watcher testing.",
                replies = listOf(
                    "Anonymous" to "A reply with **no** network requests involved.",
                ),
            ),
        )
    }
}

data class PostResultIds(val threadId: Long, val postId: Long)
