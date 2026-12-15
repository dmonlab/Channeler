package com.dmonlab.channeler.data.filter

import com.dmonlab.channeler.data.media.DownloadDecision
import com.dmonlab.channeler.data.media.DownloadFilterHook
import com.dmonlab.channeler.data.media.MediaDownloadRequest
import com.dmonlab.channeler.data.model.AttachmentMetadata
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchivePolicyDownloadFilterTest {

    private class RecordingHook(var decision: DownloadDecision) : DownloadFilterHook {
        val requests = mutableListOf<MediaDownloadRequest>()

        override suspend fun evaluate(request: MediaDownloadRequest): DownloadDecision {
            requests += request
            return decision
        }
    }

    private fun request(threadId: Long? = 100L) = MediaDownloadRequest(
        boardCode = "g",
        threadId = threadId,
        postId = 42L,
        attachment = AttachmentMetadata(tim = 123L, ext = ".png", originalFilename = "pic"),
        mediaUrl = "https://i.4cdn.org/g/123.png",
        thumbnailUrl = "https://i.4cdn.org/g/123s.jpg",
        displayName = "g_123_pic.png",
        mimeType = "image/png",
    )

    @Test
    fun filterRuleSkipStillWinsAndPolicyIsNotConsulted() = runBlocking {
        val delegate = RecordingHook(DownloadDecision.Skip(reason = "Filtered by rule: spoilers"))
        var threadQueries = 0
        val filter = ArchivePolicyDownloadFilter(
            delegate = delegate,
            isTextOnlyArchiveMode = { true },
            isThreadArchived = { _, _ ->
                threadQueries++
                true
            },
        )

        val decision = filter.evaluate(request())

        assertTrue(decision is DownloadDecision.Skip)
        assertEquals("Filtered by rule: spoilers", (decision as DownloadDecision.Skip).reason)
        assertEquals(0, threadQueries)
        assertEquals(1, delegate.requests.size)
    }

    @Test
    fun textOnlyArchiveModeSkipsDownloadsForWatchedThreads() = runBlocking {
        val delegate = RecordingHook(DownloadDecision.Allow)
        val queried = mutableListOf<Pair<String, Long>>()
        val filter = ArchivePolicyDownloadFilter(
            delegate = delegate,
            isTextOnlyArchiveMode = { true },
            isThreadArchived = { board, threadId ->
                queried += board to threadId
                true
            },
        )

        val decision = filter.evaluate(request(threadId = 100L))

        assertTrue(decision is DownloadDecision.Skip)
        assertEquals(
            ArchivePolicyDownloadFilter.TEXT_ONLY_SKIP_REASON,
            (decision as DownloadDecision.Skip).reason,
        )
        assertEquals(listOf("g" to 100L), queried)
    }

    @Test
    fun textOnlyArchiveModeAllowsUnwatchedThreadsAndThreadlessRequests() = runBlocking {
        val delegate = RecordingHook(DownloadDecision.Allow)
        val filter = ArchivePolicyDownloadFilter(
            delegate = delegate,
            isTextOnlyArchiveMode = { true },
            isThreadArchived = { _, _ -> false },
        )

        assertSame(DownloadDecision.Allow, filter.evaluate(request(threadId = 100L)))
        assertSame(DownloadDecision.Allow, filter.evaluate(request(threadId = null)))
    }

    @Test
    fun mediaAndTextModeAllowsWatchedThreadDownloads() = runBlocking {
        val delegate = RecordingHook(DownloadDecision.Allow)
        var threadQueries = 0
        val filter = ArchivePolicyDownloadFilter(
            delegate = delegate,
            isTextOnlyArchiveMode = { false },
            isThreadArchived = { _, _ ->
                threadQueries++
                true
            },
        )

        assertSame(DownloadDecision.Allow, filter.evaluate(request()))
        assertEquals(0, threadQueries)
    }

    @Test
    fun failingDelegateOrArchiveLookupDoesNotBreakDownloads() = runBlocking {
        val failingDelegate = object : DownloadFilterHook {
            override suspend fun evaluate(request: MediaDownloadRequest): DownloadDecision =
                error("boom")
        }
        val filterWithFailingLookup = ArchivePolicyDownloadFilter(
            delegate = failingDelegate,
            isTextOnlyArchiveMode = { true },
            isThreadArchived = { _, _ -> error("db down") },
        )
        assertSame(DownloadDecision.Allow, filterWithFailingLookup.evaluate(request()))

        val filterWithFailingDelegateButNoTextOnly = ArchivePolicyDownloadFilter(
            delegate = failingDelegate,
            isTextOnlyArchiveMode = { false },
            isThreadArchived = { _, _ -> true },
        )
        assertSame(DownloadDecision.Allow, filterWithFailingDelegateButNoTextOnly.evaluate(request()))
    }
}
