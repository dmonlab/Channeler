package com.dmonlab.channeler.ui.archives

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.archive.ArchivedThread
import com.dmonlab.channeler.data.archive.ArchivedThreadStatus
import com.dmonlab.channeler.data.settings.CardLayout
import com.dmonlab.channeler.ui.components.BadgeChip
import com.dmonlab.channeler.ui.components.ChannelerMonogramTile
import com.dmonlab.channeler.ui.components.EmptyState
import com.dmonlab.channeler.ui.components.ArchivedThreadSkeletonCard
import com.dmonlab.channeler.ui.components.ExpressiveAlertDialog
import com.dmonlab.channeler.ui.components.ExpressiveSnackbar
import com.dmonlab.channeler.ui.components.ExpressiveSwitch
import com.dmonlab.channeler.ui.components.PillSegmentedSelector
import com.dmonlab.channeler.ui.navigation.LocalShellChromeInsets
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.FrostedSurface
import com.dmonlab.channeler.ui.theme.LocalAppSettings
import com.dmonlab.channeler.ui.theme.LocalAppTextStyles
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs

private val SyncIntervalOptions = listOf(15, 30, 60, 120, 240)

@Composable
fun ArchivesRoute(
    onThreadClick: (boardCode: String, threadId: Long) -> Unit,
    modifier: Modifier = Modifier,
    contentTopInset: Dp? = null,
    viewModel: ArchivesViewModel = viewModel(factory = ArchivesViewModel.factory()),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ArchivesScreen(
        uiState = uiState,
        onThreadClick = onThreadClick,
        onSyncThread = viewModel::syncNow,
        onSyncAll = viewModel::syncAllNow,
        onTogglePaused = viewModel::togglePaused,
        onDeleteRequest = viewModel::requestDelete,
        onDeleteConfirm = viewModel::confirmDelete,
        onDeleteDismiss = viewModel::dismissDelete,
        onMessageShown = viewModel::onMessageShown,
        onRetry = viewModel::retry,
        onWifiOnlyChange = viewModel::setWifiOnly,
        onSyncIntervalChange = viewModel::setSyncInterval,
        modifier = modifier,
        contentTopInset = contentTopInset,
    )
}

@Composable
fun ArchivesScreen(
    uiState: ArchivesUiState,
    onThreadClick: (boardCode: String, threadId: Long) -> Unit,
    onSyncThread: (ArchivedThread) -> Unit,
    onSyncAll: () -> Unit,
    onTogglePaused: (ArchivedThread) -> Unit,
    onDeleteRequest: (ArchivedThread) -> Unit,
    onDeleteConfirm: () -> Unit,
    onDeleteDismiss: () -> Unit,
    onMessageShown: () -> Unit,
    onRetry: () -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onSyncIntervalChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    contentTopInset: Dp? = null,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val chrome = LocalShellChromeInsets.current
    val topInset = contentTopInset ?: chrome.top
    val messageText = uiState.message?.let { message ->
        resources.getString(message.messageRes, *message.formatArgs.toTypedArray())
    }
    LaunchedEffect(uiState.message) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            onMessageShown()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            uiState.isLoading -> {
                val cardLayout = LocalAppSettings.current.cardLayout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = topInset + 8.dp,
                            bottom = chrome.bottom,
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    repeat(4) {
                        ArchivedThreadSkeletonCard(layout = cardLayout)
                    }
                }
            }

            uiState.error != null -> EmptyState(
                icon = Icons.Filled.Warning,
                title = stringResource(R.string.archives_error_title),
                message = stringResource(R.string.archives_error_message, uiState.error),
                actionLabel = stringResource(R.string.action_retry),
                onAction = onRetry,
                modifier = Modifier.padding(top = topInset, bottom = chrome.bottom),
            )

            uiState.isEmpty -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topInset, bottom = chrome.bottom),
            ) {
                ArchivesHeader(
                    uiState = uiState,
                    onSyncAll = onSyncAll,
                    onWifiOnlyChange = onWifiOnlyChange,
                    onSyncIntervalChange = onSyncIntervalChange,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
                EmptyState(
                    icon = Icons.Filled.DateRange,
                    title = stringResource(R.string.archives_empty_title),
                    message = stringResource(R.string.archives_empty_message),
                )
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = topInset + 4.dp,
                    bottom = chrome.scrollContentBottomPadding(24.dp),
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "archives_header", contentType = "archives_header") {
                    ArchivesHeader(
                        uiState = uiState,
                        onSyncAll = onSyncAll,
                        onWifiOnlyChange = onWifiOnlyChange,
                        onSyncIntervalChange = onSyncIntervalChange,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
                items(
                    items = uiState.threads,
                    key = { thread -> thread.threadKey },
                    contentType = { "archived_thread" },
                ) { thread ->
                    ArchivedThreadCard(
                        thread = thread,
                        isSyncing = uiState.isSyncing(thread),
                        actionsEnabled = !uiState.isSyncingAny,
                        onOpen = { onThreadClick(thread.boardCode, thread.threadId) },
                        onSyncNow = { onSyncThread(thread) },
                        onTogglePaused = { onTogglePaused(thread) },
                        onDelete = { onDeleteRequest(thread) },
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = chrome.scrollContentBottomPadding(8.dp)),
        ) { data ->
            ExpressiveSnackbar(data = data)
        }

        uiState.pendingDelete?.let { thread ->
            ExpressiveAlertDialog(
                onDismissRequest = onDeleteDismiss,
                title = { Text(stringResource(R.string.archives_delete_title)) },
                text = {
                    Text(
                        stringResource(
                            R.string.archives_delete_message,
                            thread.boardCode,
                            thread.threadId,
                        ),
                    )
                },
                confirmButton = {
                    TextButton(onClick = onDeleteConfirm) {
                        Text(
                            text = stringResource(R.string.archives_action_delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDeleteDismiss) {
                        Text(stringResource(R.string.archives_action_cancel))
                    }
                },
            )
        }
    }
}

@Composable
private fun ArchivesHeader(
    uiState: ArchivesUiState,
    onSyncAll: () -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onSyncIntervalChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val styles = LocalAppTextStyles.current
    var settingsExpanded by rememberSaveable { mutableStateOf(false) }
    val intervalLabel = syncIntervalCompactLabel(uiState.syncIntervalMinutes)
    val networkLabel = stringResource(
        if (uiState.wifiOnly) R.string.archives_wifi_only else R.string.archives_any_network,
    )
    FrostedSurface(
        modifier = modifier.fillMaxWidth(),
        shape = ExpressiveShapes.card,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            R.string.archives_summary,
                            uiState.activeCount,
                            uiState.threads.size,
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            R.string.archives_settings_compact,
                            networkLabel,
                            intervalLabel,
                        ),
                        style = styles.metadata,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                FilledTonalButton(
                    onClick = onSyncAll,
                    enabled = !uiState.isSyncingAny && uiState.threads.isNotEmpty(),
                    shape = ExpressiveShapes.pill,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    if (uiState.isSyncingAll) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (uiState.isSyncingAll) {
                                R.string.archives_syncing
                            } else {
                                R.string.archives_sync_all
                            },
                        ),
                        maxLines = 1,
                    )
                }
                IconButton(
                    onClick = { settingsExpanded = !settingsExpanded },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = if (settingsExpanded) {
                            Icons.Filled.KeyboardArrowUp
                        } else {
                            Icons.Filled.KeyboardArrowDown
                        },
                        contentDescription = stringResource(R.string.archives_sync_settings_toggle),
                    )
                }
            }

            if (settingsExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ExpressiveSwitch(
                        checked = uiState.wifiOnly,
                        onCheckedChange = onWifiOnlyChange,
                    )
                    Text(
                        text = stringResource(R.string.archives_wifi_only),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }

                Text(
                    text = stringResource(R.string.archives_sync_interval_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PillSegmentedSelector(
                    options = SyncIntervalOptions,
                    selected = uiState.syncIntervalMinutes,
                    label = { minutes -> syncIntervalCompactLabel(minutes) },
                    onSelect = onSyncIntervalChange,
                )
            }

            if (uiState.isSyncingAll) {
                val progress = uiState.syncProgress
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                if (uiState.syncProgressTotal > 0) {
                    Text(
                        text = stringResource(
                            R.string.archives_sync_all_progress,
                            uiState.syncProgressCompleted,
                            uiState.syncProgressTotal,
                        ),
                        style = styles.metadata,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun syncIntervalCompactLabel(minutes: Int): String =
    if (minutes >= 60 && minutes % 60 == 0) {
        stringResource(R.string.archives_sync_interval_hours_compact, minutes / 60)
    } else {
        stringResource(R.string.archives_sync_interval_minutes_compact, minutes)
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArchivedThreadCard(
    thread: ArchivedThread,
    isSyncing: Boolean,
    actionsEnabled: Boolean,
    onOpen: () -> Unit,
    onSyncNow: () -> Unit,
    onTogglePaused: () -> Unit,
    onDelete: () -> Unit,
) {
    val motion = LocalMotionSpecs.current
    val scheme = MaterialTheme.colorScheme
    val cardLayout = LocalAppSettings.current.cardLayout
    val compact = cardLayout == CardLayout.COMPACT
    val list = cardLayout == CardLayout.LIST
    val shape = ExpressiveShapes.card
    val containerColor by animateColorAsState(
        targetValue = if (isSyncing) scheme.surfaceContainer else scheme.surfaceContainerLow,
        animationSpec = motion.smooth(),
        label = "archivedCardContainer",
    )
    var menuExpanded by remember { mutableStateOf(false) }
    ExpressiveCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onOpen),
        shape = shape,
        containerColor = containerColor,
        accentBorder = false,
        contentPadding = if (list) PaddingValues(0.dp) else PaddingValues(if (compact) 10.dp else 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            if (list) {
                ChannelerMonogramTile(
                    monogram = "/${thread.boardCode}/",
                    slot = null,
                    size = 44.dp,
                    modifier = Modifier.padding(start = 12.dp, top = 12.dp),
                )
            }
            ArchivedThreadContent(
                thread = thread,
                isSyncing = isSyncing,
                actionsEnabled = actionsEnabled,
                compact = compact,
                list = list,
                menuExpanded = menuExpanded,
                onMenuExpandedChange = { menuExpanded = it },
                onSyncNow = onSyncNow,
                onTogglePaused = onTogglePaused,
                onDelete = onDelete,
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (list) {
                            Modifier.padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                        } else {
                            Modifier
                        },
                    ),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArchivedThreadContent(
    thread: ArchivedThread,
    isSyncing: Boolean,
    actionsEnabled: Boolean,
    compact: Boolean,
    list: Boolean,
    menuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onTogglePaused: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val styles = LocalAppTextStyles.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else if (list) 4.dp else 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (!list) {
                    BadgeChip(
                        text = "/${thread.boardCode}/",
                        containerColor = scheme.primaryContainer,
                        contentColor = scheme.onPrimaryContainer,
                        textStyle = styles.metadataStrong,
                    )
                }
                BadgeChip(
                    text = stringResource(R.string.thread_post_number, thread.threadId),
                    containerColor = scheme.surfaceContainerHigh,
                    contentColor = scheme.onSurfaceVariant,
                    textStyle = styles.postNumber,
                )
                StatusBadge(status = thread.status)
            }
            Box {
                IconButton(
                    onClick = { onMenuExpandedChange(true) },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = stringResource(R.string.archives_card_menu),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { onMenuExpandedChange(false) },
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (isSyncing) R.string.archives_syncing
                                    else R.string.archives_sync_now,
                                ),
                            )
                        },
                        enabled = actionsEnabled && !isSyncing,
                        onClick = {
                            onMenuExpandedChange(false)
                            onSyncNow()
                        },
                    )
                    if (thread.status != ArchivedThreadStatus.ARCHIVED_404) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(
                                        if (thread.status == ArchivedThreadStatus.PAUSED) {
                                            R.string.archives_resume
                                        } else {
                                            R.string.archives_pause
                                        },
                                    ),
                                )
                            },
                            enabled = actionsEnabled,
                            onClick = {
                                onMenuExpandedChange(false)
                                onTogglePaused()
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.archives_delete),
                                color = scheme.error,
                            )
                        },
                        onClick = {
                            onMenuExpandedChange(false)
                            onDelete()
                        },
                    )
                }
            }
        }
        val subject = thread.subject ?: stringResource(R.string.archives_no_subject)
        Text(
            text = subject,
            style = MaterialTheme.typography.titleSmall,
            color = scheme.onSurface,
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (thread.excerpt.isNotBlank()) {
            Text(
                text = thread.excerpt,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = if (compact || list) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (thread.newPostCount > 0) {
            BadgeChip(
                text = stringResource(R.string.archives_new_posts, thread.newPostCount),
                containerColor = scheme.tertiaryContainer,
                contentColor = scheme.onTertiaryContainer,
                textStyle = styles.numeric,
            )
        }

        val lastSync = if (thread.lastActivityMillis > 0L) {
            stringResource(
                R.string.archives_last_sync,
                com.dmonlab.channeler.ui.components.formatDateTime(thread.lastActivityMillis),
            )
        } else {
            stringResource(R.string.archives_never_synced)
        }
        val counts = if (thread.savedMediaCount > 0) {
            stringResource(
                R.string.archives_counts_saved,
                thread.postCount,
                thread.mediaCount,
                thread.savedMediaCount,
            )
        } else {
            stringResource(
                R.string.archives_counts,
                thread.postCount,
                thread.mediaCount,
            )
        }
        Text(
            text = "$lastSync · $counts",
            style = styles.metadata,
            color = scheme.onSurfaceVariant,
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis,
        )

        if (isSyncing) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
            )
        }
    }
}

@Composable
private fun StatusBadge(status: ArchivedThreadStatus) {
    val scheme = MaterialTheme.colorScheme
    val (textRes, container, content) = when (status) {
        ArchivedThreadStatus.ACTIVE -> Triple(
            R.string.archives_status_active,
            scheme.primaryContainer,
            scheme.onPrimaryContainer,
        )

        ArchivedThreadStatus.ARCHIVED_404 -> Triple(
            R.string.archives_status_archived_404,
            scheme.tertiaryContainer,
            scheme.onTertiaryContainer,
        )

        ArchivedThreadStatus.PAUSED -> Triple(
            R.string.archives_status_paused,
            scheme.secondaryContainer,
            scheme.onSecondaryContainer,
        )
    }
    BadgeChip(
        text = stringResource(textRes),
        containerColor = container,
        contentColor = content,
    )
}
