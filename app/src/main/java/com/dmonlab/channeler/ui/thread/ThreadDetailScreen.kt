package com.dmonlab.channeler.ui.thread

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.archive.ArchivedThreadStatus
import com.dmonlab.channeler.data.comment.QuoteReference
import com.dmonlab.channeler.data.media.BatchDownloadState
import com.dmonlab.channeler.data.media.ThreadMediaItem
import com.dmonlab.channeler.data.media.ThreadMediaList
import com.dmonlab.channeler.data.media.toDownloadRequest
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.domain.filter.FilteredPost
import com.dmonlab.channeler.domain.filter.PostFilterState
import com.dmonlab.channeler.domain.filter.ThreadFilterResolver
import com.dmonlab.channeler.ui.components.EmptyState
import com.dmonlab.channeler.ui.components.ExpressiveSnackbar
import com.dmonlab.channeler.ui.components.FloatingRefreshButton
import com.dmonlab.channeler.ui.components.FloatingRefreshLayout
import com.dmonlab.channeler.ui.components.UiNotice
import com.dmonlab.channeler.ui.components.animateOrJumpToItem
import com.dmonlab.channeler.ui.components.refreshContentBottomPadding
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import com.dmonlab.channeler.ui.media.MediaDownloadViewModel
import com.dmonlab.channeler.ui.media.MediaViewerRequest
import com.dmonlab.channeler.ui.media.ThreadMediaDownloadBar
import com.dmonlab.channeler.ui.navigation.LocalShellChromeInsets
import com.dmonlab.channeler.ui.post.ComposerMode
import com.dmonlab.channeler.ui.post.PostComposerSheet
import com.dmonlab.channeler.ui.post.PostComposerViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ThreadDetailRoute(
    boardCode: String,
    threadId: Long,
    downloadViewModel: MediaDownloadViewModel,
    onBack: () -> Unit,
    onMediaClick: (MediaViewerRequest) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ThreadViewModel = viewModel(
        key = "thread_${boardCode}_$threadId",
        factory = ThreadViewModel.factory(boardCode, threadId),
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val batchDownloadState by downloadViewModel.batchState.collectAsStateWithLifecycle()

    ThreadDetailScreen(
        uiState = uiState,
        batchDownloadState = batchDownloadState,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onNoticeShown = viewModel::onNoticeShown,
        onRevealPost = viewModel::revealPost,
        onBack = onBack,
        onMediaClick = onMediaClick,
        onDownloadAll = { mediaItems ->
            downloadViewModel.downloadAll(mediaItems.map { item -> item.toDownloadRequest() })
        },
        onCancelDownloadAll = downloadViewModel::cancelBatch,
        onRetryFailedDownloads = downloadViewModel::retryFailedBatch,
        onToggleWatch = viewModel::toggleWatch,
        onSyncArchive = viewModel::syncArchive,
        onArchiveMessageShown = viewModel::onArchiveMessageShown,
        onSavePosition = viewModel::saveReadPosition,
        onMarkPostsViewed = viewModel::markPostsViewed,
        modifier = modifier,
    )
}

@OptIn(FlowPreview::class)
@Composable
fun ThreadDetailScreen(
    uiState: ThreadUiState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onNoticeShown: () -> Unit,
    onBack: () -> Unit,
    onMediaClick: (MediaViewerRequest) -> Unit,
    modifier: Modifier = Modifier,
    batchDownloadState: BatchDownloadState = BatchDownloadState(),
    onDownloadAll: (List<ThreadMediaItem>) -> Unit = {},
    onCancelDownloadAll: () -> Unit = {},
    onRetryFailedDownloads: () -> Unit = {},
    onRevealPost: (Long) -> Unit = {},
    onToggleWatch: () -> Unit = {},
    onSyncArchive: () -> Unit = {},
    onArchiveMessageShown: () -> Unit = {},
    onSavePosition: (Int) -> Unit = {},
    onMarkPostsViewed: (Collection<Long>) -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val motionSpecs = LocalMotionSpecs.current
    val chrome = LocalShellChromeInsets.current
    var highlightedPostId by remember { mutableStateOf<Long?>(null) }
    var pendingScrollPostId by remember { mutableStateOf<Long?>(null) }
    var restoredPosition by remember { mutableStateOf(false) }
    var composerOpen by remember { mutableStateOf(false) }
    val currentOnSavePosition by rememberUpdatedState(onSavePosition)
    val currentOnMarkPostsViewed by rememberUpdatedState(onMarkPostsViewed)
    val composerViewModel: PostComposerViewModel = viewModel(
        key = "post_composer_reply_${uiState.boardCode}_${uiState.threadId}",
        factory = PostComposerViewModel.factory(
            mode = ComposerMode.Reply(
                boardCode = uiState.boardCode,
                threadId = uiState.threadId,
            ),
        ),
    )

    LaunchedEffect(highlightedPostId) {
        val id = highlightedPostId
        if (id != null) {
            delay(2_500L)
            if (highlightedPostId == id) {
                highlightedPostId = null
            }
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
    val archiveMessageText = uiState.archiveMessage?.let { message ->
        context.getString(message.messageRes, *message.formatArgs.toTypedArray())
    }
    LaunchedEffect(uiState.archiveMessage) {
        if (archiveMessageText != null) {
            snackbarHostState.showSnackbar(archiveMessageText)
            onArchiveMessageShown()
        }
    }

    val thread = uiState.thread
    val error = uiState.error
    val filteredPosts = uiState.filteredPosts

    // Restore the saved read position once the thread's post list is available.
    LaunchedEffect(thread) {
        if (restoredPosition || thread == null) return@LaunchedEffect
        val index = uiState.initialReadIndex
        if (index != null && index > 0) {
            snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > 0 }
            val maxIndex = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
            listState.scrollToItem(index.coerceIn(0, maxIndex))
        }
        restoredPosition = true
    }

    // Persist the read position as the user scrolls (debounced to avoid write spam).
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .debounce(400)
            .collect { index ->
                if (restoredPosition) currentOnSavePosition(index)
            }
    }

    // Mark posts that scroll into view as read.
    LaunchedEffect(listState, filteredPosts) {
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.mapNotNull { it.key as? Long }
        }
            .debounce(250)
            .collect { postIds ->
                if (postIds.isNotEmpty()) currentOnMarkPostsViewed(postIds)
            }
    }

    val visibleMediaPosts = remember(thread, filteredPosts) {
        if (thread == null) {
            emptyList()
        } else {
            ThreadFilterResolver.visiblePosts(filteredPosts)
        }
    }
    val mediaItems = remember(thread, visibleMediaPosts) {
        if (thread == null) {
            emptyList()
        } else {
            ThreadMediaList.fromPosts(thread.boardCode, thread.threadId, visibleMediaPosts)
        }
    }
    // Header items above the post list: compact watch/download action pills and filter banner.
    val topActionsHeaderCount = if (thread != null) 1 else 0
    val filterHeaderCount = if (filteredPosts.any { post ->
            post.state == PostFilterState.HIDDEN || post.state == PostFilterState.COLLAPSED
        }
    ) {
        1
    } else {
        0
    }
    val headerItemCount = topActionsHeaderCount + filterHeaderCount

    // Waits for a revealed post to become visible, then scrolls with the latest header count.
    LaunchedEffect(pendingScrollPostId, filteredPosts, headerItemCount) {
        val postId = pendingScrollPostId ?: return@LaunchedEffect
        val target = filteredPosts.firstOrNull { it.post.postId == postId } ?: return@LaunchedEffect
        if (target.state == PostFilterState.HIDDEN || target.state == PostFilterState.COLLAPSED) {
            return@LaunchedEffect
        }
        val index = ThreadFilterResolver.listIndexForPost(
            filteredPosts = filteredPosts,
            postId = postId,
            headerItemCount = headerItemCount,
        )
        if (index >= 0) {
            listState.animateOrJumpToItem(index, motionSpecs)
            highlightedPostId = postId
            pendingScrollPostId = null
        }
    }

    val currentBoardCode = uiState.boardCode.lowercase(Locale.US)
    val onQuoteClick: (QuoteReference) -> Unit = { reference ->
        scope.launch {
            val referencedBoard = reference.boardCode
            if (referencedBoard != null && referencedBoard != currentBoardCode) {
                snackbarHostState.showSnackbar(
                    context.getString(
                        R.string.thread_cross_board_quote,
                        referencedBoard,
                        reference.postId,
                    ),
                )
            } else if (thread == null) {
                // No content to jump to; nothing to do.
            } else {
                val target = filteredPosts.firstOrNull { it.post.postId == reference.postId }
                if (target == null) {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.thread_quote_not_found, reference.postId),
                    )
                } else {
                    val index = ThreadFilterResolver.listIndexForPost(
                        filteredPosts = filteredPosts,
                        postId = reference.postId,
                        headerItemCount = headerItemCount,
                    )
                    val needsReveal = target.state == PostFilterState.HIDDEN ||
                        target.state == PostFilterState.COLLAPSED
                    if (needsReveal) {
                        if (index >= 0) {
                            listState.animateOrJumpToItem(index, motionSpecs)
                        }
                        val messageRes = if (target.state == PostFilterState.HIDDEN) {
                            R.string.thread_hidden_post_notice
                        } else {
                            R.string.thread_collapsed_post_notice
                        }
                        val result = snackbarHostState.showSnackbar(
                            message = context.getString(messageRes, reference.postId),
                            actionLabel = context.getString(R.string.thread_action_scroll_to_it),
                            withDismissAction = true,
                            duration = SnackbarDuration.Long,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            onRevealPost(reference.postId)
                            highlightedPostId = reference.postId
                            pendingScrollPostId = reference.postId
                        }
                    } else if (index >= 0) {
                        listState.animateOrJumpToItem(index, motionSpecs)
                        highlightedPostId = reference.postId
                    }
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = chrome.top, bottom = chrome.bottom),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.isNotFound -> EmptyState(
                icon = Icons.Filled.Info,
                title = stringResource(R.string.thread_not_found_title),
                message = stringResource(R.string.thread_not_found_message),
                actionLabel = stringResource(R.string.action_retry),
                onAction = onRetry,
                secondaryActionLabel = stringResource(R.string.action_back),
                onSecondaryAction = onBack,
                modifier = Modifier.padding(top = chrome.top, bottom = chrome.bottom),
            )

            error != null -> EmptyState(
                icon = Icons.Filled.Warning,
                title = stringResource(R.string.thread_error_title),
                message = error.message,
                actionLabel = stringResource(R.string.action_retry),
                onAction = onRetry,
                secondaryActionLabel = stringResource(R.string.action_back),
                onSecondaryAction = onBack,
                modifier = Modifier.padding(top = chrome.top, bottom = chrome.bottom),
            )

            thread != null -> ThreadContent(
                thread = thread,
                filteredPosts = filteredPosts,
                mediaItems = mediaItems,
                isRefreshing = uiState.isRefreshing,
                loadCompletedVersion = uiState.loadCompletedVersion,
                listState = listState,
                highlightedPostId = highlightedPostId,
                batchDownloadState = batchDownloadState,
                onRefresh = onRefresh,
                onMediaClick = onMediaClick,
                onQuoteClick = onQuoteClick,
                onRevealPost = onRevealPost,
                onDownloadAll = onDownloadAll,
                onCancelDownloadAll = onCancelDownloadAll,
                onRetryFailedDownloads = onRetryFailedDownloads,
                isWatched = uiState.isWatched,
                archiveStatus = uiState.archiveStatus,
                isArchiveSyncing = uiState.isArchiveSyncing,
                onToggleWatch = onToggleWatch,
                onSyncArchive = onSyncArchive,
                viewedPostIds = uiState.viewedPostIds,
                viewedMediaTims = uiState.viewedMediaTims,
                onReply = { composerOpen = true },
                onReplyToPost = { postId ->
                    composerViewModel.addQuote(postId)
                    composerOpen = true
                },
            )

            else -> EmptyState(
                icon = Icons.Filled.Warning,
                title = stringResource(R.string.thread_error_title),
                message = stringResource(R.string.thread_not_found_message),
                actionLabel = stringResource(R.string.action_retry),
                onAction = onRetry,
                secondaryActionLabel = stringResource(R.string.action_back),
                onSecondaryAction = onBack,
                modifier = Modifier.padding(top = chrome.top, bottom = chrome.bottom),
            )
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = chrome.scrollContentBottomPadding(FloatingRefreshLayout.SnackbarBottomPadding)),
        ) { data ->
            ExpressiveSnackbar(data = data)
        }
        if (composerOpen) {
            PostComposerSheet(
                viewModel = composerViewModel,
                onDismiss = { composerOpen = false },
                onSubmitted = { submitted ->
                    composerOpen = false
                    onRefresh()
                    pendingScrollPostId = submitted.postId
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ThreadContent(
    thread: ChanThread,
    filteredPosts: List<FilteredPost>,
    mediaItems: List<ThreadMediaItem>,
    isRefreshing: Boolean,
    loadCompletedVersion: Int,
    listState: LazyListState,
    highlightedPostId: Long?,
    batchDownloadState: BatchDownloadState,
    onRefresh: () -> Unit,
    onMediaClick: (MediaViewerRequest) -> Unit,
    onQuoteClick: (QuoteReference) -> Unit,
    onRevealPost: (Long) -> Unit,
    onDownloadAll: (List<ThreadMediaItem>) -> Unit,
    onCancelDownloadAll: () -> Unit,
    onRetryFailedDownloads: () -> Unit,
    isWatched: Boolean,
    archiveStatus: ArchivedThreadStatus?,
    isArchiveSyncing: Boolean,
    onToggleWatch: () -> Unit,
    onSyncArchive: () -> Unit,
    viewedPostIds: Set<Long>,
    viewedMediaTims: Set<Long>,
    onReply: () -> Unit,
    onReplyToPost: (Long) -> Unit,
) {
    val canPullState = rememberUpdatedState(!isRefreshing)
    val pullEnabled = remember { { canPullState.value } }
    val pullState = rememberPullToRefreshState(enabled = pullEnabled)
    val loadCompletedState = rememberUpdatedState(loadCompletedVersion)

    LaunchedEffect(pullState.isRefreshing) {
        if (pullState.isRefreshing) {
            val startVersion = loadCompletedState.value
            onRefresh()
            snapshotFlow { loadCompletedState.value }.first { it > startVersion }
            pullState.endRefresh()
        }
    }

    val hiddenCount = filteredPosts.count { it.isHidden }
    val collapsedCount = filteredPosts.count { it.isCollapsed }
    val chrome = LocalShellChromeInsets.current

    val bottomPadding = refreshContentBottomPadding(chrome.bottom)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(pullState.nestedScrollConnection),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = chrome.top + 8.dp,
                bottom = bottomPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "thread_top_actions") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ThreadArchiveBar(
                        isWatched = isWatched,
                        status = archiveStatus,
                        isSyncing = isArchiveSyncing,
                        onToggleWatch = onToggleWatch,
                        onSyncNow = onSyncArchive,
                    )
                    if (mediaItems.isNotEmpty()) {
                        ThreadMediaDownloadBar(
                            mediaCount = mediaItems.size,
                            batchState = batchDownloadState,
                            threadId = thread.threadId,
                            onDownloadAll = { onDownloadAll(mediaItems) },
                            onCancel = onCancelDownloadAll,
                            onRetryFailed = onRetryFailedDownloads,
                        )
                    }
                }
            }
            if (hiddenCount + collapsedCount > 0) {
                item(key = "thread_filter_banner") {
                    ThreadFilterBanner(
                        hiddenCount = hiddenCount,
                        collapsedCount = collapsedCount,
                    )
                }
            }
            // Every post keeps a stable row (full card or placeholder) so quote-jump
            // list indices stay aligned with thread.posts.
            items(
                items = filteredPosts,
                key = { filtered -> filtered.post.postId },
                contentType = { filtered ->
                    if (filtered.state == PostFilterState.HIDDEN ||
                        filtered.state == PostFilterState.COLLAPSED
                    ) {
                        "filtered_post_placeholder"
                    } else {
                        "post"
                    }
                },
            ) { filtered ->
                val post = filtered.post
                when (filtered.state) {
                    PostFilterState.HIDDEN, PostFilterState.COLLAPSED -> FilteredPostPlaceholder(
                        post = post,
                        isHidden = filtered.verdict.isHidden,
                        ruleNames = filtered.matchedRuleNames,
                        onReveal = { onRevealPost(post.postId) },
                    )

                    PostFilterState.NORMAL, PostFilterState.HIGHLIGHTED -> ThreadPostCard(
                        post = post,
                        isHighlighted = post.postId == highlightedPostId,
                        isFilterHighlighted = filtered.state == PostFilterState.HIGHLIGHTED,
                        filterRuleNames = filtered.matchedRuleNames,
                        isRevealed = filtered.isRevealed,
                        isViewed = post.postId in viewedPostIds,
                        isMediaViewed = post.attachment?.tim?.let { it in viewedMediaTims } == true,
                        onQuoteClick = onQuoteClick,
                        onReply = { onReplyToPost(post.postId) },
                        onMediaClick = { attachment ->
                            val index = ThreadMediaList.findIndex(
                                items = mediaItems,
                                postId = post.postId,
                                attachment = attachment,
                            )
                            val request = if (index >= 0) {
                                MediaViewerRequest.fromThread(thread, mediaItems, index)
                            } else {
                                null
                            }
                            onMediaClick(
                                request ?: MediaViewerRequest(
                                    boardCode = thread.boardCode,
                                    postId = post.postId,
                                    attachment = attachment,
                                    threadId = thread.threadId,
                                ),
                            )
                        },
                    )
                }
            }
            item(key = "thread_footer") {
                ThreadFooter(thread = thread)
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
            contentDescription = stringResource(R.string.thread_refresh),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = FloatingRefreshLayout.EdgeMargin,
                    bottom = chrome.scrollContentBottomPadding(FloatingRefreshLayout.EdgeMargin),
                ),
        )
        ExtendedFloatingActionButton(
            onClick = onReply,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(
                    start = FloatingRefreshLayout.EdgeMargin,
                    bottom = chrome.scrollContentBottomPadding(FloatingRefreshLayout.EdgeMargin),
                ),
            icon = {
                Icon(
                    imageVector = Icons.Filled.Create,
                    contentDescription = null,
                )
            },
            text = { Text(stringResource(R.string.thread_reply)) },
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun ThreadFooter(thread: ChanThread) {
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        shape = ExpressiveShapes.card,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (thread.isArchived) {
                Text(
                    text = stringResource(R.string.thread_archived_notice),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(Modifier.height(4.dp))
            }
            if (thread.isClosed) {
                Text(
                    text = stringResource(R.string.thread_closed_notice),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(4.dp))
            }
            Text(
                text = stringResource(R.string.thread_end_of_thread, thread.posts.size),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}
