package com.dmonlab.channeler.ui.thread

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import com.dmonlab.channeler.data.archive.ArchivedThreadStatus

/**
 * Watch/unwatch + on-demand sync bar shown at the top of Thread Detail.
 *
 * Watching saves the loaded raw snapshot into Room without an extra network request;
 * "Sync now" goes through the shared rate-limited thread repository.
 */
@Composable
fun ThreadArchiveBar(
    isWatched: Boolean,
    status: ArchivedThreadStatus?,
    isSyncing: Boolean,
    onToggleWatch: () -> Unit,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val statusLabel = when (status) {
                    ArchivedThreadStatus.ACTIVE -> stringResource(R.string.archives_status_active)
                    ArchivedThreadStatus.ARCHIVED_404 -> stringResource(R.string.archives_status_archived_404)
                    ArchivedThreadStatus.PAUSED -> stringResource(R.string.archives_status_paused)
                    null -> null
                }
                val title = if (isWatched && statusLabel != null) {
                    stringResource(R.string.thread_archive_watching, statusLabel)
                } else {
                    stringResource(R.string.thread_archive_not_watched)
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isWatched) {
                TextButton(
                    onClick = onToggleWatch,
                    enabled = !isSyncing,
                ) {
                    Text(stringResource(R.string.thread_archive_unwatch))
                }
                FilledTonalButton(
                    onClick = onSyncNow,
                    enabled = !isSyncing,
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(
                            if (isSyncing) R.string.archives_syncing else R.string.thread_archive_sync_now,
                        ),
                    )
                }
            } else {
                FilledTonalButton(
                    onClick = onToggleWatch,
                    enabled = !isSyncing,
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(stringResource(R.string.thread_archive_watch))
                }
            }
        }
    }
}
