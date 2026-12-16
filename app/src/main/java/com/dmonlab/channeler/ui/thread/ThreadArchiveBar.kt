package com.dmonlab.channeler.ui.thread

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.archive.ArchivedThreadStatus
import com.dmonlab.channeler.ui.theme.ExpressiveShapes

private val ActionPillHeight = 32.dp

/**
 * Compact watch/unwatch + on-demand sync pill shown at the top of Thread Detail.
 *
 * Watching saves the loaded raw snapshot into Room without an extra network request;
 * tapping the pill while watched syncs through the shared rate-limited thread repository,
 * and the trailing close glyph unwatches. Sized as a small pill so it sits inline with
 * the download pill.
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
    val containerColor = when {
        !isWatched -> scheme.surfaceContainerHigh
        status == ArchivedThreadStatus.ARCHIVED_404 -> scheme.errorContainer
        status == ArchivedThreadStatus.PAUSED -> scheme.secondaryContainer
        else -> scheme.primaryContainer
    }
    val contentColor = when {
        !isWatched -> scheme.onSurface
        status == ArchivedThreadStatus.ARCHIVED_404 -> scheme.onErrorContainer
        status == ArchivedThreadStatus.PAUSED -> scheme.onSecondaryContainer
        else -> scheme.onPrimaryContainer
    }
    val borderColor = when {
        !isWatched -> scheme.outlineVariant
        status == ArchivedThreadStatus.ARCHIVED_404 -> scheme.error
        status == ArchivedThreadStatus.PAUSED -> scheme.secondary
        else -> scheme.primary
    }

    Surface(
        modifier = modifier,
        shape = ExpressiveShapes.pill,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
    ) {
        if (isWatched) {
            Row(
                modifier = Modifier.height(ActionPillHeight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(ExpressiveShapes.pill)
                        .clickable(
                            enabled = !isSyncing,
                            role = Role.Button,
                            onClick = onSyncNow,
                        )
                        .padding(start = 12.dp, end = 6.dp)
                        .height(ActionPillHeight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = contentColor,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.thread_archive_sync_now),
                            modifier = Modifier.size(15.dp),
                            tint = contentColor,
                        )
                    }
                    Text(
                        text = statusLabel
                            ?: stringResource(R.string.thread_archive_watching_short),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(ExpressiveShapes.pill)
                        .clickable(
                            enabled = !isSyncing,
                            role = Role.Button,
                            onClick = onToggleWatch,
                        )
                        .padding(horizontal = 8.dp)
                        .height(ActionPillHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.thread_archive_unwatch),
                        modifier = Modifier.size(15.dp),
                        tint = contentColor,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .clip(ExpressiveShapes.pill)
                    .clickable(
                        enabled = !isSyncing,
                        role = Role.Button,
                        onClick = onToggleWatch,
                    )
                    .padding(horizontal = 12.dp)
                    .height(ActionPillHeight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = contentColor,
                    )
                }
                Text(
                    text = stringResource(R.string.thread_archive_watch),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}
