package com.dmonlab.channeler.ui.archives

import androidx.compose.runtime.Immutable
import com.dmonlab.channeler.data.archive.ArchivedThread
import com.dmonlab.channeler.data.archive.ArchivedThreadStatus
import com.dmonlab.channeler.ui.components.formatDateTime

/** Immutable UI state for the Archives tab. */
@Immutable
data class ArchivesUiState(
    val isLoading: Boolean = true,
    val threads: List<ArchivedThread> = emptyList(),
    val error: String? = null,
    val syncingThreadKey: String? = null,
    val isSyncingAll: Boolean = false,
    val syncProgressCompleted: Int = 0,
    val syncProgressTotal: Int = 0,
    val pendingDelete: ArchivedThread? = null,
    val message: ArchivesMessage? = null,
    val wifiOnly: Boolean = false,
    val syncIntervalMinutes: Int = 30,
) {
    val isEmpty: Boolean get() = !isLoading && error == null && threads.isEmpty()
    val activeCount: Int get() = threads.count { it.status == ArchivedThreadStatus.ACTIVE }
    val isSyncingAny: Boolean get() = isSyncingAll || syncingThreadKey != null
    val syncProgress: Float?
        get() = syncProgressTotal
            .takeIf { it > 0 }
            ?.let { total -> (syncProgressCompleted.toFloat() / total.toFloat()).coerceIn(0f, 1f) }

    fun isSyncing(thread: ArchivedThread): Boolean = syncingThreadKey == thread.threadKey
    fun lastSyncText(thread: ArchivedThread): String {
        val millis = thread.lastActivityMillis
        return if (millis <= 0L) "" else formatDateTime(millis)
    }
}
