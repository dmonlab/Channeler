package com.dmonlab.channeler.data.queue

import com.dmonlab.channeler.data.auth.CaptchaCoordinator
import com.dmonlab.channeler.data.auth.CaptchaRequest
import com.dmonlab.channeler.data.auth.CaptchaToken
import com.dmonlab.channeler.data.comment.ParsedComment
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.DataError
import com.dmonlab.channeler.data.model.DataErrorKind
import com.dmonlab.channeler.data.model.FetchResult
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.data.post.PostingCoordinator
import com.dmonlab.channeler.data.remote.PostResult
import com.dmonlab.channeler.data.repository.NewThreadRequest
import com.dmonlab.channeler.data.repository.PostRepository
import com.dmonlab.channeler.data.repository.ReplyRequest
import com.dmonlab.channeler.data.repository.ThreadRepository
import com.dmonlab.channeler.data.status.PendingStatusCenter
import com.dmonlab.channeler.data.status.PendingStatusType
import com.dmonlab.channeler.data.watch.InboxItem
import com.dmonlab.channeler.data.watch.WatchCheckResult
import com.dmonlab.channeler.data.watch.WatchMode
import com.dmonlab.channeler.data.watch.WatchRepository
import com.dmonlab.channeler.data.watch.WatchSyncSummary
import com.dmonlab.channeler.data.watch.WatchedThread
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
class PostQueueCoordinatorTest {

    private data class SubmissionCall(
        val comment: String,
        val captchaToken: CaptchaToken?,
    )

    private class ScriptedPostRepository(
        private val handler: (SubmissionCall, Int) -> PostResult,
    ) : PostRepository {
        val calls = mutableListOf<SubmissionCall>()

        override suspend fun submitThread(request: NewThreadRequest): PostResult {
            val call = SubmissionCall(request.comment, request.captchaToken)
            calls += call
            return handler(call, calls.size)
        }

        override suspend fun submitReply(request: ReplyRequest): PostResult {
            val call = SubmissionCall(request.comment, request.captchaToken)
            calls += call
            return handler(call, calls.size)
        }
    }

    private class FakeThreadRepository : ThreadRepository {
        override suspend fun getThread(boardCode: String, threadId: Long): FetchResult<ChanThread> =
            FetchResult.Failure(DataError(DataErrorKind.NETWORK, "unused"))
    }

    private class RecordingWatchRepository : WatchRepository {
        private val threadsFlow = kotlinx.coroutines.flow.MutableStateFlow<List<WatchedThread>>(emptyList())
        private val inboxFlow = kotlinx.coroutines.flow.MutableStateFlow<List<InboxItem>>(emptyList())
        val ownPosts = mutableListOf<Pair<Long, Boolean>>()
        override val threads: Flow<List<WatchedThread>> = threadsFlow
        override val inbox: Flow<List<InboxItem>> = inboxFlow
        override val unreadCount: Flow<Int> = inbox.map { 0 }
        override fun observeThread(boardCode: String, threadId: Long): Flow<WatchedThread?> =
            threads.map { null }

        override suspend fun getThread(boardCode: String, threadId: Long): WatchedThread? = null
        override suspend fun recordOwnPost(
            boardCode: String,
            threadId: Long,
            postId: Long,
            isOp: Boolean,
            excerpt: String,
        ) {
            ownPosts += postId to isOp
        }

        override suspend fun addManualWatch(
            boardCode: String,
            threadId: Long,
            mode: WatchMode,
            intervalMinutes: Int,
            notificationsEnabled: Boolean,
        ): WatchedThread = error("unused")

        override suspend fun recordPostReceipt(
            boardCode: String,
            threadId: Long,
            postId: Long,
            excerpt: String,
        ) = Unit
        override suspend fun checkThread(boardCode: String, threadId: Long) = WatchCheckResult(
            com.dmonlab.channeler.data.watch.WatchCheckOutcome.NOT_MODIFIED,
        )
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

    private class InMemoryPostQueueStore(var saved: PostQueueBatch? = null) : PostQueueStore {
        override fun load(): PostQueueBatch? = saved
        override fun save(batch: PostQueueBatch?) {
            saved = batch
        }
    }

    private class FakeQueueMediaStore(private val root: File) : PostQueueMediaStore {
        val deleted = mutableListOf<String>()
        override suspend fun import(uri: android.net.Uri): QueueMediaImportResult =
            error("unused in queue tests")
        override fun fileFor(storedFileName: String): File = File(root, storedFileName)
        override fun delete(storedFileName: String) {
            deleted += storedFileName
            File(root, storedFileName).delete()
        }
    }

    private fun testItem(
        id: Long,
        file: File,
        position: Int,
        comment: String = "image $id",
    ): PostQueueItem = PostQueueItem(
        id = id,
        storedFileName = file.name,
        uploadFileName = "upload$id.png",
        displayName = "image$id.png",
        mimeType = "image/png",
        comment = comment,
        position = position,
    )

    private fun createMediaDir(): File =
        Files.createTempDirectory("channeler-queue-test").toFile()

    private fun seedFiles(dir: File, vararg names: String): List<File> =
        names.map { name -> File(dir, name).apply { writeText("png") } }

    @Test
    fun numberingAppendsStableFinalLineAndPreservesText() {
        assertEquals("3/10", numberedComment("", 3, 10, enabled = true))
        assertEquals("hello\n3/10", numberedComment("hello\n", 3, 10, enabled = true))
        assertEquals("3/10\n3/10", numberedComment("3/10", 3, 10, enabled = true))
        assertEquals("hello", numberedComment("hello", 3, 10, enabled = false))
    }

    @Test
    fun batchSubmitsSequentiallyAndDeletesMediaAfterSuccess() = runTest {
        val dir = createMediaDir()
        val files = seedFiles(dir, "one.png", "two.png")
        val media = FakeQueueMediaStore(dir)
        val repo = ScriptedPostRepository { _, call -> PostResult.Success("g", 42L, 100L + call) }
        val posting = PostingCoordinator(FakeThreadRepository(), RecordingWatchRepository(), backgroundScope)
        val captcha = CaptchaCoordinator(backgroundScope)
        val store = InMemoryPostQueueStore()
        val queue = PostQueueCoordinator(
            postRepository = repo,
            postingCoordinator = posting,
            captchaCoordinator = captcha,
            mediaStore = media,
            store = store,
            scope = backgroundScope,
            captchaUseDelayMillis = 0L,
        )

        val started = queue.startBatch(
            boardCode = "g",
            threadId = 42L,
            isNewThread = false,
            items = files.mapIndexed { index, file ->
                testItem(index + 1L, file, index + 1)
            },
            numberComments = true,
        )

        assertTrue(started != null)
        runCurrent()
        assertEquals(2, repo.calls.size)
        assertEquals(listOf("image 1\n1/2", "image 2\n2/2"), repo.calls.map { it.comment })
        assertNull(queue.batch.value)
        assertNull(store.saved)
        assertEquals(listOf("one.png", "two.png"), media.deleted)
        assertFalse(files.any { it.exists() })
    }

    @Test
    fun captchaPausesHeadAndOnlyOneBatchCaptchaExistsAtATime() = runTest {
        val dir = createMediaDir()
        val files = seedFiles(dir, "one.png", "two.png")
        val media = FakeQueueMediaStore(dir)
        val repo = ScriptedPostRepository { call, _ ->
            if (call.captchaToken == null) {
                PostResult.CaptchaRequired
            } else {
                PostResult.Success("g", 42L, 200L)
            }
        }
        val posting = PostingCoordinator(FakeThreadRepository(), RecordingWatchRepository(), backgroundScope)
        val captcha = CaptchaCoordinator(backgroundScope)
        val store = InMemoryPostQueueStore()
        val queue = PostQueueCoordinator(
            postRepository = repo,
            postingCoordinator = posting,
            captchaCoordinator = captcha,
            mediaStore = media,
            store = store,
            scope = backgroundScope,
            captchaUseDelayMillis = 0L,
        )

        queue.startBatch(
            "g",
            42L,
            false,
            files.mapIndexed { index, file -> testItem(index + 1L, file, index + 1) },
            false,
        )
        runCurrent()

        assertEquals(1, repo.calls.size)
        assertEquals(1, captcha.sessions.value.size)
        val firstSession = captcha.session.value
        assertTrue(firstSession != null && !firstSession.isQueued)
        assertEquals(PostQueueItemStatus.WAITING_CAPTCHA, queue.batch.value?.items?.first()?.status)
        assertEquals(PostQueueItemStatus.PENDING, queue.batch.value?.items?.last()?.status)

        // A manual reply captcha started while the image batch is waiting joins the same FIFO.
        val manualId = captcha.start(
            CaptchaRequest("g", 42L),
            onSolved = {},
        )
        runCurrent()
        assertTrue(captcha.sessions.value.first { it.id == manualId }.isQueued)
        assertEquals(2, captcha.sessions.value.size)

        captcha.submitToken(CaptchaToken("manual", "ok"), firstSession!!.id)
        runCurrent()
        assertTrue(captcha.session.value?.id == manualId)

        // The batch does not create its second captcha until item one posts.
        captcha.submitToken(CaptchaToken("manual", "done"), manualId)
        runCurrent()
        assertTrue(captcha.session.value != null)
        assertEquals(3, repo.calls.size)
        val batchCaptcha = captcha.session.value!!
        captcha.submitToken(CaptchaToken("batch", "two"), batchCaptcha.id)
        runCurrent()

        assertEquals(4, repo.calls.size)
        assertTrue(captcha.sessions.value.isEmpty())
        assertNull(queue.batch.value)
    }

    @Test
    fun failurePausesAndRetryContinuesWithoutResubmittingTheFailedItemAutomatically() = runTest {
        val dir = createMediaDir()
        val files = seedFiles(dir, "one.png", "two.png")
        val media = FakeQueueMediaStore(dir)
        val repo = ScriptedPostRepository { _, call ->
            if (call == 1) {
                PostResult.Rejected("duplicate image")
            } else {
                PostResult.Success("g", 42L, 300L + call)
            }
        }
        val posting = PostingCoordinator(FakeThreadRepository(), RecordingWatchRepository(), backgroundScope)
        val queue = PostQueueCoordinator(
            postRepository = repo,
            postingCoordinator = posting,
            captchaCoordinator = CaptchaCoordinator(backgroundScope),
            mediaStore = media,
            store = InMemoryPostQueueStore(),
            scope = backgroundScope,
            captchaUseDelayMillis = 0L,
        )
        queue.startBatch(
            "g",
            42L,
            false,
            files.mapIndexed { index, file -> testItem(index + 1L, file, index + 1) },
            false,
        )
        runCurrent()

        assertEquals(1, repo.calls.size)
        assertEquals(PostQueueBatchStatus.PAUSED, queue.batch.value?.status)
        assertEquals(PostQueueItemStatus.FAILED, queue.batch.value?.currentItem?.status)
        assertEquals("duplicate image", queue.batch.value?.currentItem?.error)

        queue.retryCurrent()
        runCurrent()

        assertEquals(3, repo.calls.size)
        assertEquals(listOf("image 1", "image 1", "image 2"), repo.calls.map { it.comment })
        assertNull(queue.batch.value)
    }

    @Test
    fun skipFailedAndCancelRemainingRemoveTheirMedia() = runTest {
        val dir = createMediaDir()
        val files = seedFiles(dir, "one.png", "two.png", "three.png")
        val media = FakeQueueMediaStore(dir)
        val repo = ScriptedPostRepository { _, call ->
            if (call == 1) PostResult.Rejected("bad one") else PostResult.CaptchaRequired
        }
        val posting = PostingCoordinator(FakeThreadRepository(), RecordingWatchRepository(), backgroundScope)
        val captcha = CaptchaCoordinator(backgroundScope)
        val queue = PostQueueCoordinator(
            postRepository = repo,
            postingCoordinator = posting,
            captchaCoordinator = captcha,
            mediaStore = media,
            store = InMemoryPostQueueStore(),
            scope = backgroundScope,
            captchaUseDelayMillis = 0L,
        )
        queue.startBatch(
            "g",
            42L,
            false,
            files.mapIndexed { index, file -> testItem(index + 1L, file, index + 1) },
            false,
        )
        runCurrent()
        queue.skipCurrent()
        runCurrent()
        assertEquals(2, repo.calls.size)
        assertFalse(files[0].exists())
        assertEquals(PostQueueItemStatus.WAITING_CAPTCHA, queue.batch.value?.currentItem?.status)
        assertEquals(1, captcha.sessions.value.size)

        assertTrue(queue.cancelBatch())
        runCurrent()
        assertNull(queue.batch.value)
        assertTrue(captcha.sessions.value.isEmpty())
        assertFalse(File(dir, "two.png").exists())
        assertFalse(File(dir, "three.png").exists())
    }

    @Test
    fun restoredRunningBatchStaysPausedUntilResumeAndProcessDeathNeverAutoPosts() = runTest {
        val dir = createMediaDir()
        val files = seedFiles(dir, "one.png", "two.png")
        val media = FakeQueueMediaStore(dir)
        val repo = ScriptedPostRepository { _, call -> PostResult.Success("g", 42L, 500L + call) }
        val posting = PostingCoordinator(FakeThreadRepository(), RecordingWatchRepository(), backgroundScope)
        val items = files.mapIndexed { index, file ->
            testItem(index + 1L, file, index + 1).copy(
                status = if (index == 0) {
                    PostQueueItemStatus.WAITING_CAPTCHA
                } else {
                    PostQueueItemStatus.PENDING
                },
            )
        }
        val store = InMemoryPostQueueStore(
            PostQueueBatch(
                id = 77L,
                boardCode = "g",
                threadId = 42L,
                total = 2,
                status = PostQueueBatchStatus.RUNNING,
                items = items,
            ),
        )
        val queue = PostQueueCoordinator(
            postRepository = repo,
            postingCoordinator = posting,
            captchaCoordinator = CaptchaCoordinator(backgroundScope),
            mediaStore = media,
            store = store,
            scope = backgroundScope,
            captchaUseDelayMillis = 0L,
        )

        runCurrent()
        assertTrue(repo.calls.isEmpty())
        assertEquals(PostQueueBatchStatus.PAUSED, queue.batch.value?.status)
        assertEquals(PostQueuePauseReason.INTERRUPTED, queue.batch.value?.pauseReason)
        assertEquals(PostQueueItemStatus.PENDING, queue.batch.value?.items?.first()?.status)

        queue.resume()
        runCurrent()
        assertEquals(2, repo.calls.size)
        assertNull(queue.batch.value)
    }

    @Test
    fun processDeathDuringSubmitRequiresReviewInsteadOfSilentlyRetrying() = runTest {
        val dir = createMediaDir()
        val file = seedFiles(dir, "one.png").first()
        val media = FakeQueueMediaStore(dir)
        val repo = ScriptedPostRepository { _, _ -> PostResult.Success("g", 42L, 500L) }
        val posting = PostingCoordinator(FakeThreadRepository(), RecordingWatchRepository(), backgroundScope)
        val store = InMemoryPostQueueStore(
            PostQueueBatch(
                id = 78L,
                boardCode = "g",
                threadId = 42L,
                total = 1,
                status = PostQueueBatchStatus.RUNNING,
                items = listOf(
                    testItem(1L, file, 1).copy(status = PostQueueItemStatus.SUBMITTING),
                ),
            ),
        )
        val queue = PostQueueCoordinator(
            postRepository = repo,
            postingCoordinator = posting,
            captchaCoordinator = CaptchaCoordinator(backgroundScope),
            mediaStore = media,
            store = store,
            scope = backgroundScope,
            captchaUseDelayMillis = 0L,
        )

        runCurrent()
        assertTrue(repo.calls.isEmpty())
        assertEquals(PostQueueBatchStatus.PAUSED, queue.batch.value?.status)
        assertEquals(PostQueuePauseReason.FAILURE, queue.batch.value?.pauseReason)
        assertEquals(PostQueueItemStatus.FAILED, queue.batch.value?.currentItem?.status)
        assertTrue(queue.batch.value?.currentItem?.error?.contains("Check the thread") == true)

        queue.resume()
        runCurrent()
        assertTrue(repo.calls.isEmpty())

        assertTrue(queue.cancelBatch())
        runCurrent()
        assertNull(queue.batch.value)
        assertFalse(file.exists())
    }

    @Test
    fun statusCenterGroupsQueueAndItsCaptchaIntoOneItem() = runTest {
        val dir = createMediaDir()
        val files = seedFiles(dir, "one.png")
        val media = FakeQueueMediaStore(dir)
        val repo = ScriptedPostRepository { _, _ -> PostResult.CaptchaRequired }
        val posting = PostingCoordinator(FakeThreadRepository(), RecordingWatchRepository(), backgroundScope)
        val captcha = CaptchaCoordinator(backgroundScope)
        val queue = PostQueueCoordinator(
            postRepository = repo,
            postingCoordinator = posting,
            captchaCoordinator = captcha,
            mediaStore = media,
            store = InMemoryPostQueueStore(),
            scope = backgroundScope,
            captchaUseDelayMillis = 0L,
        )
        val center = PendingStatusCenter(
            postingCoordinator = posting,
            captchaCoordinator = captcha,
            scope = backgroundScope,
            postQueueCoordinator = queue,
        )
        queue.startBatch("g", 42L, false, listOf(testItem(1L, files.first(), 1)), false)
        runCurrent()
        runCurrent()

        assertEquals(1, center.state.value.count)
        assertEquals(PendingStatusType.QUEUE, center.state.value.primary?.type)
        assertEquals(1, center.state.value.primary?.queueBatch?.total)
        assertTrue(center.state.value.primary?.queueCaptcha != null)
        assertTrue(center.state.value.items.none { it.type == PendingStatusType.CAPTCHA })

        assertTrue(queue.cancelBatch())
        runCurrent()
        assertTrue(center.state.value.items.isEmpty())
    }
}
