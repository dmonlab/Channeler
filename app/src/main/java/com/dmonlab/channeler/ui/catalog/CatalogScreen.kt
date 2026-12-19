package com.dmonlab.channeler.ui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.auth.CaptchaSession
import com.dmonlab.channeler.data.post.ActivePosting
import com.dmonlab.channeler.data.status.PendingStatusState
import com.dmonlab.channeler.data.post.PostingPhase
import com.dmonlab.channeler.data.reading.ReadingHistoryRepository
import com.dmonlab.channeler.data.settings.CardLayout
import com.dmonlab.channeler.ui.components.AdaptiveLayout
import com.dmonlab.channeler.ui.components.EmptyState
import com.dmonlab.channeler.ui.components.CatalogThreadSkeletonCard
import com.dmonlab.channeler.ui.components.ExpressiveSearchField
import com.dmonlab.channeler.ui.components.ExpressiveSnackbar
import com.dmonlab.channeler.ui.components.ExpressiveSortPill
import com.dmonlab.channeler.ui.components.SortOption
import com.dmonlab.channeler.ui.components.PendingStatusSheet
import com.dmonlab.channeler.ui.components.PendingStatusSlot
import com.dmonlab.channeler.ui.components.FloatingPillButton
import com.dmonlab.channeler.ui.components.FloatingRefreshButton
import com.dmonlab.channeler.ui.components.RefreshButtonState
import com.dmonlab.channeler.ui.components.FloatingRefreshLayout
import com.dmonlab.channeler.ui.components.UiNotice
import com.dmonlab.channeler.ui.components.refreshContentBottomPadding
import com.dmonlab.channeler.ui.navigation.LocalShellChromeInsets
import com.dmonlab.channeler.ui.post.ComposerMode
import com.dmonlab.channeler.ui.post.PostComposerSheet
import com.dmonlab.channeler.ui.post.PostComposerViewModel
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

@Composable
fun CatalogRoute(
    boardCode: String,
    onThreadClick: (Long) -> Unit,
    onOpenPost: (boardCode: String, threadId: Long, postId: Long) -> Unit = { _, _, _ -> },
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CatalogViewModel = viewModel(
        key = "catalog_$boardCode",
        factory = CatalogViewModel.factory(boardCode),
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val composerViewModel: PostComposerViewModel = viewModel(
        key = "post_composer_new_$boardCode",
        factory = PostComposerViewModel.factory(
            mode = ComposerMode.NewThread(boardCode = boardCode),
        ),
    )
    var composerOpen by remember { mutableStateOf(false) }
    val composerState by composerViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as? ChannelerApplication)?.container
    }
    val statusCenter = appContainer?.statusCenter
    val statusFlow = statusCenter?.state
    val statusState by (
        statusFlow?.collectAsStateWithLifecycle()
            ?: remember { mutableStateOf(PendingStatusState()) }
        )
    DisposableEffect(statusCenter) {
        statusCenter?.acquireLocalSlot()
        onDispose { statusCenter?.releaseLocalSlot() }
    }
    val onPostingAction: (ActivePosting) -> Unit = { posting ->
        when (posting.phase) {
            PostingPhase.WAITING -> appContainer?.postingCoordinator?.checkNow(posting.id)
            PostingPhase.CONFIRMED -> {
                val threadId = posting.threadId
                val postId = posting.postId
                if (threadId != null && postId != null) {
                    onOpenPost(posting.boardCode, threadId, postId)
                }
                appContainer?.postingCoordinator?.dismiss(posting.id)
            }

            PostingPhase.FAILED -> appContainer?.postingCoordinator?.retry(posting.id)
            PostingPhase.POSTING -> Unit
        }
    }
    val onCaptchaAction: (CaptchaSession) -> Unit = { session ->
        appContainer?.captchaCoordinator?.expand(session.id)
    }
    val onCancelCaptcha: (CaptchaSession) -> Unit = { session ->
        appContainer?.captchaCoordinator?.cancel(session.id)
    }
    val onDismissPosting: (ActivePosting) -> Unit = { posting ->
        appContainer?.postingCoordinator?.dismiss(posting.id)
    }
    LaunchedEffect(composerState.pendingCaptcha, composerState.error) {
        if (composerState.pendingCaptcha != null || composerState.error != null) {
            composerOpen = true
        }
    }
    LaunchedEffect(composerViewModel) {
        composerViewModel.events.collect { submitted ->
            composerOpen = false
            viewModel.refreshSilently()
            onThreadClick(submitted.threadId)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        CatalogScreen(
            uiState = uiState,
            onQueryChange = viewModel::onQueryChange,
            onSortSelected = viewModel::onSortSelected,
        onToggleSortDirection = viewModel::toggleSortDirection,
            onRefresh = viewModel::refresh,
            onRetry = viewModel::retry,
            onClearSearch = viewModel::clearSearch,
            onNoticeShown = viewModel::onNoticeShown,
            onActionMessageShown = viewModel::onActionMessageShown,
            onToggleWatchThread = viewModel::toggleWatch,
            onToggleArchiveThread = viewModel::toggleArchive,
            onRevealThread = viewModel::revealThread,
            onThreadClick = onThreadClick,
            onBack = onBack,
            onNewThread = { composerOpen = true },
            statusState = statusState,
            onPostingAction = onPostingAction,
            onDismissPosting = onDismissPosting,
            onCaptchaAction = onCaptchaAction,
            onCancelCaptcha = onCancelCaptcha,
            modifier = Modifier.fillMaxSize(),
        )
        if (composerOpen) {
            PostComposerSheet(
                viewModel = composerViewModel,
                onDismiss = { composerOpen = false },
                onMinimized = { composerOpen = false },
            )
        }
    }
}

@Composable
fun CatalogScreen(
    uiState: CatalogUiState,
    onQueryChange: (String) -> Unit,
    onSortSelected: (CatalogSort) -> Unit,
    onToggleSortDirection: () -> Unit = {},
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onClearSearch: () -> Unit,
    onNoticeShown: () -> Unit,
    onRevealThread: (Long) -> Unit,
    onThreadClick: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onActionMessageShown: () -> Unit = {},
    onToggleWatchThread: (Long) -> Unit = {},
    onToggleArchiveThread: (Long) -> Unit = {},
    onNewThread: () -> Unit = {},
    statusState: PendingStatusState = PendingStatusState(),
    onPostingAction: (ActivePosting) -> Unit = {},
    onDismissPosting: (ActivePosting) -> Unit = {},
    onCaptchaAction: (CaptchaSession) -> Unit = {},
    onCancelCaptcha: (CaptchaSession) -> Unit = {},
) {
    var showPendingStatuses by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val chrome = LocalShellChromeInsets.current
    var lastRefreshSuccessVersion by remember { mutableStateOf(uiState.refreshSuccessVersion) }
    var showRefreshSuccess by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.refreshSuccessVersion) {
        if (uiState.refreshSuccessVersion != lastRefreshSuccessVersion) {
            lastRefreshSuccessVersion = uiState.refreshSuccessVersion
            showRefreshSuccess = true
            delay(1_500L)
            showRefreshSuccess = false
        }
    }
    val noticeText = when (val notice = uiState.notice) {
        null -> null
        UiNotice.UpToDate -> stringResource(R.string.notice_up_to_date)
        UiNotice.ShowingCached -> stringResource(R.string.notice_showing_cached)
        is UiNotice.RefreshFailed -> stringResource(R.string.notice_refresh_failed, notice.message)
    }
    LaunchedEffect(uiState.notice) {
        if (noticeText != null) {
            snackbarHostState.showSnackbar(noticeText)
            onNoticeShown()
        }
    }
    val context = LocalContext.current
    val actionMessageText = uiState.actionMessage?.let { message ->
        context.getString(message.messageRes, *message.formatArgs.toTypedArray())
    }
    LaunchedEffect(uiState.actionMessage) {
        if (actionMessageText != null) {
            snackbarHostState.showSnackbar(actionMessageText)
            onActionMessageShown()
        }
    }

    val error = uiState.error
    val showGrid = !uiState.isLoading &&
        error == null &&
        !uiState.isNotFound &&
        uiState.threads.isNotEmpty() &&
        !uiState.isSearchEmpty &&
        !uiState.isFilterHiddenEmpty
    Box(modifier = modifier.fillMaxSize()) {
        if (showGrid) {
            CatalogGrid(
                uiState = uiState,
                onRefresh = onRefresh,
                onRevealThread = onRevealThread,
                onThreadClick = onThreadClick,
                onQueryChange = onQueryChange,
                onSortSelected = onSortSelected,
                onToggleSortDirection = onToggleSortDirection,
                onToggleWatchThread = onToggleWatchThread,
                onToggleArchiveThread = onToggleArchiveThread,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = chrome.top, bottom = chrome.bottom),
            ) {
                if (!uiState.isLoading && error == null) {
                    CatalogHeader(
                        uiState = uiState,
                        onQueryChange = onQueryChange,
                        onSortSelected = onSortSelected,
                        onToggleSortDirection = onToggleSortDirection,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    when {
                        uiState.isLoading -> CatalogLoadingGrid(
                            layout = LocalAppSettings.current.cardLayout,
                            modifier = Modifier.fillMaxSize(),
                        )

                        uiState.isNotFound -> EmptyState(
                            icon = Icons.Filled.Info,
                            title = stringResource(R.string.catalog_not_found_title),
                            message = stringResource(R.string.catalog_not_found_message, uiState.boardCode),
                            actionLabel = stringResource(R.string.action_retry),
                            onAction = onRetry,
                            secondaryActionLabel = stringResource(R.string.action_back),
                            onSecondaryAction = onBack,
                        )

                        error != null -> EmptyState(
                            icon = Icons.Filled.Warning,
                            title = stringResource(R.string.catalog_error_title),
                            message = error.message,
                            actionLabel = stringResource(R.string.action_retry),
                            onAction = onRetry,
                            secondaryActionLabel = stringResource(R.string.action_back),
                            onSecondaryAction = onBack,
                        )

                        uiState.threads.isEmpty() -> EmptyState(
                            icon = Icons.AutoMirrored.Filled.List,
                            title = stringResource(R.string.catalog_empty_title),
                            message = stringResource(R.string.catalog_empty_message),
                            actionLabel = stringResource(R.string.catalog_refresh),
                            onAction = onRefresh,
                            secondaryActionLabel = stringResource(R.string.action_back),
                            onSecondaryAction = onBack,
                        )

                        uiState.isSearchEmpty -> EmptyState(
                            icon = Icons.Filled.Search,
                            title = stringResource(R.string.catalog_search_empty_title),
                            message = stringResource(R.string.catalog_search_empty_message),
                            actionLabel = stringResource(R.string.catalog_clear_search),
                            onAction = onClearSearch,
                        )

                        else -> EmptyState(
                            icon = Icons.Filled.Settings,
                            title = stringResource(R.string.catalog_filter_empty_title),
                            message = stringResource(
                                R.string.catalog_filter_empty_message,
                                uiState.hiddenThreadCount,
                            ),
                            secondaryActionLabel = stringResource(R.string.action_back),
                            onSecondaryAction = onBack,
                        )
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = chrome.scrollContentBottomPadding(FloatingRefreshLayout.SnackbarBottomPadding)),
        ) { data ->
            ExpressiveSnackbar(data = data)
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(
                    start = FloatingRefreshLayout.EdgeMargin,
                    end = FloatingRefreshLayout.EdgeMargin,
                    bottom = chrome.scrollContentBottomPadding(FloatingRefreshLayout.EdgeMargin),
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!uiState.isNotFound) {
                FloatingPillButton(
                    onClick = onNewThread,
                    icon = Icons.Filled.Add,
                    text = stringResource(R.string.catalog_new_thread),
                )
            }
            if (statusState.primary != null) {
                PendingStatusSlot(
                    state = statusState,
                    onPostingAction = onPostingAction,
                    onCaptchaAction = onCaptchaAction,
                    onOpenPending = { showPendingStatuses = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(FloatingRefreshLayout.ButtonSize),
                    fillWidth = true,
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            FloatingRefreshButton(
                onClick = onRefresh,
                contentDescription = stringResource(R.string.catalog_refresh),
                state = when {
                    uiState.isRefreshing -> RefreshButtonState.REFRESHING
                    showRefreshSuccess -> RefreshButtonState.SUCCEEDED
                    else -> RefreshButtonState.IDLE
                },
            )
        }
        if (showPendingStatuses) {
            PendingStatusSheet(
                state = statusState,
                onDismiss = { showPendingStatuses = false },
                onPostingAction = onPostingAction,
                onDismissPosting = onDismissPosting,
                onCaptchaAction = onCaptchaAction,
                onCancelCaptcha = onCancelCaptcha,
            )
        }
    }
}

@Composable
private fun CatalogHeader(
    uiState: CatalogUiState,
    onQueryChange: (String) -> Unit,
    onSortSelected: (CatalogSort) -> Unit,
    onToggleSortDirection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ExpressiveSearchField(
            value = uiState.query,
            onValueChange = onQueryChange,
            placeholder = stringResource(R.string.catalog_search_placeholder),
            trailingIcon = {
                if (uiState.query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_clear_search),
                        )
                    }
                }
            },
        )
        CatalogSortRow(
            uiState = uiState,
            onSortSelected = onSortSelected,
            onToggleSortDirection = onToggleSortDirection,
        )
    }
}

@Composable
private fun CatalogSortRow(
    uiState: CatalogUiState,
    onSortSelected: (CatalogSort) -> Unit,
    onToggleSortDirection: () -> Unit,
) {
    val sortOptions = CatalogSort.entries.map { sort ->
        SortOption(value = sort, label = stringResource(sort.labelRes))
    }
    val selectedLabel = stringResource(
        R.string.catalog_sort_label,
        stringResource(uiState.sort.labelRes),
    )
    val ascendingLabel = stringResource(R.string.thread_sort_ascending)
    val descendingLabel = stringResource(R.string.thread_sort_descending)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ExpressiveSortPill(
            selected = uiState.sort,
            options = sortOptions,
            selectedLabel = selectedLabel,
            descending = uiState.sortDescending,
            ascendingLabel = ascendingLabel,
            descendingLabel = descendingLabel,
            onSelect = onSortSelected,
            onDirectionSelected = { descending ->
                if (descending != uiState.sortDescending) onToggleSortDirection()
            },
        )
        Spacer(Modifier.weight(1f))
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(R.string.catalog_thread_count, uiState.items.size),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            if (uiState.hiddenThreadCount > 0) {
                Text(
                    text = stringResource(
                        R.string.catalog_hidden_by_filters,
                        uiState.hiddenThreadCount,
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CatalogLoadingGrid(
    layout: CardLayout,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = AdaptiveLayout.cardColumns(
            layout,
            LocalDensity.current.fontScale,
            maxWidth.value,
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(
                count = if (layout == CardLayout.LIST) 4 else columns * 3,
                contentType = { "catalog_skeleton" },
            ) {
                CatalogThreadSkeletonCard(layout = layout)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogGrid(
    uiState: CatalogUiState,
    onRefresh: () -> Unit,
    onRevealThread: (Long) -> Unit,
    onThreadClick: (Long) -> Unit,
    onQueryChange: (String) -> Unit,
    onSortSelected: (CatalogSort) -> Unit,
    onToggleSortDirection: () -> Unit,
    onToggleWatchThread: (Long) -> Unit,
    onToggleArchiveThread: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalShellChromeInsets.current
    val canPullState = rememberUpdatedState(
        uiState.hasContent && !uiState.isRefreshing && !uiState.isLoading,
    )
    val pullEnabled = remember { { canPullState.value } }
    val pullState = rememberPullToRefreshState(enabled = pullEnabled)
    val loadCompletedState = rememberUpdatedState(uiState.loadCompletedVersion)
    val settings = LocalAppSettings.current
    val cardLayout = settings.cardLayout
    val blurPreviews = settings.blurNsfwMediaPreviews && uiState.isNsfwBoard
    val density = LocalDensity.current
    val bottomPadding = refreshContentBottomPadding(chrome.bottom) + 16.dp
    val topPadding = chrome.top + 8.dp
    val contentPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = topPadding,
        bottom = bottomPadding,
    )

    LaunchedEffect(pullState.isRefreshing) {
        if (pullState.isRefreshing) {
            val startVersion = loadCompletedState.value
            onRefresh()
            snapshotFlow { loadCompletedState.value }.first { it > startVersion }
            pullState.endRefresh()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(pullState.nestedScrollConnection),
    ) {
        val gridColumns = AdaptiveLayout.cardColumns(
            cardLayout,
            density.fontScale,
            maxWidth.value,
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(gridColumns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(
                key = "catalog_header",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                CatalogHeader(
                    uiState = uiState,
                    onQueryChange = onQueryChange,
                    onSortSelected = onSortSelected,
                    onToggleSortDirection = onToggleSortDirection,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                )
            }
            items(
                items = uiState.items,
                key = { item -> item.thread.threadId },
                contentType = { item ->
                    if (item.isCollapsed) "collapsed_catalog" else "catalog_card"
                },
            ) { item ->
                val threadKey = ReadingHistoryRepository.threadKey(
                    uiState.boardCode,
                    item.thread.threadId,
                )
                CatalogThreadCard(
                    thread = item.thread,
                    layout = cardLayout,
                    isCollapsed = item.isCollapsed,
                    isHighlighted = item.isHighlighted,
                    filterRuleNames = item.matchedRuleNames,
                    isViewed = threadKey in uiState.viewedThreadKeys,
                    isWatched = threadKey in uiState.watchedThreadKeys,
                    isArchived = threadKey in uiState.archivedThreadKeys,
                    onToggleWatch = { onToggleWatchThread(item.thread.threadId) },
                    onToggleArchive = { onToggleArchiveThread(item.thread.threadId) },
                    onReveal = { onRevealThread(item.thread.threadId) },
                    onClick = { onThreadClick(item.thread.threadId) },
                    blurPreview = blurPreviews,
                )
            }
        }
        PullToRefreshContainer(
            state = pullState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = chrome.top),
        )
    }
}
