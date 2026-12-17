package com.dmonlab.channeler.ui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.reading.ReadingHistoryRepository
import com.dmonlab.channeler.data.settings.LayoutType
import com.dmonlab.channeler.ui.components.EmptyState
import com.dmonlab.channeler.ui.components.ExpressiveSearchField
import com.dmonlab.channeler.ui.components.ExpressiveSnackbar
import com.dmonlab.channeler.ui.components.FloatingRefreshButton
import com.dmonlab.channeler.ui.components.FloatingRefreshLayout
import com.dmonlab.channeler.ui.components.UiNotice
import com.dmonlab.channeler.ui.components.refreshContentBottomPadding
import com.dmonlab.channeler.ui.navigation.LocalShellChromeInsets
import com.dmonlab.channeler.ui.post.ComposerMode
import com.dmonlab.channeler.ui.post.PostComposerSheet
import com.dmonlab.channeler.ui.post.PostComposerViewModel
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppSettings
import kotlinx.coroutines.flow.first

@Composable
fun CatalogRoute(
    boardCode: String,
    onThreadClick: (Long) -> Unit,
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

    Box(modifier = modifier.fillMaxSize()) {
        CatalogScreen(
            uiState = uiState,
            onQueryChange = viewModel::onQueryChange,
            onSortSelected = viewModel::onSortSelected,
            onRefresh = viewModel::refresh,
            onRetry = viewModel::retry,
            onClearSearch = viewModel::clearSearch,
            onNoticeShown = viewModel::onNoticeShown,
            onRevealThread = viewModel::revealThread,
            onThreadClick = onThreadClick,
            onBack = onBack,
            onNewThread = { composerOpen = true },
            modifier = Modifier.fillMaxSize(),
        )
        if (composerOpen) {
            PostComposerSheet(
                viewModel = composerViewModel,
                onDismiss = { composerOpen = false },
                onSubmitted = { submitted ->
                    composerOpen = false
                    viewModel.refresh()
                    onThreadClick(submitted.threadId)
                },
            )
        }
    }
}

@Composable
fun CatalogScreen(
    uiState: CatalogUiState,
    onQueryChange: (String) -> Unit,
    onSortSelected: (CatalogSort) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onClearSearch: () -> Unit,
    onNoticeShown: () -> Unit,
    onRevealThread: (Long) -> Unit,
    onThreadClick: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onNewThread: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val chrome = LocalShellChromeInsets.current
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
                        uiState.isLoading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        }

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
        if (!uiState.isNotFound) {
            ExtendedFloatingActionButton(
                onClick = onNewThread,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(
                        start = FloatingRefreshLayout.EdgeMargin,
                        bottom = chrome.scrollContentBottomPadding(FloatingRefreshLayout.EdgeMargin),
                    ),
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                    )
                },
                text = { Text(stringResource(R.string.catalog_new_thread)) },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun CatalogHeader(
    uiState: CatalogUiState,
    onQueryChange: (String) -> Unit,
    onSortSelected: (CatalogSort) -> Unit,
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
        CatalogSortRow(uiState = uiState, onSortSelected = onSortSelected)
    }
}

@Composable
private fun CatalogSortRow(
    uiState: CatalogUiState,
    onSortSelected: (CatalogSort) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box {
            AssistChip(
                onClick = { expanded = true },
                shape = ExpressiveShapes.pill,
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    leadingIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                label = {
                    Text(
                        text = stringResource(
                            R.string.catalog_sort_label,
                            stringResource(uiState.sort.labelRes),
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.List,
                        contentDescription = null,
                    )
                },
            )
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                CatalogSort.entries.forEach { sort ->
                    DropdownMenuItem(
                        text = { Text(stringResource(sort.labelRes)) },
                        leadingIcon = {
                            if (sort == uiState.sort) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                        onClick = {
                            onSortSelected(sort)
                            expanded = false
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogGrid(
    uiState: CatalogUiState,
    onRefresh: () -> Unit,
    onRevealThread: (Long) -> Unit,
    onThreadClick: (Long) -> Unit,
    onQueryChange: (String) -> Unit,
    onSortSelected: (CatalogSort) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalShellChromeInsets.current
    val canPullState = rememberUpdatedState(
        uiState.hasContent && !uiState.isRefreshing && !uiState.isLoading,
    )
    val pullEnabled = remember { { canPullState.value } }
    val pullState = rememberPullToRefreshState(enabled = pullEnabled)
    val loadCompletedState = rememberUpdatedState(uiState.loadCompletedVersion)
    val layoutType = LocalAppSettings.current.layoutType
    val columns = if (layoutType == LayoutType.LIST) {
        GridCells.Fixed(1)
    } else {
        GridCells.Adaptive(minSize = 168.dp)
    }
    val bottomPadding = refreshContentBottomPadding(chrome.bottom)
    val topPadding = chrome.top + 8.dp
    val contentPadding = if (layoutType == LayoutType.LIST) {
        PaddingValues(start = 8.dp, end = 8.dp, top = topPadding, bottom = bottomPadding)
    } else {
        PaddingValues(start = 12.dp, end = 12.dp, top = topPadding, bottom = bottomPadding)
    }

    LaunchedEffect(pullState.isRefreshing) {
        if (pullState.isRefreshing) {
            val startVersion = loadCompletedState.value
            onRefresh()
            snapshotFlow { loadCompletedState.value }.first { it > startVersion }
            pullState.endRefresh()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(pullState.nestedScrollConnection),
    ) {
        LazyVerticalGrid(
            columns = columns,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(
                key = "catalog_header",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                CatalogHeader(
                    uiState = uiState,
                    onQueryChange = onQueryChange,
                    onSortSelected = onSortSelected,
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
                CatalogThreadCard(
                    thread = item.thread,
                    isCollapsed = item.isCollapsed,
                    isHighlighted = item.isHighlighted,
                    filterRuleNames = item.matchedRuleNames,
                    isViewed = ReadingHistoryRepository.threadKey(
                        uiState.boardCode,
                        item.thread.threadId,
                    ) in uiState.viewedThreadKeys,
                    onReveal = { onRevealThread(item.thread.threadId) },
                    onClick = { onThreadClick(item.thread.threadId) },
                )
            }
        }
        PullToRefreshContainer(
            state = pullState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = chrome.top),
        )
        FloatingRefreshButton(
            onClick = onRefresh,
            contentDescription = stringResource(R.string.catalog_refresh),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = FloatingRefreshLayout.EdgeMargin,
                    bottom = chrome.scrollContentBottomPadding(FloatingRefreshLayout.EdgeMargin),
                ),
        )
    }
}
