package com.dmonlab.channeler.ui.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppTextStyles

/**
 * Compact "Download all media in thread" action with live batch progress, cancel and
 * retry-failed controls. Shown at the top of the thread list whenever the thread has at
 * least one attachment. Actions are compact pills/round buttons to minimise footprint.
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
    val scheme = MaterialTheme.colorScheme
    val styles = LocalAppTextStyles.current

    ExpressiveCard(
        modifier = modifier.fillMaxWidth(),
        shape = ExpressiveShapes.card,
        containerColor = scheme.surfaceContainerLow,
        borderColor = scheme.outlineVariant.copy(alpha = 0.45f),
        accentBorder = isRunning,
        accentIntensity = 0.75f,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.thread_media_summary, mediaCount),
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (statusText != null) {
                        Text(
                            text = statusText,
                            style = styles.metadata,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (isRunning) {
                    FilledTonalIconButton(
                        onClick = onCancel,
                        shape = ExpressiveShapes.pill,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.thread_download_cancel),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = onDownloadAll,
                        shape = ExpressiveShapes.pill,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = MediaIcons.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.thread_download_all, mediaCount),
                            maxLines = 1,
                        )
                    }
                }
            }

            if (state.status != BatchDownloadStatus.IDLE && state.total > 0) {
                LinearProgressIndicator(
                    progress = { state.fraction.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (!isRunning && state.failed > 0) {
                state.failures.lastOrNull()?.error?.message?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onRetryFailed,
                        shape = ExpressiveShapes.pill,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.thread_download_retry_failed, state.failed),
                            maxLines = 1,
                        )
                    }
                }
            }

            if (!isRunning && state.skippedItems.isNotEmpty()) {
                val lastSkipped = state.skippedItems.last()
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
                    style = styles.metadata,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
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
