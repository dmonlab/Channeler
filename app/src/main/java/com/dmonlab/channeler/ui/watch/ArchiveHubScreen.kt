package com.dmonlab.channeler.ui.watch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.watch.InboxItem
import com.dmonlab.channeler.data.settings.CardLayout
import com.dmonlab.channeler.data.watch.InboxItemKind
import com.dmonlab.channeler.data.watch.WatchMode
import com.dmonlab.channeler.data.watch.WatchSource
import com.dmonlab.channeler.data.watch.WatchStatus
import com.dmonlab.channeler.data.watch.WatchedThread
import com.dmonlab.channeler.ui.archives.ArchivesRoute
import com.dmonlab.channeler.ui.components.ChannelerFilterChip
import com.dmonlab.channeler.ui.components.ChannelerMonogramTile
import com.dmonlab.channeler.ui.components.EmptyState
import com.dmonlab.channeler.ui.components.SignaturePill
import com.dmonlab.channeler.ui.components.SignaturePillStyle
import com.dmonlab.channeler.ui.components.TonalTextField
import com.dmonlab.channeler.ui.components.ExpressiveActionMenuContent
import com.dmonlab.channeler.ui.components.ExpressiveAlertDialog
import com.dmonlab.channeler.ui.components.ExpressiveDropdownSelector
import com.dmonlab.channeler.ui.components.ExpressiveFilterChip
import com.dmonlab.channeler.ui.components.ExpressiveMenuAction
import com.dmonlab.channeler.ui.components.ExpressiveSnackbar
import com.dmonlab.channeler.ui.components.ExpressiveSwitch
import com.dmonlab.channeler.ui.components.WatcherThreadSkeletonCard
import com.dmonlab.channeler.ui.components.formatDateTime
import com.dmonlab.channeler.ui.components.formatIntervalLabel
import com.dmonlab.channeler.ui.navigation.LocalShellChromeInsets
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppSettings

private val WatchIntervalOptions = listOf(15, 30, 60, 120, 240)

@Composable
fun ArchiveHubRoute(
    onThreadClick: (boardCode: String, threadId: Long) -> Unit,
    onOpenArchivedThread: (boardCode: String, threadId: Long) -> Unit,
    onOpenLivePost: (boardCode: String, threadId: Long, postId: Long) -> Unit,
    modifier: Modifier = Modifier,
    watcherViewModel: WatcherViewModel = viewModel(factory = WatcherViewModel.factory()),
) {
    val uiState by watcherViewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    val chrome = LocalShellChromeInsets.current
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.message) {
        val message = uiState.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            watcherViewModel.onMessageShown()
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = chrome.top + 8.dp, start = 16.dp, end = 16.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChannelerFilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = stringResource(R.string.archive_tab_archives),
                )
                ChannelerFilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = stringResource(R.string.archive_tab_watcher),
                )
                val unread = uiState.unreadCount
                ChannelerFilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    label = if (unread > 0) {
                        stringResource(R.string.archive_tab_inbox) + " ($unread)"
                    } else {
                        stringResource(R.string.archive_tab_inbox)
                    },
                )
            }
            when (selectedTab) {
                0 -> ArchivesRoute(
                    onThreadClick = onOpenArchivedThread,
                    modifier = Modifier.weight(1f),
                    contentTopInset = 0.dp,
                )

                1 -> WatcherTab(
                    uiState = uiState,
                    onAdd = watcherViewModel::openAddDialog,
                    onCheckNow = watcherViewModel::checkNow,
                    onCheckAll = watcherViewModel::checkAll,
                    onSetMode = watcherViewModel::setMode,
                    onSetNotifications = watcherViewModel::setNotifications,
                    onSetInterval = watcherViewModel::setInterval,
                    onTogglePaused = watcherViewModel::togglePaused,
                    onRemove = watcherViewModel::remove,
                    onOpenThread = { thread ->
                        onThreadClick(thread.boardCode, thread.threadId)
                    },
                    modifier = Modifier.weight(1f),
                )

                else -> InboxTab(
                    uiState = uiState,
                    onOpen = { item ->
                        watcherViewModel.markRead(item)
                        onOpenLivePost(item.boardCode, item.threadId, item.postId)
                    },
                    onMarkAllRead = watcherViewModel::markAllRead,
                    onClearRead = watcherViewModel::clearRead,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
        ) { data -> ExpressiveSnackbar(data = data) }
    }
    if (uiState.isAddDialogOpen) {
        AddWatchSheet(
            isAdding = uiState.isAdding,
            onDismiss = watcherViewModel::closeAddDialog,
            onAdd = watcherViewModel::addManual,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WatcherTab(
    uiState: WatcherUiState,
    onAdd: () -> Unit,
    onCheckNow: (WatchedThread) -> Unit,
    onCheckAll: () -> Unit,
    onSetMode: (WatchedThread, WatchMode) -> Unit,
    onSetNotifications: (WatchedThread, Boolean) -> Unit,
    onSetInterval: (WatchedThread, Int) -> Unit,
    onTogglePaused: (WatchedThread) -> Unit,
    onRemove: (WatchedThread) -> Unit,
    onOpenThread: (WatchedThread) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.isLoading) {
        val cardLayout = LocalAppSettings.current.cardLayout
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(4) {
                WatcherThreadSkeletonCard(layout = cardLayout)
            }
        }
        return
    }
    Column(modifier = modifier.fillMaxSize()) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SignaturePill(
                text = stringResource(R.string.watcher_add),
                onClick = onAdd,
                style = SignaturePillStyle.TONAL,
            )
            SignaturePill(
                text = if (uiState.isCheckingAll) {
                    stringResource(R.string.watcher_syncing)
                } else {
                    stringResource(R.string.watcher_check_all)
                },
                onClick = onCheckAll,
                enabled = !uiState.isCheckingAll && uiState.threads.any { !it.isEnded },
                style = SignaturePillStyle.TONAL,
            )
        }
        if (uiState.threads.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Notifications,
                title = stringResource(R.string.watcher_empty_title),
                message = stringResource(R.string.watcher_empty_message),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(uiState.threads, key = { it.key }) { thread ->
                    WatchedThreadCard(
                        thread = thread,
                        isChecking = thread.key in uiState.checkingKeys,
                        onOpen = { onOpenThread(thread) },
                        onCheckNow = { onCheckNow(thread) },
                        onSetMode = { onSetMode(thread, it) },
                        onSetNotifications = { onSetNotifications(thread, it) },
                        onSetInterval = { onSetInterval(thread, it) },
                        onTogglePaused = { onTogglePaused(thread) },
                        onRemove = { onRemove(thread) },
                    )
                }
            }
        }
    }
}

@Composable
private fun WatchedThreadCard(
    thread: WatchedThread,
    isChecking: Boolean,
    onOpen: () -> Unit,
    onCheckNow: () -> Unit,
    onSetMode: (WatchMode) -> Unit,
    onSetNotifications: (Boolean) -> Unit,
    onSetInterval: (Int) -> Unit,
    onTogglePaused: () -> Unit,
    onRemove: () -> Unit,
) {
    var optionsMenu by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    val cardLayout = LocalAppSettings.current.cardLayout
    val compact = cardLayout == CardLayout.COMPACT
    val list = cardLayout == CardLayout.LIST
    val menuActions = listOfNotNull(
        ExpressiveMenuAction(
            label = stringResource(
                if (isChecking) R.string.watcher_syncing else R.string.watcher_check_now,
            ),
            onClick = onCheckNow,
            enabled = !isChecking && !thread.isEnded,
        ),
        if (!thread.isEnded) {
            ExpressiveMenuAction(
                label = stringResource(
                    if (thread.isPaused) R.string.watcher_resume else R.string.watcher_pause,
                ),
                onClick = onTogglePaused,
            )
        } else {
            null
        },
        ExpressiveMenuAction(
            label = stringResource(R.string.watcher_settings_title),
            onClick = { settingsOpen = true },
        ),
        ExpressiveMenuAction(
            label = stringResource(R.string.watcher_remove),
            onClick = onRemove,
        ),
    )
    ExpressiveCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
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
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(
                        if (list) {
                            PaddingValues(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                        } else {
                            PaddingValues(if (compact) 10.dp else 14.dp)
                        },
                    ),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = watcherDisplayTitle(thread),
                        style = if (compact) {
                            MaterialTheme.typography.titleSmall
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        fontWeight = FontWeight.SemiBold,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box {
                        IconButton(
                            onClick = { optionsMenu = true },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = stringResource(R.string.watcher_options),
                            )
                        }
                        DropdownMenuPopup(
                            expanded = optionsMenu,
                            onDismissRequest = { optionsMenu = false },
                        ) {
                            ExpressiveActionMenuContent(
                                actions = menuActions,
                                onDismiss = { optionsMenu = false },
                            )
                        }
                    }
                }
                val boardPrefix = if (list) "" else "/${thread.boardCode}/ · "
                Text(
                    text = boardPrefix + "#${thread.threadId} · " +
                        "${stringResource(watchSourceLabel(thread.source))} · " +
                        stringResource(watchStatusLabel(thread.status)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOf(
                        stringResource(watchModeLabel(thread.mode)),
                        stringResource(R.string.watcher_interval_value, thread.intervalMinutes),
                        stringResource(
                            if (thread.notificationsEnabled) {
                                R.string.watcher_notifications_on
                            } else {
                                R.string.watcher_notifications_off
                            },
                        ),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (thread.lastError != null) {
                    Text(
                        thread.lastError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else if (thread.baselinePending) {
                    Text(
                        stringResource(R.string.watcher_baseline_pending),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else if (thread.lastCheckedAtMillis > 0L) {
                    Text(
                        stringResource(
                            R.string.watcher_last_checked,
                            formatDateTime(thread.lastCheckedAtMillis),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
    if (settingsOpen) {
        WatcherSettingsDialog(
            thread = thread,
            onDismiss = { settingsOpen = false },
            onApply = { mode, interval, notifications ->
                onSetMode(mode)
                onSetInterval(interval)
                onSetNotifications(notifications)
                settingsOpen = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WatcherSettingsDialog(
    thread: WatchedThread,
    onDismiss: () -> Unit,
    onApply: (WatchMode, Int, Boolean) -> Unit,
) {
    var mode by remember(thread.key) { mutableStateOf(thread.mode) }
    var interval by remember(thread.key) { mutableStateOf(thread.intervalMinutes) }
    var notifications by remember(thread.key) { mutableStateOf(thread.notificationsEnabled) }
    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.watcher_settings_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.watcher_mode_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    WatchMode.entries.forEach { option ->
                        ExpressiveFilterChip(
                            selected = mode == option,
                            onClick = { mode = option },
                            label = { Text(stringResource(watchModeLabel(option))) },
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.watcher_interval_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                ExpressiveDropdownSelector(
                    selected = interval,
                    options = WatchIntervalOptions,
                    label = { option -> formatIntervalLabel(option) },
                    onSelect = { interval = it },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.watcher_notifications),
                        modifier = Modifier.weight(1f),
                    )
                    ExpressiveSwitch(
                        checked = notifications,
                        onCheckedChange = { notifications = it },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(mode, interval, notifications) }) {
                Text(stringResource(R.string.settings_done))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.composer_cancel))
            }
        },
    )
}

@Composable
private fun InboxTab(
    uiState: WatcherUiState,
    onOpen: (InboxItem) -> Unit,
    onMarkAllRead: () -> Unit,
    onClearRead: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.isLoading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    Column(modifier = modifier.fillMaxSize()) {
        if (uiState.inbox.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                TextButton(onClick = onMarkAllRead) {
                    Text(stringResource(R.string.inbox_mark_all_read))
                }
                TextButton(onClick = onClearRead) {
                    Text(stringResource(R.string.inbox_clear_read))
                }
            }
        }
        if (uiState.inbox.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Email,
                title = stringResource(R.string.inbox_empty_title),
                message = stringResource(R.string.inbox_empty_message),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (uiState.yourPosts.isNotEmpty()) {
                    item(key = "inbox_your_posts_header") {
                        SectionLabel(stringResource(R.string.inbox_your_posts))
                    }
                    items(uiState.yourPosts, key = { "own-${it.id}" }) { item ->
                        InboxRow(item, onOpen = { onOpen(item) })
                    }
                }
                if (uiState.watchUpdates.isNotEmpty()) {
                    item(key = "inbox_watch_header") {
                        SectionLabel(stringResource(R.string.inbox_watch_updates))
                    }
                    items(uiState.watchUpdates, key = { "watch-${it.id}" }) { item ->
                        InboxRow(item, onOpen = { onOpen(item) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
    )
}

@Composable
private fun InboxRow(item: InboxItem, onOpen: () -> Unit) {
    ExpressiveCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (item.isRead) item.title else "● ${item.title}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (item.isRead) FontWeight.Normal else FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (item.excerpt.isNotBlank()) {
                Text(
                    item.excerpt,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "/${item.boardCode}/ #${item.postId} · ${formatDateTime(item.createdAtMillis)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddWatchSheet(
    isAdding: Boolean,
    onDismiss: () -> Unit,
    onAdd: (String, WatchMode, Int, Boolean) -> Unit,
) {
    var input by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableStateOf(WatchMode.ALL_POSTS) }
    var interval by rememberSaveable { mutableStateOf(30) }
    var notifications by rememberSaveable { mutableStateOf(true) }
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val parsed = WatcherViewModel.parseThreadInput(input)
    val showInvalid = input.isNotBlank() && parsed == null
    ModalBottomSheet(
        onDismissRequest = { if (!isAdding) onDismiss() },
        sheetState = sheetState,
        shape = ExpressiveShapes.sheet,
        contentWindowInsets = { WindowInsets.safeDrawing },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.watcher_add_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onDismiss,
                    enabled = !isAdding,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_close),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TonalTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.watcher_add_hint)) },
                    enabled = !isAdding,
                    isError = showInvalid,
                    supportingText = if (showInvalid) {
                        { Text(stringResource(R.string.watcher_add_invalid)) }
                    } else {
                        null
                    },
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.watcher_mode_label),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        WatchMode.entries.forEach { option ->
                            ExpressiveFilterChip(
                                selected = mode == option,
                                onClick = { mode = option },
                                enabled = !isAdding,
                                label = { Text(stringResource(watchModeLabel(option))) },
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.watcher_interval_label),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    ExpressiveDropdownSelector(
                        selected = interval,
                        options = WatchIntervalOptions,
                        label = { option -> formatIntervalLabel(option) },
                        onSelect = { interval = it },
                        enabled = !isAdding,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.watcher_notifications),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    ExpressiveSwitch(
                        checked = notifications,
                        onCheckedChange = { notifications = it },
                        enabled = !isAdding,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isAdding,
                    shape = ExpressiveShapes.pill,
                ) {
                    Text(stringResource(R.string.composer_cancel))
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { onAdd(input, mode, interval, notifications) },
                    enabled = !isAdding && parsed != null,
                    shape = ExpressiveShapes.pill,
                ) {
                    if (isAdding) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(stringResource(R.string.watcher_add))
                    }
                }
            }
        }
    }
}

@Composable
private fun watcherDisplayTitle(thread: WatchedThread): String {
    val subject = thread.subject?.trim()?.takeIf { text ->
        text.any { ch -> ch.isLetterOrDigit() }
    }
    val excerpt = thread.excerpt.trim().takeIf { text ->
        text.any { ch -> ch.isLetterOrDigit() }
    }
    return subject ?: excerpt ?: stringResource(R.string.watcher_untitled_thread)
}

private fun watchModeLabel(mode: WatchMode): Int = when (mode) {
    WatchMode.ALL_POSTS -> R.string.watch_mode_all
    WatchMode.DIRECT_REPLIES -> R.string.watch_mode_direct
    WatchMode.ALL_EXCEPT_OWN -> R.string.watch_mode_all_except_own
}

private fun watchSourceLabel(source: WatchSource): Int = when (source) {
    WatchSource.CREATED -> R.string.watch_source_created
    WatchSource.REPLIED -> R.string.watch_source_replied
    WatchSource.MANUAL -> R.string.watch_source_manual
}

private fun watchStatusLabel(status: WatchStatus): Int = when (status) {
    WatchStatus.ACTIVE -> R.string.watch_status_active
    WatchStatus.PAUSED -> R.string.watch_status_paused
    WatchStatus.ENDED -> R.string.watch_status_ended
}
