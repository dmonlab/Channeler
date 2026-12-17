package com.dmonlab.channeler.ui.post

import android.net.Uri
import com.dmonlab.channeler.data.auth.CaptchaRequest
import com.dmonlab.channeler.data.auth.CaptchaToken
import com.dmonlab.channeler.data.media.UploadMediaPreparer
import com.dmonlab.channeler.data.media.UploadPreparationResult
import com.dmonlab.channeler.data.remote.PostResult
import com.dmonlab.channeler.data.repository.NewThreadRequest
import com.dmonlab.channeler.data.repository.PostAttachment
import com.dmonlab.channeler.data.repository.PostRepository
import com.dmonlab.channeler.data.repository.ReplyRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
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
    ) = PostComposerViewModel(
        postRepository = repository,
        uploadMediaPreparer = FakeUploadMediaPreparer,
        mode = mode,
        initialComment = initialComment,
        captchaUseDelayMillis = { 1_000L },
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
