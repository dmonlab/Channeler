package com.dmonlab.channeler.ui.post

import android.net.Uri
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dmonlab.channeler.data.auth.CaptchaCoordinator
import com.dmonlab.channeler.data.auth.CaptchaRequest
import com.dmonlab.channeler.data.auth.CaptchaToken
import com.dmonlab.channeler.data.comment.ParsedComment
import com.dmonlab.channeler.data.media.UploadMediaPreparer
import com.dmonlab.channeler.data.media.UploadPreparationResult
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.FetchResult
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.data.post.PostingCoordinator
import com.dmonlab.channeler.data.post.PostingPhase
import com.dmonlab.channeler.data.remote.PostResult
import com.dmonlab.channeler.data.repository.NewThreadRequest
import com.dmonlab.channeler.data.repository.PostAttachment
import com.dmonlab.channeler.data.repository.PostRepository
import com.dmonlab.channeler.data.repository.ReplyRequest
import com.dmonlab.channeler.data.repository.ThreadRepository
import com.dmonlab.channeler.data.watch.InboxItem
import com.dmonlab.channeler.data.watch.WatchCheckOutcome
import com.dmonlab.channeler.data.watch.WatchCheckResult
import com.dmonlab.channeler.data.watch.WatchMode
import com.dmonlab.channeler.data.watch.WatchRepository
import com.dmonlab.channeler.data.watch.WatchSyncSummary
import com.dmonlab.channeler.data.watch.WatchedThread
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PostComposerViewModelTest {

    private fun viewModelTest(block: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            block()
        } finally {
            Dispatchers.resetMain()
        }
    }

    private fun createViewModel(
        repository: FakePostRepository = FakePostRepository(),
        mode: ComposerMode = ComposerMode.Reply(boardCode = "g", threadId = 123L),
        initialComment: String = "",
        submissionScope: CoroutineScope? = null,
        postingCoordinator: PostingCoordinator? = null,
        captchaCoordinator: CaptchaCoordinator? = null,
    ) = PostComposerViewModel(
        postRepository = repository,
        uploadMediaPreparer = FakeUploadMediaPreparer,
        mode = mode,
        initialComment = initialComment,
        captchaUseDelayMillis = { 1_000L },
        submissionScope = submissionScope,
        postingCoordinator = postingCoordinator,
        captchaCoordinator = captchaCoordinator,
    )

    @Test
    fun addQuotePrefillsComment() = viewModelTest {
        val viewModel = createViewModel(mode = ComposerMode.Reply("g", 123L))

        viewModel.addQuote(456L)

        assertEquals(">>456\n", viewModel.uiState.value.comment)

        viewModel.onCommentChange("hello")
        viewModel.addQuote(789L)

        assertEquals("hello\n>>789\n", viewModel.uiState.value.comment)
    }

    @Test
    fun captchaRequiredThenSolvedRetriesWithToken() = viewModelTest {
        val repository = FakePostRepository(
            replyHandler = { request ->
                if (request.captchaToken == null) {
                    PostResult.CaptchaRequired
                } else {
                    PostResult.Success("g", threadId = 123L, postId = 999L)
                }
            },
        )
        val viewModel = createViewModel(repository = repository)
        viewModel.onCommentChange("draft reply")
        val event = async { viewModel.events.first() }

        viewModel.submit()
        runCurrent()

        val waiting = viewModel.uiState.value
        assertEquals(CaptchaRequest("g", 123L), waiting.pendingCaptcha)
        assertFalse(waiting.isSubmitting)
        assertEquals("draft reply", waiting.comment)
        assertEquals(1, repository.replyRequests.size)
        assertNull(repository.replyRequests.single().captchaToken)

        val token = CaptchaToken(challenge = "challenge-value", response = "response-value")
        viewModel.onCaptchaSolved(token)
        advanceTimeBy(1_000L)
        runCurrent()

        val solved = viewModel.uiState.value
        assertNull(solved.pendingCaptcha)
        assertEquals("", solved.comment)
        assertEquals(2, repository.replyRequests.size)
        assertEquals(token, repository.replyRequests[1].captchaToken)
        assertEquals(PostSubmitted("g", 123L, 999L), event.await())
    }

    @Test
    fun dismissingCaptchaKeepsDraftIntact() = viewModelTest {
        val repository = FakePostRepository(
            replyHandler = { PostResult.CaptchaRequired },
        )
        val viewModel = createViewModel(repository = repository)
        viewModel.onCommentChange("still here")

        viewModel.submit()
        runCurrent()
        assertEquals(CaptchaRequest("g", 123L), viewModel.uiState.value.pendingCaptcha)

        viewModel.onCaptchaDismissed()

        assertNull(viewModel.uiState.value.pendingCaptcha)
        assertEquals("still here", viewModel.uiState.value.comment)
    }

    @Test
    fun draftPreservedWhenPostingIsRejected() = viewModelTest {
        val repository = FakePostRepository(
            replyHandler = { PostResult.Rejected("Duplicate file.") },
        )
        val viewModel = createViewModel(repository = repository)
        viewModel.onNameChange("Anon")
        viewModel.onCommentChange("keep this text")

        viewModel.submit()
        runCurrent()

        val state = viewModel.uiState.value
        assertEquals("Anon", state.name)
        assertEquals("keep this text", state.comment)
        assertEquals(ComposerError.Rejected("Duplicate file."), state.error)
        assertFalse(state.isSubmitting)
    }

    @Test
    fun successClearsDraftAndEmitsSubmittedEvent() = viewModelTest {
        val repository = FakePostRepository(
            threadHandler = { PostResult.Success("g", threadId = 555L, postId = 555L) },
        )
        val viewModel = createViewModel(
            repository = repository,
            mode = ComposerMode.NewThread("g"),
        )
        viewModel.onNameChange("Anon")
        viewModel.onSubjectChange("New thread")
        viewModel.onCommentChange("opening post")
        val event = async { viewModel.events.first() }

        viewModel.submit()
        runCurrent()

        val state = viewModel.uiState.value
        assertEquals("", state.name)
        assertEquals("", state.subject)
        assertEquals("", state.comment)
        assertNull(state.attachment)
        assertNull(state.error)
        assertFalse(state.isSubmitting)
        val request = repository.threadRequests.single()
        assertEquals("New thread", request.subject)
        assertEquals("opening post", request.comment)
        assertEquals(PostSubmitted("g", 555L, 555L), event.await())
    }

    @Test
    fun cooldownDisablesSubmitAndCountsDown() = viewModelTest {
        val repository = FakePostRepository(
            replyHandler = { PostResult.Cooldown(secondsRemaining = 3L) },
        )
        val viewModel = createViewModel(repository = repository)
        viewModel.onCommentChange("wait a moment")

        viewModel.submit()
        runCurrent()

        assertEquals(3L, viewModel.uiState.value.cooldownSeconds)
        assertFalse(viewModel.uiState.value.canSubmit)
        assertEquals("wait a moment", viewModel.uiState.value.comment)

        // Submitting during the cooldown must not reach the repository.
        viewModel.submit()
        runCurrent()
        assertEquals(1, repository.replyRequests.size)

        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(2L, viewModel.uiState.value.cooldownSeconds)
        assertFalse(viewModel.uiState.value.canSubmit)

        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(1L, viewModel.uiState.value.cooldownSeconds)

        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(0L, viewModel.uiState.value.cooldownSeconds)
        assertTrue(viewModel.uiState.value.canSubmit)
    }

    @Test
    fun coordinatorRetryDuringCooldownStaysRetryableAndSucceedsAfterCooldown() = viewModelTest {
        var attempts = 0
        val repository = FakePostRepository(
            replyHandler = {
                attempts++
                if (attempts == 1) {
                    PostResult.Cooldown(secondsRemaining = 3L)
                } else {
                    PostResult.Success("g", threadId = 123L, postId = 999L)
                }
            },
        )
        val watch = FakeWatchRepository()
        val postingCoordinator = PostingCoordinator(
            threadRepository = FakeThreadRepository(postId = 999L),
            watchRepository = watch,
            scope = backgroundScope,
        )
        postingCoordinator.setVisibleThread("g", 123L)
        val viewModel = createViewModel(
            repository = repository,
            submissionScope = backgroundScope,
            postingCoordinator = postingCoordinator,
        )
        viewModel.onCommentChange("retry after cooldown")

        viewModel.submit()
        runCurrent()

        val failed = postingCoordinator.active.value.single()
        assertEquals(PostingPhase.FAILED, failed.phase)
        assertTrue(failed.canRetry)

        // Retrying before cooldown ends must not leave the coordinator stuck in POSTING.
        advanceTimeBy(1_000L)
        runCurrent()
        postingCoordinator.retry(failed.id)
        runCurrent()

        val stillFailed = postingCoordinator.active.value.single()
        assertEquals(PostingPhase.FAILED, stillFailed.phase)
        assertTrue(stillFailed.canRetry)
        assertEquals(1, repository.replyRequests.size)

        // Once cooldown expires, retrying submits the draft and confirms.
        advanceTimeBy(2_000L)
        runCurrent()
        postingCoordinator.retry(failed.id)
        runCurrent()
        advanceUntilIdle()

        assertEquals(2, repository.replyRequests.size)
        assertEquals(PostingPhase.CONFIRMED, postingCoordinator.active.value.single().phase)
    }

    @Test
    fun clearingViewModelDetachesCallbacksWhileAllowingCooldownRetryAndCaptchaCompletion() = viewModelTest {
        var attempts = 0
        val repository = FakePostRepository(
            replyHandler = { request ->
                attempts++
                when {
                    attempts == 1 -> PostResult.Cooldown(secondsRemaining = 2L)
                    request.captchaToken == null -> PostResult.CaptchaRequired
                    else -> PostResult.Success("g", threadId = 123L, postId = 888L)
                }
            },
        )
        val watch = FakeWatchRepository()
        val postingCoordinator = PostingCoordinator(
            threadRepository = FakeThreadRepository(postId = 888L),
            watchRepository = watch,
            scope = backgroundScope,
        )
        val captchaCoordinator = CaptchaCoordinator(backgroundScope)

        val store = ViewModelStore()
        val factory = viewModelFactory {
            initializer {
                createViewModel(
                    repository = repository,
                    submissionScope = backgroundScope,
                    postingCoordinator = postingCoordinator,
                    captchaCoordinator = captchaCoordinator,
                )
            }
        }
        val viewModel = ViewModelProvider(store, factory)[PostComposerViewModel::class.java]
        viewModel.onCommentChange("survives screen close")

        viewModel.submit()
        runCurrent()
        val postingId = postingCoordinator.active.value.single().id

        // Navigate away: ViewModel is cleared while cooldown is still counting down.
        store.clear()
        assertTrue(viewModel.isDetachedForTest())

        advanceTimeBy(2_000L)
        runCurrent()

        // Retry after cooldown triggers CaptchaRequired, then solving captcha completes the post.
        postingCoordinator.retry(postingId)
        runCurrent()
        assertEquals(1, captchaCoordinator.sessions.value.size)

        captchaCoordinator.submitToken(CaptchaToken("challenge", "response"))
        advanceTimeBy(1_000L)
        advanceUntilIdle()

        assertEquals(3, repository.replyRequests.size)
        assertEquals(listOf(888L), watch.ownPosts)
        assertEquals(listOf(888L), watch.receipts)
    }

    private class FakeThreadRepository(private val postId: Long) : ThreadRepository {
        override suspend fun getThread(boardCode: String, threadId: Long): FetchResult<ChanThread> =
            FetchResult.Success(
                ChanThread(
                    boardCode = boardCode,
                    threadId = threadId,
                    op = Post(
                        boardCode = boardCode,
                        postId = threadId,
                        threadId = threadId,
                        isOp = true,
                        timestampSeconds = 1L,
                        parsedComment = ParsedComment.Empty,
                    ),
                    replies = listOf(
                        Post(
                            boardCode = boardCode,
                            postId = postId,
                            threadId = threadId,
                            isOp = false,
                            timestampSeconds = 2L,
                            parsedComment = ParsedComment.Empty,
                        ),
                    ),
                ),
            )
    }

    private class FakeWatchRepository : WatchRepository {
        val ownPosts = mutableListOf<Long>()
        val receipts = mutableListOf<Long>()
        private val threadsFlow = MutableStateFlow<List<WatchedThread>>(emptyList())
        private val inboxFlow = MutableStateFlow<List<InboxItem>>(emptyList())
        override val threads: Flow<List<WatchedThread>> = threadsFlow
        override val inbox: Flow<List<InboxItem>> = inboxFlow
        override val unreadCount: Flow<Int> = inbox.map { 0 }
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

        override suspend fun checkThread(boardCode: String, threadId: Long) = WatchCheckResult(WatchCheckOutcome.NOT_MODIFIED)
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

    private class FakePostRepository(
        private val threadHandler: suspend (NewThreadRequest) -> PostResult = {
            PostResult.NetworkError("unused")
        },
        private val replyHandler: suspend (ReplyRequest) -> PostResult = {
            PostResult.NetworkError("unused")
        },
    ) : PostRepository {
        val threadRequests = mutableListOf<NewThreadRequest>()
        val replyRequests = mutableListOf<ReplyRequest>()

        override suspend fun submitThread(request: NewThreadRequest): PostResult {
            threadRequests += request
            return threadHandler(request)
        }

        override suspend fun submitReply(request: ReplyRequest): PostResult {
            replyRequests += request
            return replyHandler(request)
        }
    }

    private object FakeUploadMediaPreparer : UploadMediaPreparer {
        override fun isAllowed(fileName: String, mimeType: String?): Boolean = true

        override suspend fun prepareFromUri(
            uri: Uri,
            displayName: String?,
            mimeType: String?,
        ): UploadPreparationResult = UploadPreparationResult.Invalid("unused")

        override fun cleanup(attachment: PostAttachment) = Unit
    }
}
