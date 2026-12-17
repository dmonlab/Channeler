package com.dmonlab.channeler.data.status

import com.dmonlab.channeler.data.auth.CaptchaCoordinator
import com.dmonlab.channeler.data.auth.CaptchaRequest
import com.dmonlab.channeler.data.comment.ParsedComment
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.FetchResult
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.data.post.PostingCoordinator
import com.dmonlab.channeler.data.post.PostingPhase
import com.dmonlab.channeler.data.repository.ThreadRepository
import com.dmonlab.channeler.data.watch.InboxItem
import com.dmonlab.channeler.data.watch.WatchCheckResult
import com.dmonlab.channeler.data.watch.WatchMode
import com.dmonlab.channeler.data.watch.WatchRepository
import com.dmonlab.channeler.data.watch.WatchSyncSummary
import com.dmonlab.channeler.data.watch.WatchedThread
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PendingStatusCenterTest {

    private class FakeWatchRepository : WatchRepository {
        private val threadsFlow = MutableStateFlow<List<WatchedThread>>(emptyList())
        private val inboxFlow = MutableStateFlow<List<InboxItem>>(emptyList())
        override val threads: Flow<List<WatchedThread>> = threadsFlow
        override val inbox: Flow<List<InboxItem>> = inboxFlow
        override val unreadCount: Flow<Int> = inbox.map { 0 }
        override fun observeThread(boardCode: String, threadId: Long): Flow<WatchedThread?> = threads.map { null }
        override suspend fun getThread(boardCode: String, threadId: Long): WatchedThread? = null
        override suspend fun recordOwnPost(boardCode: String, threadId: Long, postId: Long, isOp: Boolean, excerpt: String) = Unit
        override suspend fun addManualWatch(boardCode: String, threadId: Long, mode: WatchMode, intervalMinutes: Int, notificationsEnabled: Boolean) = error("unused")
        override suspend fun recordPostReceipt(boardCode: String, threadId: Long, postId: Long, excerpt: String) = Unit
        override suspend fun checkThread(boardCode: String, threadId: Long) = WatchCheckResult(com.dmonlab.channeler.data.watch.WatchCheckOutcome.NOT_MODIFIED)
        override suspend fun checkDue(nowMillis: Long) = WatchSyncSummary()
        override suspend fun setMode(boardCode: String, threadId: Long, mode: WatchMode) = Unit
        override suspend fun setNotificationsEnabled(boardCode: String, threadId: Long, enabled: Boolean) = Unit
        override suspend fun setIntervalMinutes(boardCode: String, threadId: Long, minutes: Int) = Unit
        override suspend fun setPaused(boardCode: String, threadId: Long, paused: Boolean) = Unit
        override suspend fun removeThread(boardCode: String, threadId: Long) = Unit
        override suspend fun markRead(itemId: Long) = Unit
        override suspend fun markThreadRead(boardCode: String, threadId: Long) = Unit
        override suspend fun markAllRead() = Unit
        override suspend fun clearReadInbox() = Unit
        override suspend fun clearAll() = Unit
    }

    private fun post(id: Long) = Post(
        boardCode = "g",
        postId = id,
        threadId = 42L,
        isOp = id == 1L,
        timestampSeconds = id,
        parsedComment = ParsedComment.Empty,
    )

    private class FakeThreadRepository(private val posts: List<Post>) : ThreadRepository {
        override suspend fun getThread(boardCode: String, threadId: Long): FetchResult<ChanThread> =
            FetchResult.Success(
                ChanThread(
                    boardCode = boardCode,
                    threadId = threadId,
                    op = posts.first(),
                    replies = posts.drop(1),
                ),
            )
    }

    @Test
    fun confirmedCountdownPausesBehindHigherPriorityCaptchaAndExpiresWhenVisibleAgain() = runTest {
        val posting = PostingCoordinator(FakeThreadRepository(listOf(post(1L), post(100L))), FakeWatchRepository(), backgroundScope)
        val captcha = CaptchaCoordinator(backgroundScope)
        val center = PendingStatusCenter(posting, captcha, backgroundScope)
        posting.setVisibleThread("g", 42L)
        val postingId = posting.beginPosting("g", isNewThread = false, excerpt = "hello", threadId = 42L)
        posting.accepted(postingId, "g", 42L, 100L, "hello")
        runCurrent()

        assertEquals(PostingPhase.CONFIRMED, center.state.value.primary?.posting?.phase)
        assertEquals(1, center.state.value.count)

        advanceTimeBy(1_000L)
        runCurrent()
        val afterSecond = posting.active.value.first().countdownRemainingMillis
        assertTrue(afterSecond in 1L until 5_000L)

        val captchaId = captcha.start(CaptchaRequest("g", 42L), onSolved = {})
        captcha.reportPageReady()
        runCurrent()
        assertEquals(PendingStatusType.CAPTCHA, center.state.value.primary?.type)
        assertEquals(2, center.state.value.count)

        advanceTimeBy(2_000L)
        runCurrent()
        assertEquals(afterSecond, posting.active.value.first().countdownRemainingMillis)

        captcha.cancel(captchaId)
        runCurrent()
        assertEquals(PendingStatusType.POSTING, center.state.value.primary?.type)
        advanceTimeBy(afterSecond + 200L)
        runCurrent()
        assertTrue(posting.active.value.isEmpty())
    }

    @Test
    fun confirmedCountdownDoesNotExpireWhileAppIsBackgrounded() = runTest {
        val posting = PostingCoordinator(FakeThreadRepository(listOf(post(1L), post(100L))), FakeWatchRepository(), backgroundScope)
        val captcha = CaptchaCoordinator(backgroundScope)
        val center = PendingStatusCenter(posting, captcha, backgroundScope)
        posting.setVisibleThread("g", 42L)
        val postingId = posting.beginPosting("g", isNewThread = false, excerpt = "hello", threadId = 42L)
        posting.accepted(postingId, "g", 42L, 100L, "hello")
        runCurrent()
        center.setForeground(false)
        advanceTimeBy(10_000L)
        runCurrent()
        assertFalse(posting.active.value.isEmpty())
        center.setForeground(true)
        advanceTimeBy(6_000L)
        runCurrent()
        assertTrue(posting.active.value.isEmpty())
    }

    @Test
    fun localSlotClaimsAreCounted() = runTest {
        val center = PendingStatusCenter(
            PostingCoordinator(FakeThreadRepository(listOf(post(1L))), FakeWatchRepository(), backgroundScope),
            CaptchaCoordinator(backgroundScope),
            backgroundScope,
        )
        center.acquireLocalSlot()
        center.acquireLocalSlot()
        assertEquals(2, center.localSlotCount.value)
        center.releaseLocalSlot()
        center.releaseLocalSlot()
        center.releaseLocalSlot()
        assertEquals(0, center.localSlotCount.value)
    }
}
