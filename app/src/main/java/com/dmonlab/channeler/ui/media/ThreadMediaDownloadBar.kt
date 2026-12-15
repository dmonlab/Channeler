package com.dmonlab.channeler.ui.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.media.BatchDownloadState
import com.dmonlab.channeler.data.media.BatchDownloadStatus

/**
 * Inline "Download all media in thread" action with live batch progress, cancel and
 * retry-failed controls. Shown at the top of the thread list whenever the thread has at
 * least one attachment.
 */
@Composable
fun ThreadMediaDownloadBar(
    mediaCount: Int,
    batchState: BatchDownloadState,
    threadId: Long,
    onDownloadAll: () -> Unit,
    onCancel: () -> Unit,
    onRetryFailed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (mediaCount <= 0) return

    // Ignore batch state from a different thread; starting a new batch is always allowed.
    val state = if (batchState.threadId == null || batchState.threadId == threadId) {
        batchState
    } else {
        BatchDownloadState()
    }
    val isRunning = state.isRunning
    val statusText = batchStatusText(state)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.thread_media_summary, mediaCount),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (statusText != null) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (isRunning) {
                    TextButton(onClick = onCancel) {
                        Text(stringResource(R.string.thread_download_cancel))
                    }
                } else {
                    FilledTonalButton(onClick = onDownloadAll) {
                        Icon(
                            imageVector = MediaIcons.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.thread_download_all, mediaCount))
                    }
                }
            }

            if (state.status != BatchDownloadStatus.IDLE && state.total > 0) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { state.fraction.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (!isRunning && state.failed > 0) {
                state.failures.lastOrNull()?.error?.message?.let { message ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(2.dp))
                TextButton(onClick = onRetryFailed) {
                    Text(stringResource(R.string.thread_download_retry_failed, state.failed))
                }
            }

            if (!isRunning && state.skippedItems.isNotEmpty()) {
                val lastSkipped = state.skippedItems.last()
                Spacer(Modifier.height(4.dp))
                val reason = lastSkipped.reason
                Text(
                    text = if (reason.isNullOrBlank()) {
                        stringResource(
                            R.string.thread_download_skipped_detail_no_reason,
                            lastSkipped.request.fileName,
                        )
                    } else {
                        stringResource(
                            R.string.thread_download_skipped_detail,
                            lastSkipped.request.fileName,
                            reason,
                        )
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun batchStatusText(state: BatchDownloadState): String? {
    val skippedSuffix = if (state.skipped > 0) {
        stringResource(R.string.thread_download_skipped_suffix, state.skipped)
    } else {
        ""
    }
    return when (state.status) {
        BatchDownloadStatus.IDLE -> null

        BatchDownloadStatus.RUNNING -> {
            val currentFile = state.currentRequest?.fileName
            val base = if (currentFile != null) {
                stringResource(
                    R.string.thread_download_all_progress_file,
                    state.processed,
                    state.total,
                    currentFile,
                )
            } else {
                stringResource(
                    R.string.thread_download_all_progress,
                    state.processed,
                    state.total,
                )
            }
            base + skippedSuffix
        }

        BatchDownloadStatus.COMPLETED -> {
            val base = if (state.failed > 0) {
                stringResource(
                    R.string.thread_download_all_complete_failures,
                    state.completed,
                    state.failed,
                )
            } else {
                stringResource(R.string.thread_download_all_complete, state.completed)
            }
            base + skippedSuffix
        }

        BatchDownloadStatus.CANCELLED -> {
            stringResource(R.string.thread_download_all_cancelled, state.completed) + skippedSuffix
        }
    }
}
