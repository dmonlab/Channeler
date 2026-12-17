package com.dmonlab.channeler.ui.watch

import com.dmonlab.channeler.data.comment.CommentSpan
import com.dmonlab.channeler.data.comment.CommentSpanKind
import com.dmonlab.channeler.data.comment.ParsedComment
import com.dmonlab.channeler.data.comment.QuoteReference
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.data.watch.WatchMode
import com.dmonlab.channeler.data.watch.WatchedThread
import com.dmonlab.channeler.data.watch.quotedPostIds
import com.dmonlab.channeler.data.watch.sanitizeWatchInterval
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatcherInputTest {
    @Test
    fun parsesThreadUrlsAndShortForms() {
        assertEquals("g" to 12345L, WatcherViewModel.parseThreadInput("https://boards.4chan.org/g/thread/12345"))
        assertEquals("vg" to 99L, WatcherViewModel.parseThreadInput("vg/99"))
        assertEquals("a" to 7L, WatcherViewModel.parseThreadInput("a 7"))
        assertNull(WatcherViewModel.parseThreadInput("not a thread"))
    }

    @Test
    fun extractsQuoteReferencesFromParsedSpans() {
        val parsed = ParsedComment(
            lines = emptyList(),
            plainText = ">>100\n>>200",
        )
        val post = Post(
            boardCode = "g",
            postId = 300L,
            threadId = 1L,
            isOp = false,
            parsedComment = parsed.copy(
                lines = listOf(
                    com.dmonlab.channeler.data.comment.CommentLine(
                        listOf(
                            CommentSpan(
                                text = ">>100",
                                kind = CommentSpanKind.QUOTE_LINK,
                                quote = QuoteReference(100L),
                            ),
                        ),
                    ),
                    com.dmonlab.channeler.data.comment.CommentLine(
                        listOf(
                            CommentSpan(
                                text = ">>200",
                                kind = CommentSpanKind.QUOTE_LINK,
                                quote = QuoteReference(200L, boardCode = "g"),
                            ),
                        ),
                    ),
                ),
            ),
        )
        assertEquals(setOf(100L, 200L), post.quotedPostIds())
    }

    @Test
    fun intervalIsClampedAndDueUsesPerThreadInterval() {
        assertEquals(15, sanitizeWatchInterval(1))
        assertEquals(1440, sanitizeWatchInterval(9999))
        val watch = WatchedThread(
            boardCode = "g",
            threadId = 1L,
            intervalMinutes = 30,
            lastCheckedAtMillis = 1_000_000L,
        )
        assertFalse(watch.isDue(1_000_000L + 29 * 60_000L))
        assertTrue(watch.isDue(1_000_000L + 30 * 60_000L))
        assertFalse(watch.copy(status = com.dmonlab.channeler.data.watch.WatchStatus.PAUSED).isDue(Long.MAX_VALUE))
        assertEquals(WatchMode.DIRECT_REPLIES, WatchMode.entries.first { it.name == "DIRECT_REPLIES" })
    }
}
