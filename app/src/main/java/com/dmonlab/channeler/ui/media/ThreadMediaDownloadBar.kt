package com.dmonlab.channeler.ui.media

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.media.BatchDownloadState
import com.dmonlab.channeler.data.media.BatchDownloadStatus
import com.dmonlab.channeler.ui.theme.ExpressiveShapes

private val ActionPillHeight = 32.dp

/**
 * Compact "Download all media in thread" pill with live batch progress, cancel and
 * retry-failed actions. Shown inline with the watch/archive pill at the top of a thread.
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
    val hasFailures = !isRunning && state.failed > 0
    val scheme = MaterialTheme.colorScheme

    val containerColor = when {
        isRunning -> scheme.secondaryContainer
        hasFailures -> scheme.errorContainer
        else -> scheme.surfaceContainerHigh
    }
    val contentColor = when {
        isRunning -> scheme.onSecondaryContainer
        hasFailures -> scheme.onErrorContainer
        else -> scheme.onSurface
    }
    val borderColor = when {
        isRunning -> scheme.secondary
        hasFailures -> scheme.error
        else -> scheme.outlineVariant
    }
    val label = when {
        isRunning -> stringResource(
            R.string.thread_download_all_progress,
            state.processed,
            state.total,
        )

        hasFailures -> stringResource(R.string.thread_download_retry_failed, state.failed)

        state.status == BatchDownloadStatus.COMPLETED ->
            stringResource(R.string.thread_download_all_complete, state.completed)

        state.status == BatchDownloadStatus.CANCELLED ->
            stringResource(R.string.thread_download_all_cancelled, state.completed)

        else -> stringResource(R.string.thread_download_all, mediaCount)
    }
    val onClick = when {
        isRunning -> onCancel
        hasFailures -> onRetryFailed
        else -> onDownloadAll
    }

    Surface(
        modifier = modifier,
        shape = ExpressiveShapes.pill,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .clip(ExpressiveShapes.pill)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 12.dp)
                .height(ActionPillHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            when {
                isRunning -> CircularProgressIndicator(
                    progress = { state.fraction.coerceIn(0f, 1f) },
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = contentColor,
                )

                hasFailures -> Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = contentColor,
                )

                else -> Icon(
                    imageVector = MediaIcons.Download,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = contentColor,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isRunning) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.thread_download_cancel),
                    modifier = Modifier.size(14.dp),
                    tint = contentColor,
                )
            }
        }
    }
}
