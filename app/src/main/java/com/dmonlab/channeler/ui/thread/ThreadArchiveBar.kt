package com.dmonlab.channeler.ui.thread

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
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
import com.dmonlab.channeler.data.archive.ArchivedThreadStatus
import com.dmonlab.channeler.ui.components.BadgeChip
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes

/**
 * Compact watch/unwatch + on-demand sync bar shown at the top of Thread Detail.
 *
 * Watching saves the loaded raw snapshot into Room without an extra network request;
 * "Sync now" goes through the shared rate-limited thread repository. The actions are
 * compact pills/round icon buttons so the bar takes minimal vertical space.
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
    val scheme = MaterialTheme.colorScheme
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

    ExpressiveCard(
        modifier = modifier.fillMaxWidth(),
        shape = ExpressiveShapes.card,
        containerColor = if (isWatched) scheme.surfaceContainer else scheme.surfaceContainerLow,
        borderColor = scheme.outlineVariant.copy(alpha = 0.45f),
        accentBorder = isWatched,
        accentIntensity = 0.7f,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (isWatched && status != null) {
                val (badgeContainer, badgeContent) = when (status) {
                    ArchivedThreadStatus.ACTIVE -> scheme.primaryContainer to scheme.onPrimaryContainer
                    ArchivedThreadStatus.ARCHIVED_404 -> scheme.errorContainer to scheme.onErrorContainer
                    ArchivedThreadStatus.PAUSED -> scheme.secondaryContainer to scheme.onSecondaryContainer
                }
                BadgeChip(
                    text = statusLabel.orEmpty(),
                    containerColor = badgeContainer,
                    contentColor = badgeContent,
                )
            }
            if (isWatched) {
                FilledTonalIconButton(
                    onClick = onSyncNow,
                    enabled = !isSyncing,
                    shape = ExpressiveShapes.pill,
                    modifier = Modifier.size(40.dp),
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.thread_archive_sync_now),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                TextButton(
                    onClick = onToggleWatch,
                    enabled = !isSyncing,
                    shape = ExpressiveShapes.pill,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.thread_archive_unwatch),
                        maxLines = 1,
                    )
                }
            } else {
                FilledTonalButton(
                    onClick = onToggleWatch,
                    enabled = !isSyncing,
                    shape = ExpressiveShapes.pill,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = stringResource(R.string.thread_archive_watch),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
