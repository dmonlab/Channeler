package com.dmonlab.channeler.ui.archives

import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.archive.ArchivedThread
import com.dmonlab.channeler.data.archive.ArchivedThreadStatus
import com.dmonlab.channeler.data.repository.ArchiveSyncResult
import com.dmonlab.channeler.data.repository.ArchiveSyncSummary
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
class ArchivesViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun archivedThread(
        boardCode: String = "g",
        threadId: Long = 100L,
        status: ArchivedThreadStatus = ArchivedThreadStatus.ACTIVE,
    ) = ArchivedThread(
        boardCode = boardCode,
        threadId = threadId,
        subject = "Subject",
        excerpt = "Excerpt",
        status = status,
        postCount = 2,
        mediaCount = 1,
    )

    @Test
    fun observesThreadsAndPreferencesAndClearsLoading() = runTest {
        val repository = FakeArchiveRepository()
        val preferences = FakeArchiveSyncPreferences(
            initialWifiOnly = true,
            initialIntervalMinutes = 60,
        )
        val thread = archivedThread()
        repository.threadsFlow.value = listOf(thread)

        val viewModel = ArchivesViewModel(repository, preferences)
        val state = viewModel.uiState.value

        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals(listOf(thread), state.threads)
        assertTrue(state.wifiOnly)
        assertEquals(60, state.syncIntervalMinutes)
        assertFalse(state.isEmpty)
        assertEquals(1, state.activeCount)
    }

    @Test
    fun syncNowReportsNewPostsAndClearsSyncingKey() = runTest {
        val repository = FakeArchiveRepository()
        val thread = archivedThread()
        repository.threadsFlow.value = listOf(thread)
        repository.syncResultProvider = { _, _ ->
            ArchiveSyncResult.Success(
                thread = thread.copy(postCount = 4, newPostCount = 2),
                addedPosts = 2,
            )
        }
        val viewModel = ArchivesViewModel(repository, FakeArchiveSyncPreferences())

        viewModel.syncNow(thread)

        val state = viewModel.uiState.value
        assertEquals(listOf("g" to 100L), repository.syncedThreads)
        assertNull(state.syncingThreadKey)
        assertEquals(R.string.archives_message_synced_new, state.message?.messageRes)
        assertEquals(listOf("g", 100L, 2), state.message?.formatArgs)
    }

    @Test
    fun syncNowMapsUpToDate404AndFailureMessages() = runTest {
        val repository = FakeArchiveRepository()
        val thread = archivedThread()
        repository.threadsFlow.value = listOf(thread)
        val viewModel = ArchivesViewModel(repository, FakeArchiveSyncPreferences())

        repository.syncResultProvider = { board, id ->
            ArchiveSyncResult.Success(ArchivedThread(board, id), addedPosts = 0)
        }
        viewModel.syncNow(thread)
        assertEquals(R.string.archives_message_synced_up_to_date, viewModel.uiState.value.message?.messageRes)

        repository.syncResultProvider = { board, id ->
            ArchiveSyncResult.NotFound(ArchivedThread(board, id, status = ArchivedThreadStatus.ARCHIVED_404))
        }
        viewModel.syncNow(thread)
        assertEquals(R.string.archives_message_archived_404, viewModel.uiState.value.message?.messageRes)

        repository.syncResultProvider = { _, _ ->
            ArchiveSyncResult.Failure(
                com.dmonlab.channeler.data.model.DataError(
                    com.dmonlab.channeler.data.model.DataErrorKind.NETWORK,
                    "offline",
                ),
            )
        }
        viewModel.syncNow(thread)
        val failureMessage = viewModel.uiState.value.message
        assertEquals(R.string.archives_message_sync_failed, failureMessage?.messageRes)
        assertEquals(listOf("offline"), failureMessage?.formatArgs)
        assertNull(viewModel.uiState.value.syncingThreadKey)
    }

    @Test
    fun syncAllNowReportsProgressAndAggregateResult() = runTest {
        val repository = FakeArchiveRepository()
        val active = archivedThread(threadId = 100L)
        val paused = archivedThread(threadId = 200L, status = ArchivedThreadStatus.PAUSED)
        repository.threadsFlow.value = listOf(active, paused)
        repository.syncAllSummary = ArchiveSyncSummary(
            syncedThreads = 1,
            addedPosts = 4,
            archived404Threads = 1,
            failedThreads = 1,
        )
        repository.progressSteps = listOf(1 to 2, 2 to 2)
        val viewModel = ArchivesViewModel(repository, FakeArchiveSyncPreferences())

        viewModel.syncAllNow()

        val state = viewModel.uiState.value
        assertEquals(1, repository.syncAllCalls)
        assertFalse(state.isSyncingAll)
        assertEquals(0, state.syncProgressCompleted)
        assertEquals(0, state.syncProgressTotal)
        assertEquals(R.string.archives_message_sync_all_result, state.message?.messageRes)
        // checkedThreads = synced + archived404 + failed = 3
        assertEquals(listOf(3, 4, 1, 1), state.message?.formatArgs)
    }

    @Test
    fun syncAllNowWithNoActiveThreadsEmitsNothingToSync() = runTest {
        val repository = FakeArchiveRepository()
        repository.threadsFlow.value = listOf(archivedThread(status = ArchivedThreadStatus.PAUSED))
        repository.syncAllSummary = ArchiveSyncSummary()
        val viewModel = ArchivesViewModel(repository, FakeArchiveSyncPreferences())

        viewModel.syncAllNow()

        assertEquals(R.string.archives_message_nothing_to_sync, viewModel.uiState.value.message?.messageRes)
        assertFalse(viewModel.uiState.value.isSyncingAll)
    }

    @Test
    fun togglePausedTransitionsAndSkipsArchived404() = runTest {
        val repository = FakeArchiveRepository()
        val active = archivedThread()
        repository.threadsFlow.value = listOf(active)
        val viewModel = ArchivesViewModel(repository, FakeArchiveSyncPreferences())

        viewModel.togglePaused(active)
        assertEquals(Triple("g", 100L, true), repository.pausedCalls.single())
        assertEquals(R.string.archives_message_paused, viewModel.uiState.value.message?.messageRes)

        repository.pausedCalls.clear()
        val paused = active.copy(status = ArchivedThreadStatus.PAUSED)
        viewModel.togglePaused(paused)
        assertEquals(Triple("g", 100L, false), repository.pausedCalls.single())
        assertEquals(R.string.archives_message_resumed, viewModel.uiState.value.message?.messageRes)

        repository.pausedCalls.clear()
        val archived = active.copy(status = ArchivedThreadStatus.ARCHIVED_404)
        viewModel.togglePaused(archived)
        assertTrue(repository.pausedCalls.isEmpty())
    }

    @Test
    fun deleteRequestsConfirmationAndRemovesThread() = runTest {
        val repository = FakeArchiveRepository()
        val thread = archivedThread()
        repository.setArchivedThread(thread)
        val viewModel = ArchivesViewModel(repository, FakeArchiveSyncPreferences())

        viewModel.requestDelete(thread)
        assertEquals(thread, viewModel.uiState.value.pendingDelete)

        viewModel.confirmDelete()

        val state = viewModel.uiState.value
        assertNull(state.pendingDelete)
        assertEquals(listOf("g" to 100L), repository.unwatchedThreads)
        assertTrue(state.threads.isEmpty())
        assertEquals(R.string.archives_message_unwatched, state.message?.messageRes)
    }

    @Test
    fun dismissDeleteKeepsThread() = runTest {
        val repository = FakeArchiveRepository()
        val thread = archivedThread()
        val viewModel = ArchivesViewModel(repository, FakeArchiveSyncPreferences())

        viewModel.requestDelete(thread)
        viewModel.dismissDelete()

        assertNull(viewModel.uiState.value.pendingDelete)
        assertTrue(repository.unwatchedThreads.isEmpty())
    }

    @Test
    fun preferencesChangesUpdateStateAndNotifyScheduler() = runTest {
        val repository = FakeArchiveRepository()
        val preferences = FakeArchiveSyncPreferences()
        var schedulerCalls = 0
        val viewModel = ArchivesViewModel(repository, preferences) {
            schedulerCalls++
        }

        viewModel.setWifiOnly(true)
        viewModel.setSyncInterval(15)

        val state = viewModel.uiState.value
        assertTrue(state.wifiOnly)
        assertEquals(15, state.syncIntervalMinutes)
        assertEquals(1, preferences.wifiOnlyChanges)
        assertEquals(1, preferences.intervalChanges)
        assertEquals(2, schedulerCalls)
    }
}
