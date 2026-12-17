package com.dmonlab.channeler.ui.watch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.data.watch.InboxItem
import com.dmonlab.channeler.data.watch.WatchCheckOutcome
import com.dmonlab.channeler.data.watch.WatchMode
import com.dmonlab.channeler.data.watch.WatchRepository
import com.dmonlab.channeler.data.watch.WatchedThread
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WatcherUiState(
    val threads: List<WatchedThread> = emptyList(),
    val inbox: List<InboxItem> = emptyList(),
    val isLoading: Boolean = true,
    val checkingKeys: Set<String> = emptySet(),
    val isCheckingAll: Boolean = false,
    val message: String? = null,
    val isAddDialogOpen: Boolean = false,
    val isAdding: Boolean = false,
) {
    val yourPosts: List<InboxItem> get() = inbox.filter { it.kind.name == "OWN_POST_CONFIRMED" }
    val watchUpdates: List<InboxItem> get() = inbox.filter { it.kind.name != "OWN_POST_CONFIRMED" }
    val unreadCount: Int get() = inbox.count { !it.isRead }
}

class WatcherViewModel(
    private val repository: WatchRepository,
    private val onPreferencesChanged: () -> Unit = {},
) : ViewModel() {

    private val _uiState = MutableStateFlow(WatcherUiState())
    val uiState: StateFlow<WatcherUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                combine(repository.threads, repository.inbox) { threads, inbox ->
                    threads to inbox
                }.collect { (threads, inbox) ->
                    _uiState.update {
                        it.copy(
                            threads = threads,
                            inbox = inbox,
                            isLoading = false,
                        )
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                _uiState.update { it.copy(isLoading = false, message = error.message) }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }
    fun openAddDialog() = _uiState.update { it.copy(isAddDialogOpen = true) }
    fun closeAddDialog() = _uiState.update { it.copy(isAddDialogOpen = false) }

    fun addManual(
        rawInput: String,
        mode: WatchMode,
        intervalMinutes: Int,
        notificationsEnabled: Boolean,
    ) {
        val parsed = parseThreadInput(rawInput)
        if (parsed == null) {
            _uiState.update { it.copy(message = "Enter a valid thread URL or board/thread ID.") }
            return
        }
        if (_uiState.value.isAdding) return
        _uiState.update { it.copy(isAdding = true) }
        viewModelScope.launch {
            try {
                val (board, threadId) = parsed
                repository.addManualWatch(
                    boardCode = board,
                    threadId = threadId,
                    mode = mode,
                    intervalMinutes = intervalMinutes,
                    notificationsEnabled = notificationsEnabled,
                )
                _uiState.update { it.copy(isAdding = false, isAddDialogOpen = false) }
                checkThread(board, threadId)
                onPreferencesChanged()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(isAdding = false, message = error.message ?: "Couldn't add thread")
                }
            }
        }
    }

    fun checkNow(thread: WatchedThread) {
        if (thread.key in _uiState.value.checkingKeys) return
        viewModelScope.launch { checkThread(thread.boardCode, thread.threadId) }
    }

    fun checkAll() {
        val threads = _uiState.value.threads.filter { !it.isEnded }
        if (_uiState.value.isCheckingAll || threads.isEmpty()) return
        _uiState.update { it.copy(isCheckingAll = true) }
        viewModelScope.launch {
            var newItems = 0
            for (thread in threads) {
                val result = repository.checkThread(thread.boardCode, thread.threadId)
                newItems += result.newItems.size
            }
            _uiState.update {
                it.copy(
                    isCheckingAll = false,
                    message = if (newItems > 0) "$newItems new updates" else "No new updates",
                )
            }
        }
    }

    private suspend fun checkThread(board: String, threadId: Long) {
        val key = "$board:$threadId"
        _uiState.update { it.copy(checkingKeys = it.checkingKeys + key) }
        val message = try {
            val result = repository.checkThread(board, threadId)
            when (result.outcome) {
                    WatchCheckOutcome.UPDATED -> if (result.newItems.isNotEmpty()) {
                        "${result.newItems.size} new updates"
                    } else {
                        "No new updates"
                    }

                    WatchCheckOutcome.BASELINE_SET -> "Baseline saved; future posts will appear here"
                    WatchCheckOutcome.NOT_MODIFIED -> "No new updates"
                    WatchCheckOutcome.PAUSED -> "Thread is paused"
                    WatchCheckOutcome.ENDED -> "Thread ended (404)"
                WatchCheckOutcome.FAILED -> "Check failed: ${result.error.orEmpty()}"
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            "Check failed: ${error.message.orEmpty()}"
        }
        _uiState.update {
            it.copy(
                checkingKeys = it.checkingKeys - key,
                message = message,
            )
        }
    }

    fun setMode(thread: WatchedThread, mode: WatchMode) = launchAction {
        repository.setMode(thread.boardCode, thread.threadId, mode)
    }

    fun setNotifications(thread: WatchedThread, enabled: Boolean) = launchAction {
        repository.setNotificationsEnabled(thread.boardCode, thread.threadId, enabled)
    }

    fun setInterval(thread: WatchedThread, minutes: Int) = launchAction {
        repository.setIntervalMinutes(thread.boardCode, thread.threadId, minutes)
        onPreferencesChanged()
    }

    fun togglePaused(thread: WatchedThread) = launchAction {
        repository.setPaused(thread.boardCode, thread.threadId, !thread.isPaused)
        onPreferencesChanged()
    }

    fun remove(thread: WatchedThread) = launchAction {
        repository.removeThread(thread.boardCode, thread.threadId)
        onPreferencesChanged()
    }

    fun markRead(item: InboxItem) = launchAction { repository.markRead(item.id) }
    fun markThreadRead(item: InboxItem) = launchAction {
        repository.markThreadRead(item.boardCode, item.threadId)
    }
    fun markAllRead() = launchAction { repository.markAllRead() }
    fun clearRead() = launchAction { repository.clearReadInbox() }

    private fun launchAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                _uiState.update { it.copy(message = error.message ?: "Action failed") }
            }
        }
    }

    companion object {
        private val URL_REGEX = Regex("""(?:https?://)?(?:boards\.4chan(?:nel)?\.org/)?/?([a-zA-Z0-9]+)/thread/(\d+)""")
        private val SHORT_REGEX = Regex("""^/?([a-zA-Z0-9]+)[/ ]+(\d+)$""")

        fun parseThreadInput(raw: String): Pair<String, Long>? {
            val trimmed = raw.trim()
            val match = URL_REGEX.find(trimmed) ?: SHORT_REGEX.find(trimmed) ?: return null
            val board = match.groupValues[1].lowercase()
            val threadId = match.groupValues[2].toLongOrNull() ?: return null
            if (board.isBlank() || threadId <= 0L) return null
            return board to threadId
        }

        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ChannelerApplication
                WatcherViewModel(
                    repository = application.container.watchRepository,
                    onPreferencesChanged = {
                        com.dmonlab.channeler.data.work.WatchSyncScheduler.schedulePeriodic(application)
                    },
                )
            }
        }
    }
}
