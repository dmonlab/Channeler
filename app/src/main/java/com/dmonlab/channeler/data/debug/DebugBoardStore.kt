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
        attachment: AttachmentMetadata? = null,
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
            attachment = attachment,
            timestampSeconds = timestampSeconds,
        )
    }

    private fun seedThreads(): List<ChanThread> {
        val now = System.currentTimeMillis() / 1000L
        data class SeedReply(
            val name: String,
            val comment: String,
            val attachmentTim: Long? = null,
        )

        fun seed(
            threadId: Long,
            subject: String,
            opComment: String,
            opAttachmentTim: Long? = null,
            replies: List<SeedReply>,
        ): ChanThread {
            val op = createPost(
                postId = threadId,
                threadId = threadId,
                isOp = true,
                name = "Debug Poster",
                subject = subject,
                comment = opComment,
                timestampSeconds = now - 3_600L,
                attachment = opAttachmentTim?.let(DebugBoardAssets::attachment),
            )
            var replyId = threadId + 1
            val replyPosts = replies.mapIndexed { index, reply ->
                createPost(
                    postId = replyId++,
                    threadId = threadId,
                    isOp = false,
                    name = reply.name,
                    subject = null,
                    comment = reply.comment,
                    timestampSeconds = now - 1_800L + index * 120L,
                    attachment = reply.attachmentTim?.let(DebugBoardAssets::attachment),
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
        val withinTim = DebugBoardAssets.withinLimitTims
        val outsideTim = DebugBoardAssets.outsideLimitTims
        return listOf(
            seed(
                threadId = 900_101L,
                subject = "Aspect ratios — within limits",
                opComment = "Bundled offline test images from 2:5 (0.400) through 5:2 (2.500).",
                opAttachmentTim = withinTim[0],
                replies = listOf(
                    SeedReply("16:9 · 960×540 · 1.778", "Wide image, inside the reasonable range.", withinTim[1]),
                    SeedReply("1:1 · 600×600 · 1.000", "Square image, inside the reasonable range.", withinTim[2]),
                    SeedReply("3:4 · 600×800 · 0.750", "Portrait image, inside the reasonable range.", withinTim[3]),
                    SeedReply("9:16 · 540×960 · 0.563", "Tall image; cropped card aspect differs slightly from the fitted viewer.", withinTim[4]),
                    SeedReply("5:2 · 1000×400 · 2.500", "Upper boundary of the reasonable range.", withinTim[5]),
                    SeedReply("2:5 · 400×1000 · 0.400", "Lower boundary of the reasonable range.", withinTim[6]),
                ),
            ),
            seed(
                threadId = 900_201L,
                subject = "Aspect ratios — outside limits",
                opComment = "Extreme and just-outside-boundary test images; these skip high-quality preview loading.",
                opAttachmentTim = outsideTim[0],
                replies = listOf(
                    SeedReply("1:3 · 300×900 · 0.333", "Outside the lower bound.", outsideTim[1]),
                    SeedReply("4:1 · 1200×300 · 4.000", "Very wide image.", outsideTim[2]),
                    SeedReply("1:4 · 300×1200 · 0.250", "Very tall image.", outsideTim[3]),
                    SeedReply("399:1000 · 399×1000 · 0.399", "Just below the 0.400 lower bound.", outsideTim[4]),
                    SeedReply("2501:1000 · 2501×1000 · 2.501", "Just above the 2.500 upper bound.", outsideTim[5]),
                ),
            ),
            seed(
                threadId = 900_001L,
                subject = "Debug thread — try replying here",
                opComment = "Reply to this thread to test the posting indicator and jump countdown.",
                replies = listOf(
                    SeedReply("Anonymous", "First placeholder reply."),
                    SeedReply("Anonymous", ">>900001<br>Quoting the OP for watcher tests."),
                ),
            ),
            seed(
                threadId = 900_010L,
                subject = "Second placeholder thread",
                opComment = "More local activity for sorting and thread watcher testing.",
                replies = listOf(
                    SeedReply("Anonymous", "A reply with **no** network requests involved."),
                ),
            ),
        )
    }
}

data class PostResultIds(val threadId: Long, val postId: Long)
