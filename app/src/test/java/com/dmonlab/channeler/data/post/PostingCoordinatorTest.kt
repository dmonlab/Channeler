package com.dmonlab.channeler.data.post

import com.dmonlab.channeler.data.comment.ParsedComment
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.FetchResult
import com.dmonlab.channeler.data.model.Post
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
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

@OptIn(ExperimentalCoroutinesApi::class)
class PostingCoordinatorTest {

    private class FakeWatchRepository : WatchRepository {
        val ownPosts = mutableListOf<Long>()
        val receipts = mutableListOf<Long>()
        private val threadsFlow = MutableStateFlow<List<WatchedThread>>(emptyList())
        private val inboxFlow = MutableStateFlow<List<InboxItem>>(emptyList())
        override val threads: Flow<List<WatchedThread>> = threadsFlow
        override val inbox: Flow<List<InboxItem>> = inboxFlow
        override val unreadCount: Flow<Int> = inbox.map { list -> list.count { !it.isRead } }
        override fun observeThread(boardCode: String, threadId: Long): Flow<WatchedThread?> =
            threads.map { null }

        override suspend fun getThread(boardCode: String, threadId: Long): WatchedThread? = null
        override suspend fun recordOwnPost(boardCode: String, threadId: Long, postId: Long, isOp: Boolean, excerpt: String) {
            ownPosts += postId
        }

        override suspend fun addManualWatch(boardCode: String, threadId: Long, mode: WatchMode, intervalMinutes: Int, notificationsEnabled: Boolean) = error("unused")
        override suspend fun recordPostReceipt(boardCode: String, threadId: Long, postId: Long, excerpt: String) {
            receipts += postId
        }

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

    private class FakeThreadRepository(
        private val posts: List<Post>,
        var notFoundResponses: Int = 0,
    ) : ThreadRepository {
        var freshCalls = 0
        override suspend fun getThread(boardCode: String, threadId: Long): FetchResult<ChanThread> =
            getThreadFresh(boardCode, threadId)

        override suspend fun getThreadFresh(boardCode: String, threadId: Long): FetchResult<ChanThread> {
            freshCalls++
            if (notFoundResponses > 0) {
                notFoundResponses--
                return FetchResult.Failure(
                    com.dmonlab.channeler.data.model.DataError(
                        kind = com.dmonlab.channeler.data.model.DataErrorKind.NOT_FOUND,
                        message = "not yet",
                        httpCode = 404,
                    ),
                )
            }
            return FetchResult.Success(
                ChanThread(
                    boardCode = boardCode,
                    threadId = threadId,
                    op = posts.first(),
                    replies = posts.drop(1),
                ),
            )
        }
    }

    private fun post(id: Long) = Post(
        boardCode = "g",
        postId = id,
        threadId = 42L,
        isOp = id == 1L,
        timestampSeconds = id,
        parsedComment = ParsedComment.Empty,
    )

    @Test
    fun acceptedWhileAwayCreatesReceiptInsteadOfPill() = runTest {
        val watch = FakeWatchRepository()
        val coordinator = PostingCoordinator(FakeThreadRepository(listOf(post(1L), post(100L))), watch, this)
        val id = coordinator.beginPosting("g", isNewThread = false, excerpt = "hello")
        coordinator.accepted(id, "g", 42L, 100L, "hello")
        advanceUntilIdle()

        assertEquals(listOf(100L), watch.ownPosts)
        assertEquals(listOf(100L), watch.receipts)
        assertTrue(coordinator.active.value.isEmpty())
    }

    @Test
    fun acceptedWhileViewingConfirmsOnRefreshWithoutReceipt() = runTest {
        val watch = FakeWatchRepository()
        val coordinator = PostingCoordinator(FakeThreadRepository(listOf(post(1L), post(100L))), watch, this)
        coordinator.setVisibleThread("g", 42L)
        val id = coordinator.beginPosting("g", isNewThread = false, excerpt = "hello")
        coordinator.accepted(id, "g", 42L, 100L, "hello")
        advanceUntilIdle()

        assertEquals(PostingPhase.CONFIRMED, coordinator.active.value.single().phase)
        assertTrue(watch.receipts.isEmpty())
        assertEquals(1, watch.ownPosts.size)
    }

    @Test
    fun waitingPillStaysWhenPostIsNotVisibleYet() = runTest {
        val watch = FakeWatchRepository()
        val coordinator = PostingCoordinator(FakeThreadRepository(listOf(post(1L))), watch, this)
        coordinator.setVisibleThread("g", 42L)
        val id = coordinator.beginPosting("g", isNewThread = false, excerpt = "hello")
        coordinator.accepted(id, "g", 42L, 100L, "hello")
        advanceUntilIdle()

        assertEquals(PostingPhase.WAITING, coordinator.active.value.single().phase)
        assertFalse(coordinator.active.value.isEmpty())
    }

    @Test
    fun slowPropagationEventuallyConfirmsAfterSeveralNotFoundResponses() = runTest {
        val watch = FakeWatchRepository()
        val threads = FakeThreadRepository(listOf(post(1L), post(100L)), notFoundResponses = 5)
        val coordinator = PostingCoordinator(threads, watch, this)
        coordinator.setVisibleThread("g", 42L)
        val id = coordinator.beginPosting("g", isNewThread = false, excerpt = "hello")
        coordinator.accepted(id, "g", 42L, 100L, "hello")
        advanceUntilIdle()

        assertEquals(PostingPhase.CONFIRMED, coordinator.active.value.single().phase)
        assertEquals(6, threads.freshCalls)
    }

    @Test
    fun checkNowRestartsBackgroundConfirmationWhenStillNotVisible() = runTest {
        val watch = FakeWatchRepository()
        val threads = FakeThreadRepository(listOf(post(1L), post(100L)), notFoundResponses = 20)
        val coordinator = PostingCoordinator(
            threadRepository = threads,
            watchRepository = watch,
            scope = this,
            confirmationDelaysMillis = listOf(100L),
        )
        coordinator.setVisibleThread("g", 42L)
        val id = coordinator.beginPosting("g", isNewThread = false, excerpt = "hello")
        coordinator.accepted(id, "g", 42L, 100L, "hello")
        advanceUntilIdle()
        assertEquals(PostingPhase.WAITING, coordinator.active.value.single().phase)

        threads.notFoundResponses = 1
        coordinator.checkNow(id)
        advanceUntilIdle()
        assertEquals(PostingPhase.CONFIRMED, coordinator.active.value.single().phase)
    }

    @Test
    fun newThreadWithMissingPostIdFallsBackToThreadIdInsteadOfRecordingZero() = runTest {
        val watch = FakeWatchRepository()
        val coordinator = PostingCoordinator(
            FakeThreadRepository(listOf(post(42L), post(100L))),
            watch,
            this,
        )
        val id = coordinator.beginPosting("g", isNewThread = true, excerpt = "hello")
        coordinator.accepted(id, "g", 42L, postId = 0L, excerpt = "hello")

        val waiting = coordinator.active.value.single()
        assertEquals(42L, waiting.postId)
        advanceUntilIdle()
        assertEquals(PostingPhase.CONFIRMED, coordinator.active.value.single().phase)
        assertEquals(listOf(42L), watch.ownPosts)
        assertFalse(0L in watch.ownPosts)
    }

    @Test
    fun replyWithMissingPostIdDefersOwnPostUntilConfirmationFindsRealPost() = runTest {
        val watch = FakeWatchRepository()
        val coordinator = PostingCoordinator(
            FakeThreadRepository(listOf(post(42L), post(100L))),
            watch,
            this,
        )
        coordinator.setVisibleThread("g", 42L)
        val id = coordinator.beginPosting("g", isNewThread = false, excerpt = "", threadId = 42L)
        coordinator.accepted(id, "g", 42L, postId = 0L, excerpt = "")

        val waiting = coordinator.active.value.single()
        assertNull(waiting.postId)
        assertTrue(watch.ownPosts.isEmpty())

        advanceUntilIdle()
        val confirmed = coordinator.active.value.single()
        assertEquals(PostingPhase.CONFIRMED, confirmed.phase)
        assertEquals(100L, confirmed.postId)
        assertEquals(listOf(100L), watch.ownPosts)
        assertFalse(0L in watch.ownPosts)
    }

    @Test
    fun failedPostKeepsReasonAndRetryRequeuesSameItem() = runTest {
        val watch = FakeWatchRepository()
        val coordinator = PostingCoordinator(FakeThreadRepository(listOf(post(1L))), watch, this)
        var retries = 0
        val id = coordinator.beginPosting("g", isNewThread = false, excerpt = "hello", threadId = 42L)
        coordinator.failPosting(id, "VPN or proxy blocked the request") { retries++ }

        val failed = coordinator.active.value.single()
        assertEquals(PostingPhase.FAILED, failed.phase)
        assertEquals("VPN or proxy blocked the request", failed.error)
        assertTrue(failed.canRetry)

        coordinator.retry(id)
        val requeued = coordinator.active.value.single()
        assertEquals(id, requeued.id)
        assertEquals(PostingPhase.POSTING, requeued.phase)
        assertNull(requeued.error)
        assertFalse(requeued.canRetry)
        assertEquals(1, retries)

        coordinator.retry(id)
        assertEquals(1, retries)
    }

    @Test
    fun failedPostingCanBeDismissedAndHasNoReceipt() = runTest {
        val watch = FakeWatchRepository()
        val coordinator = PostingCoordinator(FakeThreadRepository(listOf(post(1L))), watch, this)
        val id = coordinator.beginPosting("g", isNewThread = false, excerpt = "hello")
        coordinator.failPosting(id, "network")
        assertEquals(PostingPhase.FAILED, coordinator.active.value.single().phase)
        coordinator.dismiss(id)
        assertNull(coordinator.active.value.firstOrNull())
        assertTrue(watch.receipts.isEmpty())
    }

    @Test
    fun concurrentRetryInvokesActionOnlyOnce() = runTest {
        val watch = FakeWatchRepository()
        val coordinator = PostingCoordinator(FakeThreadRepository(listOf(post(1L))), watch, this)
        repeat(50) {
            val invocations = AtomicInteger(0)
            val id = coordinator.beginPosting("g", isNewThread = false, excerpt = "hello", threadId = 42L)
            coordinator.failPosting(id, "network") { invocations.incrementAndGet() }

            val gate = CountDownLatch(1)
            val t1 = thread {
                gate.await()
                coordinator.retry(id)
            }
            val t2 = thread {
                gate.await()
                coordinator.retry(id)
            }
            gate.countDown()
            t1.join(2_000L)
            t2.join(2_000L)

            assertEquals(1, invocations.get())
            assertEquals(PostingPhase.POSTING, coordinator.active.value.single().phase)
            coordinator.dismiss(id)
        }
    }

    @Test
    fun confirmFromThreadIsIdempotentAndRecordsOwnPostOnce() = runTest {
        val watch = FakeWatchRepository()
        val coordinator = PostingCoordinator(
            FakeThreadRepository(listOf(post(42L)), notFoundResponses = 10),
            watch,
            this,
            confirmationDelaysMillis = listOf(10_000L),
        )
        coordinator.setVisibleThread("g", 42L)
        val id = coordinator.beginPosting("g", isNewThread = false, excerpt = "", threadId = 42L)
        coordinator.accepted(id, "g", 42L, postId = 0L, excerpt = "")

        val threadSnapshot = ChanThread(
            boardCode = "g",
            threadId = 42L,
            op = post(42L),
            replies = listOf(post(100L)),
        )
        coordinator.confirmFromThread("g", threadSnapshot)
        coordinator.confirmFromThread("g", threadSnapshot)
        advanceUntilIdle()

        assertEquals(PostingPhase.CONFIRMED, coordinator.active.value.single().phase)
        assertEquals(listOf(100L), watch.ownPosts)
    }
}
