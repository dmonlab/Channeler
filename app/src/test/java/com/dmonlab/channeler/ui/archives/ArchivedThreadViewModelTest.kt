package com.dmonlab.channeler.ui.archives

import com.dmonlab.channeler.data.archive.ArchivedThread
import com.dmonlab.channeler.data.archive.ArchivedThreadStatus
import com.dmonlab.channeler.data.comment.CommentParser
import com.dmonlab.channeler.data.filter.FilterAction
import com.dmonlab.channeler.data.filter.FilterField
import com.dmonlab.channeler.data.filter.FilterRule
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.data.reading.SharedPreferencesReadingHistoryRepository
import com.dmonlab.channeler.data.settings.InMemorySettingsKeyValueStore
import com.dmonlab.channeler.domain.filter.PostFilterState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ArchivedThreadViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun post(id: Long, isOp: Boolean = false, comment: String = "post $id") = Post(
        boardCode = "g",
        postId = id,
        threadId = 100L,
        isOp = isOp,
        rawComment = comment,
        parsedComment = CommentParser.parse(comment),
        timestampSeconds = id,
    )

    @Test
    fun appliesFiltersAtPresentationAndKeepsRawPostsIntact() = runTest {
        val repository = FakeArchiveRepository()
        val filterRepository = FakeFilterRuleRepository(
            listOf(
                FilterRule(
                    id = 1L,
                    name = "hide spam",
                    pattern = "spam",
                    field = FilterField.COMMENT,
                    action = FilterAction.HIDE,
                ),
            ),
        )
        repository.setArchivedThread(
            ArchivedThread(
                boardCode = "g",
                threadId = 100L,
                status = ArchivedThreadStatus.ACTIVE,
                postCount = 3,
            ),
        )
        repository.setPosts(
            "g",
            100L,
            listOf(
                post(10L, isOp = true, comment = "OP content"),
                post(11L, comment = "spam reply"),
                post(12L, comment = "normal reply"),
            ),
        )

        val viewModel = ArchivedThreadViewModel(
            archiveRepository = repository,
            filterRuleRepository = filterRepository,
            readingHistoryRepository = SharedPreferencesReadingHistoryRepository(
                InMemorySettingsKeyValueStore(),
            ),
            boardCode = "g",
            threadId = 100L,
        )

        val initial = viewModel.uiState.value
        assertFalse(initial.isLoading)
        assertEquals(3, initial.posts.size)
        assertEquals(initial.posts.size, initial.filteredPosts.size)
        assertEquals(
            listOf(
                PostFilterState.NORMAL,
                PostFilterState.HIDDEN,
                PostFilterState.NORMAL,
            ),
            initial.filteredPosts.map { it.state },
        )
        assertEquals("spam reply", initial.posts[1].parsedComment.plainText)

        viewModel.revealPost(11L)

        val revealedState = viewModel.uiState.value
        assertTrue(revealedState.filteredPosts[1].isRevealed)
        assertEquals(PostFilterState.NORMAL, revealedState.filteredPosts[1].state)
        assertEquals(3, revealedState.posts.size)
        assertEquals("spam reply", revealedState.posts[1].parsedComment.plainText)

        // Editing filter rules only changes presentation state, never saved posts.
        filterRepository.rulesFlow.value = emptyList()
        val afterRuleEdit = viewModel.uiState.value
        assertEquals(3, afterRuleEdit.posts.size)
        assertTrue(afterRuleEdit.filteredPosts.all { it.state == PostFilterState.NORMAL })
    }

    @Test
    fun missingArchivedThreadTransitionsToNotLoadingMissingState() = runTest {
        val repository = FakeArchiveRepository()
        val viewModel = ArchivedThreadViewModel(
            archiveRepository = repository,
            filterRuleRepository = FakeFilterRuleRepository(),
            readingHistoryRepository = SharedPreferencesReadingHistoryRepository(
                InMemorySettingsKeyValueStore(),
            ),
            boardCode = "g",
            threadId = 999L,
        )

        val state = viewModel.uiState.value

        assertFalse(state.isLoading)
        assertTrue(state.isMissing)
        assertNull(state.thread)
        assertNull(state.chanThread)
        assertTrue(state.filteredPosts.isEmpty())
    }
}
