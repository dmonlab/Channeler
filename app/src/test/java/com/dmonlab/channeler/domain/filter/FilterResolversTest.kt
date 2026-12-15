package com.dmonlab.channeler.domain.filter

import com.dmonlab.channeler.data.comment.CommentParser
import com.dmonlab.channeler.data.filter.FilterAction
import com.dmonlab.channeler.data.filter.FilterBackedDownloadFilter
import com.dmonlab.channeler.data.filter.FilterField
import com.dmonlab.channeler.data.filter.FilterRule
import com.dmonlab.channeler.data.media.BatchDownloadState
import com.dmonlab.channeler.data.media.BatchMediaDownloader
import com.dmonlab.channeler.data.media.DownloadDecision
import com.dmonlab.channeler.data.media.DownloadResult
import com.dmonlab.channeler.data.media.DownloadedMediaItem
import com.dmonlab.channeler.data.media.MediaDownloadRequest
import com.dmonlab.channeler.data.media.MediaDownloader
import com.dmonlab.channeler.data.media.ThreadMediaItem
import com.dmonlab.channeler.data.media.toDownloadRequest
import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.model.CatalogThread
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.data.repository.FilterRuleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterResolversTest {

    private fun catalogThread(
        threadId: Long,
        boardCode: String = "g",
        commentHtml: String = "hello",
        subject: String? = null,
        attachment: AttachmentMetadata? = null,
    ) = CatalogThread(
        boardCode = boardCode,
        threadId = threadId,
        subject = subject,
        rawComment = commentHtml,
        parsedComment = CommentParser.parse(commentHtml),
        attachment = attachment,
    )

    private fun post(
        postId: Long,
        commentHtml: String = "hello",
        isOp: Boolean = false,
        attachment: AttachmentMetadata? = null,
    ) = Post(
        boardCode = "g",
        postId = postId,
        threadId = 1L,
        isOp = isOp,
        rawComment = commentHtml,
        parsedComment = CommentParser.parse(commentHtml),
        attachment = attachment,
    )

    private fun rule(
        id: Long = 1L,
        name: String = "rule-$id",
        pattern: String,
        field: FilterField = FilterField.COMMENT,
        action: FilterAction = FilterAction.HIDE,
        boardCodes: Set<String> = emptySet(),
        isEnabled: Boolean = true,
    ) = FilterRule(
        id = id,
        name = name,
        pattern = pattern,
        field = field,
        action = action,
        boardCodes = boardCodes,
        isEnabled = isEnabled,
    )

    @Test
    fun catalogResolverHidesCollapsedAndHighlightedThreadsWithCounts() {
        val threads = listOf(
            catalogThread(threadId = 1L, commentHtml = "buy spam now"),
            catalogThread(threadId = 2L, commentHtml = "blur this thread"),
            catalogThread(threadId = 3L, commentHtml = "interesting thread"),
            catalogThread(threadId = 4L, commentHtml = "plain thread"),
        )
        val rules = listOf(
            rule(id = 1L, name = "hide spam", pattern = "spam", action = FilterAction.HIDE),
            rule(id = 2L, name = "collapse blur", pattern = "blur this", action = FilterAction.COLLAPSE),
            rule(id = 3L, name = "highlight interesting", pattern = "interesting", action = FilterAction.HIGHLIGHT),
        )

        val result = CatalogFilterResolver.apply(threads, rules)

        assertEquals(1, result.hiddenCount)
        assertEquals(listOf(2L, 3L, 4L), result.items.map { it.thread.threadId })
        val collapsed = result.items.first { it.thread.threadId == 2L }
        assertTrue(collapsed.isCollapsed)
        assertFalse(collapsed.isHidden)
        assertEquals(listOf("collapse blur"), collapsed.matchedRuleNames)
        val highlighted = result.items.first { it.thread.threadId == 3L }
        assertTrue(highlighted.isHighlighted)
        assertFalse(highlighted.isCollapsed)
        val plain = result.items.first { it.thread.threadId == 4L }
        assertFalse(plain.isCollapsed)
        assertFalse(plain.isHighlighted)
        assertTrue(plain.verdict.isEmpty)
    }

    @Test
    fun catalogRevealRestoresHiddenThreadAndUncollapsesCard() {
        val threads = listOf(
            catalogThread(threadId = 1L, commentHtml = "spam"),
            catalogThread(threadId = 2L, commentHtml = "blur"),
        )
        val rules = listOf(
            rule(id = 1L, pattern = "spam", action = FilterAction.HIDE),
            rule(id = 2L, pattern = "blur", action = FilterAction.COLLAPSE),
        )

        val revealed = CatalogFilterResolver.apply(
            threads = threads,
            rules = rules,
            revealedThreadIds = setOf(1L, 2L),
        )
        assertEquals(0, revealed.hiddenCount)
        assertEquals(listOf(1L, 2L), revealed.items.map { it.thread.threadId })
        val revealedHidden = revealed.items.first { it.thread.threadId == 1L }
        assertTrue(revealedHidden.isRevealed)
        assertFalse(revealedHidden.isHidden)
        val revealedCollapsed = revealed.items.first { it.thread.threadId == 2L }
        assertFalse(revealedCollapsed.isCollapsed)
    }

    @Test
    fun threadResolverKeepsHiddenPostsAsPlaceholdersAndPreservesQuoteIndices() {
        val posts = listOf(
            post(postId = 10L, commentHtml = "OP content", isOp = true),
            post(postId = 11L, commentHtml = "hidden spam reply"),
            post(postId = 12L, commentHtml = "normal reply"),
            post(postId = 13L, commentHtml = "collapsed spoiler", isOp = false),
        )
        val rules = listOf(
            rule(id = 1L, name = "hide spam", pattern = "spam", action = FilterAction.HIDE),
            rule(id = 2L, name = "collapse spoiler", pattern = "spoiler", action = FilterAction.COLLAPSE),
        )

        val filtered = ThreadFilterResolver.resolve(
            posts = posts,
            boardCode = "g",
            rules = rules,
        )

        // One row per post keeps indices aligned with thread.posts.
        assertEquals(posts.size, filtered.size)
        assertEquals(
            listOf(
                PostFilterState.NORMAL,
                PostFilterState.HIDDEN,
                PostFilterState.NORMAL,
                PostFilterState.COLLAPSED,
            ),
            filtered.map { it.state },
        )
        assertTrue(filtered[1].isHidden)
        assertFalse(filtered[1].isContentVisible)
        assertTrue(filtered[3].isCollapsed)
        assertEquals(listOf(10L, 12L), ThreadFilterResolver.visiblePosts(filtered).map { it.postId })

        val headerCount = 2
        assertEquals(2, ThreadFilterResolver.listIndexForPost(filtered, 10L, headerCount))
        assertEquals(3, ThreadFilterResolver.listIndexForPost(filtered, 11L, headerCount))
        assertEquals(5, ThreadFilterResolver.listIndexForPost(filtered, 13L, headerCount))
        assertEquals(-1, ThreadFilterResolver.listIndexForPost(filtered, 999L, headerCount))
    }

    @Test
    fun revealedPostIdsTemporarilyRestoreHiddenAndCollapsedPosts() {
        val posts = listOf(
            post(postId = 10L, commentHtml = "OP", isOp = true),
            post(postId = 11L, commentHtml = "hidden spam reply"),
            post(postId = 12L, commentHtml = "collapsed blur reply"),
        )
        val rules = listOf(
            rule(id = 1L, pattern = "spam", action = FilterAction.HIDE),
            rule(id = 2L, pattern = "blur", action = FilterAction.COLLAPSE),
        )

        val revealed = ThreadFilterResolver.resolve(
            posts = posts,
            boardCode = "g",
            rules = rules,
            revealedPostIds = setOf(11L, 12L),
        )

        assertTrue(revealed[1].isRevealed)
        assertEquals(PostFilterState.NORMAL, revealed[1].state)
        assertTrue(revealed[1].isContentVisible)
        assertEquals(PostFilterState.NORMAL, revealed[2].state)
        assertTrue(revealed[2].isContentVisible)
        assertEquals(listOf(10L, 11L, 12L), ThreadFilterResolver.visiblePosts(revealed).map { it.postId })
    }

    @Test
    fun opMatchedByHideRuleBecomesMarkedCollapsedPlaceholderInsteadOfDisappearing() {
        val posts = listOf(
            post(postId = 10L, commentHtml = "spam OP", isOp = true),
            post(postId = 11L, commentHtml = "normal reply"),
        )
        val rules = listOf(rule(id = 1L, pattern = "spam", action = FilterAction.HIDE))

        val filtered = ThreadFilterResolver.resolve(posts, "g", rules)

        assertEquals(PostFilterState.COLLAPSED, filtered[0].state)
        assertTrue(filtered[0].verdict.isHidden)
        assertFalse(filtered[0].isHidden)
        assertEquals(2, filtered.size)
    }

    @Test
    fun highlightRuleMarksPostWithoutHidingIt() {
        val posts = listOf(post(postId = 10L, commentHtml = "important announcement", isOp = true))
        val rules = listOf(rule(id = 1L, name = "announcements", pattern = "important", action = FilterAction.HIGHLIGHT))

        val filtered = ThreadFilterResolver.resolve(posts, "g", rules)

        assertEquals(PostFilterState.HIGHLIGHTED, filtered.single().state)
        assertTrue(filtered.single().isHighlighted)
        assertTrue(filtered.single().isContentVisible)
    }

    private fun mediaRequest(
        postId: Long = 100L,
        boardCode: String = "g",
        ext: String = ".webm",
        filename: String = "clip",
        fileSizeBytes: Long = 1024L,
    ): MediaDownloadRequest {
        val attachment = AttachmentMetadata(
            tim = 777L + postId,
            ext = ext,
            width = 640,
            height = 360,
            fileSizeBytes = fileSizeBytes,
            originalFilename = filename,
        )
        return ThreadMediaItem(
            boardCode = boardCode,
            threadId = 50L,
            postId = postId,
            attachment = attachment,
            indexInThread = 0,
        ).toDownloadRequest()
    }

    private class FakeFilterRuleRepository(
        private var storedRules: List<FilterRule> = emptyList(),
        private val failure: Exception? = null,
    ) : FilterRuleRepository {
        override val rules: Flow<List<FilterRule>> = flowOf(storedRules)

        override suspend fun getRules(): List<FilterRule> {
            failure?.let { throw it }
            return storedRules
        }

        override suspend fun getEnabledRules(): List<FilterRule> {
            failure?.let { throw it }
            return storedRules.filter { it.isEnabled }
        }

        override suspend fun saveRule(rule: FilterRule): FilterRule {
            storedRules = storedRules + rule
            return rule
        }

        override suspend fun setRuleEnabled(id: Long, enabled: Boolean) {
            storedRules = storedRules.map { if (it.id == id) it.copy(isEnabled = enabled) else it }
        }

        override suspend fun deleteRule(id: Long) {
            storedRules = storedRules.filterNot { it.id == id }
        }
    }

    @Test
    fun downloadFilterSkipsHideAndCollapseMatchesButAllowsHighlightAndUnmatched() = runBlocking {
        val filter = FilterBackedDownloadFilter(
            FakeFilterRuleRepository(
                listOf(
                    rule(
                        id = 1L,
                        name = "no webm",
                        pattern = "webm",
                        field = FilterField.EXTENSION,
                        action = FilterAction.HIDE,
                    ),
                    rule(
                        id = 2L,
                        name = "no big files",
                        pattern = ">5mb",
                        field = FilterField.FILE_SIZE,
                        action = FilterAction.COLLAPSE,
                    ),
                    rule(
                        id = 3L,
                        name = "mark png",
                        pattern = "png",
                        field = FilterField.EXTENSION,
                        action = FilterAction.HIGHLIGHT,
                    ),
                ),
            ),
        )

        val webmDecision = filter.evaluate(mediaRequest(ext = ".webm"))
        assertTrue(webmDecision is DownloadDecision.Skip)
        webmDecision as DownloadDecision.Skip
        assertEquals("1", webmDecision.ruleId)
        assertTrue(webmDecision.reason.orEmpty().contains("no webm"))

        val bigPngDecision = filter.evaluate(
            mediaRequest(ext = ".png", fileSizeBytes = 8L * 1024L * 1024L),
        )
        assertTrue(bigPngDecision is DownloadDecision.Skip)
        bigPngDecision as DownloadDecision.Skip
        assertEquals("2", bigPngDecision.ruleId)

        val pngDecision = filter.evaluate(mediaRequest(ext = ".png", fileSizeBytes = 1024L))
        assertEquals(DownloadDecision.Allow, pngDecision)

        val jpgDecision = filter.evaluate(mediaRequest(ext = ".jpg", fileSizeBytes = 1024L))
        assertEquals(DownloadDecision.Allow, jpgDecision)
    }

    @Test
    fun downloadFilterRespectsDisabledRulesAndBoardScopeAndRepositoryFailures() = runBlocking {
        val disabledFilter = FilterBackedDownloadFilter(
            FakeFilterRuleRepository(
                listOf(
                    rule(
                        id = 1L,
                        pattern = "webm",
                        field = FilterField.EXTENSION,
                        action = FilterAction.HIDE,
                        isEnabled = false,
                    ),
                ),
            ),
        )
        assertEquals(
            DownloadDecision.Allow,
            disabledFilter.evaluate(mediaRequest(ext = ".webm")),
        )

        val scopedFilter = FilterBackedDownloadFilter(
            FakeFilterRuleRepository(
                listOf(
                    rule(
                        id = 2L,
                        pattern = "webm",
                        field = FilterField.EXTENSION,
                        action = FilterAction.HIDE,
                        boardCodes = setOf("pol"),
                    ),
                ),
            ),
        )
        assertEquals(DownloadDecision.Allow, scopedFilter.evaluate(mediaRequest(boardCode = "g", ext = ".webm")))
        assertTrue(scopedFilter.evaluate(mediaRequest(boardCode = "pol", ext = ".webm")) is DownloadDecision.Skip)

        val failingFilter = FilterBackedDownloadFilter(
            FakeFilterRuleRepository(failure = IllegalStateException("db unavailable")),
        )
        assertEquals(
            DownloadDecision.Allow,
            failingFilter.evaluate(mediaRequest(ext = ".webm")),
        )
    }

    @Test
    fun batchDownloadRecordsSkippedItemsWithReasons() = runBlocking {
        val requests = listOf(
            mediaRequest(postId = 1L, ext = ".webm"),
            mediaRequest(postId = 2L, ext = ".png"),
        )
        val downloader = object : MediaDownloader {
            override suspend fun download(
                request: MediaDownloadRequest,
                onProgress: (Long, Long?) -> Unit,
            ): DownloadResult = if (request.attachment.ext == ".webm") {
                DownloadResult.Skipped(request = request, reason = "Filtered by rule: no webm")
            } else {
                DownloadResult.Success(
                    DownloadedMediaItem(
                        mediaUrl = request.mediaUrl,
                        boardCode = request.boardCode,
                        threadId = request.threadId,
                        postId = request.postId,
                        tim = request.attachment.tim,
                        extension = request.attachment.ext,
                        displayName = request.displayName,
                        mimeType = request.mimeType,
                        sizeBytes = 1L,
                        contentUri = "content://media/fake/${request.postId}",
                        savedToGallery = true,
                        downloadedAtMillis = 1L,
                    ),
                )
            }
        }

        val state: BatchDownloadState = BatchMediaDownloader(downloader).createSession(requests).run()

        assertEquals(1, state.completed)
        assertEquals(1, state.skipped)
        assertEquals(1, state.skippedItems.size)
        assertEquals("webm", state.skippedItems.single().request.extension.removePrefix("."))
        assertEquals("Filtered by rule: no webm", state.skippedItems.single().reason)
    }
}
