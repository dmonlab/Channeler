package com.dmonlab.channeler.ui.thread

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.archive.ArchivedThreadStatus
import com.dmonlab.channeler.data.auth.CaptchaSession
import com.dmonlab.channeler.data.comment.QuoteReference
import com.dmonlab.channeler.data.post.ActivePosting
import com.dmonlab.channeler.data.post.PostingPhase
import com.dmonlab.channeler.data.status.PendingStatusState
import com.dmonlab.channeler.data.media.BatchDownloadState
import com.dmonlab.channeler.data.media.ThreadMediaItem
import com.dmonlab.channeler.data.media.ThreadMediaList
import com.dmonlab.channeler.data.media.toDownloadRequest
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.settings.ThreadControlsPlacement
import com.dmonlab.channeler.data.settings.ThreadPostSort
import com.dmonlab.channeler.domain.filter.FilteredPost
import com.dmonlab.channeler.domain.filter.PostFilterState
import com.dmonlab.channeler.domain.filter.ThreadFilterResolver
import com.dmonlab.channeler.ui.components.BadgeChip
import com.dmonlab.channeler.ui.components.EmptyState
import com.dmonlab.channeler.ui.components.ThreadDetailSkeleton
import com.dmonlab.channeler.ui.components.ExpressiveCircleIconChip
import com.dmonlab.channeler.ui.components.ExpressiveSnackbar
import com.dmonlab.channeler.ui.components.ExpressiveSortPill
import com.dmonlab.channeler.ui.components.SortOption
import com.dmonlab.channeler.ui.components.PendingStatusSheet
import com.dmonlab.channeler.ui.components.PendingStatusSlot
import com.dmonlab.channeler.ui.components.FloatingPillButton
import com.dmonlab.channeler.ui.components.FloatingRefreshButton
import com.dmonlab.channeler.ui.components.FloatingRefreshLayout
import com.dmonlab.channeler.ui.components.RefreshButtonState
import com.dmonlab.channeler.ui.components.UiNotice
import com.dmonlab.channeler.ui.components.animateOrJumpToItem
import com.dmonlab.channeler.ui.components.refreshContentBottomPadding
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppSettings
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import com.dmonlab.channeler.ui.media.MediaDownloadViewModel
import com.dmonlab.channeler.ui.media.MediaViewerRequest
import com.dmonlab.channeler.ui.media.MediaViewerThreadSyncEffect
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
    initialTargetPostId: Long? = null,
    onOpenPost: (boardCode: String, threadId: Long, postId: Long) -> Unit = { _, _, _ -> },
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

    val context = LocalContext.current

    val resources = LocalResources.current
    val appContainer = remember(context) {
        (context.applicationContext as? ChannelerApplication)?.container
    }
    val postingCoordinator = appContainer?.postingCoordinator
    val captchaCoordinator = appContainer?.captchaCoordinator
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
    DisposableEffect(boardCode, threadId) {
        postingCoordinator?.setVisibleThread(boardCode, threadId)
        onDispose {
            postingCoordinator?.clearVisibleThread(boardCode, threadId)
        }
    }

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
        onToggleArchive = viewModel::toggleArchive,
        onSyncWatch = viewModel::syncWatch,
        onSyncArchive = viewModel::syncArchive,
        onWatchReplies = viewModel::watchRepliesToPost,
        onArchiveMessageShown = viewModel::onArchiveMessageShown,
        onSavePosition = viewModel::saveReadPosition,
        onMarkPostsViewed = viewModel::markPostsViewed,
        initialTargetPostId = initialTargetPostId,
        statusState = statusState,
        onOpenPost = onOpenPost,
        onCheckPosting = { id -> postingCoordinator?.checkNow(id) },
        onDismissPosting = { id -> postingCoordinator?.dismiss(id) },
        onRetryPosting = { id -> postingCoordinator?.retry(id) },
        onCaptchaAction = { session -> captchaCoordinator?.expand(session.id) },
        onCancelCaptcha = { session -> captchaCoordinator?.cancel(session.id) },
        onPostSortSelected = viewModel::onPostSortSelected,
        onTogglePostSortDirection = viewModel::togglePostSortDirection,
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
    onToggleArchive: () -> Unit = {},
    onSyncWatch: () -> Unit = {},
    onSyncArchive: () -> Unit = {},
    onWatchReplies: (Long, String) -> Unit = { _, _ -> },
    onArchiveMessageShown: () -> Unit = {},
    onSavePosition: (Int) -> Unit = {},
    onMarkPostsViewed: (Collection<Long>) -> Unit = {},
    initialTargetPostId: Long? = null,
    statusState: PendingStatusState = PendingStatusState(),
    onOpenPost: (boardCode: String, threadId: Long, postId: Long) -> Unit = { _, _, _ -> },
    onCheckPosting: (Long) -> Unit = {},
    onDismissPosting: (Long) -> Unit = {},
    onRetryPosting: (Long) -> Unit = {},
    onCaptchaAction: (CaptchaSession) -> Unit = {},
    onCancelCaptcha: (CaptchaSession) -> Unit = {},
    onPostSortSelected: (ThreadPostSort) -> Unit = {},
    onTogglePostSortDirection: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current
    val motionSpecs = LocalMotionSpecs.current
    val chrome = LocalShellChromeInsets.current
    var highlightedPostId by remember { mutableStateOf<Long?>(null) }
    var pendingScrollPostId by remember(initialTargetPostId) { mutableStateOf(initialTargetPostId) }
    var restoredPosition by remember { mutableStateOf(false) }
    var composerOpen by remember { mutableStateOf(false) }
    var showPendingStatuses by remember { mutableStateOf(false) }
    val handlePostingAction: (ActivePosting) -> Unit = { posting ->
        when (posting.phase) {
            PostingPhase.WAITING -> onCheckPosting(posting.id)
            PostingPhase.CONFIRMED -> {
                val postId = posting.postId
                val isCurrentThread = posting.boardCode.equals(uiState.boardCode, ignoreCase = true) &&
                    posting.threadId == uiState.threadId
                if (postId != null && isCurrentThread) {
                    onRevealPost(postId)
                    highlightedPostId = postId
                    pendingScrollPostId = postId
                } else if (postId != null && posting.threadId != null) {
                    onOpenPost(posting.boardCode, posting.threadId, postId)
                }
                onDismissPosting(posting.id)
            }

            PostingPhase.FAILED -> onRetryPosting(posting.id)
            PostingPhase.POSTING -> Unit
        }
    }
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
    val composerState by composerViewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(composerState.pendingCaptcha, composerState.error) {
        if (composerState.pendingCaptcha != null || composerState.error != null) {
            composerOpen = true
        }
    }
    LaunchedEffect(composerViewModel) {
        composerViewModel.events.collect {
            composerOpen = false
        }
    }

    LaunchedEffect(highlightedPostId) {
        val id = highlightedPostId
        if (id != null) {
            delay(2_500L)
            if (highlightedPostId == id) {
                highlightedPostId = null
            }
        }
    }

    LaunchedEffect(initialTargetPostId, uiState.thread?.threadId) {
        val target = initialTargetPostId ?: return@LaunchedEffect
        if (uiState.thread != null) onRevealPost(target)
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
        resources.getString(message.messageRes, *message.formatArgs.toTypedArray())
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
    val blurMediaPreviews = LocalAppSettings.current.blurNsfwMediaPreviews && uiState.isNsfwBoard

    val appSettings = LocalAppSettings.current
    val showTopControls =
        appSettings.threadControlsPlacement == ThreadControlsPlacement.TOP
    val autoRefreshEnabled = appSettings.threadAutoRefreshEnabled
    val autoRefreshIntervalSeconds = appSettings.threadAutoRefreshIntervalSeconds
    val lifecycleOwner = LocalLifecycleOwner.current
    var autoRefreshSecondsRemaining by remember {
        mutableIntStateOf(autoRefreshIntervalSeconds)
    }
    LaunchedEffect(
        autoRefreshEnabled,
        thread?.threadId,
        uiState.isRefreshing,
        autoRefreshIntervalSeconds,
    ) {
        if (!autoRefreshEnabled || thread == null) return@LaunchedEffect
        autoRefreshSecondsRemaining = autoRefreshIntervalSeconds
        if (uiState.isRefreshing) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(1_000L)
                if (autoRefreshSecondsRemaining <= 1) {
                    autoRefreshSecondsRemaining = autoRefreshIntervalSeconds
                    onRefresh()
                    delay(1_000L)
                } else {
                    autoRefreshSecondsRemaining -= 1
                }
            }
        }
    }

    // Restore the saved read position once the thread's post list is available.
    LaunchedEffect(thread) {
        if (restoredPosition || thread == null) return@LaunchedEffect
        if (initialTargetPostId != null) {
            restoredPosition = true
            return@LaunchedEffect
        }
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
    // Header items above the post list: optional action row and filter banner.
    val topActionsHeaderCount = if (thread != null && showTopControls) 1 else 0
    val filterHeaderCount = if (filteredPosts.any { post ->
            post.state == PostFilterState.HIDDEN || post.state == PostFilterState.COLLAPSED
        }
    ) {
        1
    } else {
        0
    }
    val headerItemCount = topActionsHeaderCount + filterHeaderCount

    // Follow the full-screen viewer's current media item without moving a reply that is
    // already visible; off-screen targets are positioned behind the overlay.
    MediaViewerThreadSyncEffect(
        listState = listState,
        boardCode = uiState.boardCode,
        threadId = uiState.threadId,
        filteredPosts = filteredPosts,
        headerItemCount = headerItemCount,
    )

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
                    resources.getString(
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
                        resources.getString(R.string.thread_quote_not_found, reference.postId),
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
                            message = resources.getString(messageRes, reference.postId),
                            actionLabel = resources.getString(R.string.thread_action_scroll_to_it),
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
                ThreadDetailSkeleton(
                    boardCode = uiState.boardCode,
                    replyLayout = LocalAppSettings.current.replyLayoutFor(uiState.boardCode),
                    showTopControls = showTopControls,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = chrome.top + 8.dp,
                            bottom = chrome.bottom,
                        ),
                )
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
                refreshSuccessVersion = uiState.refreshSuccessVersion,
                listState = listState,
                highlightedPostId = highlightedPostId,
                onRefresh = onRefresh,
                onMediaClick = onMediaClick,
                onQuoteClick = onQuoteClick,
                onRevealPost = onRevealPost,
                isWatched = uiState.isWatched,
                isArchived = uiState.isArchived,
                archiveStatus = uiState.archiveStatus,
                onToggleWatch = onToggleWatch,
                onToggleArchive = onToggleArchive,
                onWatchReplies = onWatchReplies,
                viewedPostIds = uiState.viewedPostIds,
                viewedMediaTims = uiState.viewedMediaTims,
                onReply = { composerOpen = true },
                onReplyToPost = { postId ->
                    composerViewModel.addQuote(postId)
                    composerOpen = true
                },
                postSort = uiState.postSort,
                postSortDescending = uiState.postSortDescending,
                onPostSortSelected = onPostSortSelected,
                onTogglePostSortDirection = onTogglePostSortDirection,
                statusState = statusState,
                onPostingAction = handlePostingAction,
                onDismissPosting = { posting -> onDismissPosting(posting.id) },
                onCaptchaAction = onCaptchaAction,
                onCancelCaptcha = onCancelCaptcha,
                onOpenPending = { showPendingStatuses = true },
                blurMediaPreviews = blurMediaPreviews,
                autoRefreshEnabled = autoRefreshEnabled,
                autoRefreshSecondsRemaining = autoRefreshSecondsRemaining,
                showTopControls = showTopControls,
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
        if (showPendingStatuses) {
            PendingStatusSheet(
                state = statusState,
                onDismiss = { showPendingStatuses = false },
                onPostingAction = handlePostingAction,
                onDismissPosting = { posting -> onDismissPosting(posting.id) },
                onCaptchaAction = onCaptchaAction,
                onCancelCaptcha = onCancelCaptcha,
            )
        }
        if (composerOpen) {
            PostComposerSheet(
                viewModel = composerViewModel,
                onDismiss = { composerOpen = false },
                onMinimized = { composerOpen = false },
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
    refreshSuccessVersion: Int,
    listState: LazyListState,
    highlightedPostId: Long?,
    onRefresh: () -> Unit,
    onMediaClick: (MediaViewerRequest) -> Unit,
    onQuoteClick: (QuoteReference) -> Unit,
    onRevealPost: (Long) -> Unit,
    isWatched: Boolean,
    isArchived: Boolean,
    archiveStatus: ArchivedThreadStatus?,
    onToggleWatch: () -> Unit,
    onToggleArchive: () -> Unit,
    onWatchReplies: (Long, String) -> Unit,
    viewedPostIds: Set<Long>,
    viewedMediaTims: Set<Long>,
    onReply: () -> Unit,
    onReplyToPost: (Long) -> Unit,
    postSort: ThreadPostSort = ThreadPostSort.POST_ID,
    postSortDescending: Boolean = false,
    onPostSortSelected: (ThreadPostSort) -> Unit = {},
    onTogglePostSortDirection: () -> Unit = {},
    statusState: PendingStatusState = PendingStatusState(),
    onPostingAction: (ActivePosting) -> Unit = {},
    onDismissPosting: (ActivePosting) -> Unit = {},
    onCaptchaAction: (CaptchaSession) -> Unit = {},
    onCancelCaptcha: (CaptchaSession) -> Unit = {},
    onOpenPending: () -> Unit = {},
    blurMediaPreviews: Boolean = false,
    autoRefreshEnabled: Boolean = false,
    autoRefreshSecondsRemaining: Int = 0,
    showTopControls: Boolean = false,
) {
    val pullState = rememberPullToRefreshState()
    var lastRefreshSuccessVersion by remember { mutableStateOf(refreshSuccessVersion) }
    var showRefreshSuccess by remember { mutableStateOf(false) }
    LaunchedEffect(refreshSuccessVersion) {
        if (refreshSuccessVersion != lastRefreshSuccessVersion) {
            lastRefreshSuccessVersion = refreshSuccessVersion
            showRefreshSuccess = true
            delay(1_500L)
            showRefreshSuccess = false
        }
    }

    val hiddenCount = filteredPosts.count { it.isHidden }
    val collapsedCount = filteredPosts.count { it.isCollapsed }
    val chrome = LocalShellChromeInsets.current

    val bottomPadding = refreshContentBottomPadding(chrome.bottom) + 16.dp
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
        state = pullState,
        enabled = !isRefreshing,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = isRefreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = chrome.top),
            )
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = chrome.top + 8.dp,
                bottom = bottomPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (showTopControls) {
                item(key = "thread_top_actions") {
                    val postSortOptions = listOf(
                        SortOption(
                            ThreadPostSort.POST_ID,
                            stringResource(R.string.thread_sort_post_id),
                        ),
                        SortOption(
                            ThreadPostSort.TIME,
                            stringResource(R.string.thread_sort_time),
                        ),
                    )
                    val sortLabel = postSortOptions
                        .firstOrNull { it.value == postSort }
                        ?.label
                        .orEmpty()
                    val sortPillLabel = stringResource(R.string.catalog_sort_label, sortLabel)
                    val ascendingLabel = stringResource(R.string.thread_sort_ascending)
                    val descendingLabel = stringResource(R.string.thread_sort_descending)
                    val watchActionLabel = stringResource(
                        if (isWatched) {
                            R.string.thread_action_unwatch
                        } else {
                            R.string.thread_action_watch
                        },
                    )
                    val archiveActionLabel = stringResource(
                        if (isArchived) {
                            R.string.thread_action_unarchive
                        } else {
                            R.string.thread_action_archive
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExpressiveCircleIconChip(
                            icon = Icons.Filled.Notifications,
                            contentDescription = watchActionLabel,
                            active = isWatched,
                            onClick = onToggleWatch,
                        )
                        ExpressiveCircleIconChip(
                            icon = ThreadHeaderIcons.Archive,
                            contentDescription = archiveActionLabel,
                            active = isArchived,
                            onClick = onToggleArchive,
                        )
                        ExpressiveSortPill(
                            selected = postSort,
                            options = postSortOptions,
                            selectedLabel = sortPillLabel,
                            descending = postSortDescending,
                            ascendingLabel = ascendingLabel,
                            descendingLabel = descendingLabel,
                            onSelect = onPostSortSelected,
                            onDirectionSelected = { descending ->
                                if (descending != postSortDescending) {
                                    onTogglePostSortDirection()
                                }
                            },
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
                        blurMediaPreview = blurMediaPreviews,
                        isWatchedThread = isWatched,
                        isArchivedThread = isArchived,
                        onToggleWatchThread = onToggleWatch,
                        onToggleArchiveThread = onToggleArchive,
                        onWatchReplies = {
                            onWatchReplies(post.postId, post.parsedComment.plainText)
                        },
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
                ThreadFooter(
                    thread = thread,
                    autoRefreshEnabled = autoRefreshEnabled,
                    autoRefreshSecondsRemaining = autoRefreshSecondsRemaining,
                    isRefreshing = isRefreshing,
                )
            }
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
            FloatingPillButton(
                onClick = onReply,
                icon = Icons.Filled.Create,
                text = stringResource(R.string.thread_reply),
            )
            if (statusState.primary != null) {
                PendingStatusSlot(
                    state = statusState,
                    onPostingAction = onPostingAction,
                    onCaptchaAction = onCaptchaAction,
                    onOpenPending = onOpenPending,
                    modifier = Modifier
                        .weight(1f)
                        .height(FloatingRefreshLayout.ButtonSize),
                    fillWidth = true,
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            if (showTopControls) {
                FloatingRefreshButton(
                    onClick = onRefresh,
                    contentDescription = stringResource(R.string.thread_refresh),
                    state = when {
                        isRefreshing -> RefreshButtonState.REFRESHING
                        showRefreshSuccess -> RefreshButtonState.SUCCEEDED
                        else -> RefreshButtonState.IDLE
                    },
                )
            } else {
                ThreadOverflowMenu(
                    isWatched = isWatched,
                    isArchived = isArchived,
                    postSort = postSort,
                    postSortDescending = postSortDescending,
                    isRefreshing = isRefreshing,
                    refreshSucceeded = showRefreshSuccess,
                    onToggleWatch = onToggleWatch,
                    onToggleArchive = onToggleArchive,
                    onPostSortSelected = onPostSortSelected,
                    onTogglePostSortDirection = onTogglePostSortDirection,
                    onRefresh = onRefresh,
                )
            }
        }
        }
    }
}

@Composable
private fun ThreadFooter(
    thread: ChanThread,
    autoRefreshEnabled: Boolean = false,
    autoRefreshSecondsRemaining: Int = 0,
    isRefreshing: Boolean = false,
) {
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
            if (autoRefreshEnabled) {
                Spacer(Modifier.height(10.dp))
                AutoRefreshTimerPill(
                    secondsRemaining = autoRefreshSecondsRemaining,
                    isRefreshing = isRefreshing,
                )
            }
        }
    }
}

/**
 * End-of-thread auto-refresh status pill. Informational only; the countdown text updates
 * once per second without an animated progress loop so it stays calm at reduced motion.
 */
@Composable
private fun AutoRefreshTimerPill(
    secondsRemaining: Int,
    isRefreshing: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = ExpressiveShapes.pill,
        color = scheme.surfaceContainerHigh,
        contentColor = scheme.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isRefreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = LocalContentColor.current,
                )
                Text(
                    text = stringResource(R.string.thread_auto_refresh_refreshing),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(
                        R.string.thread_auto_refresh_countdown,
                        secondsRemaining.coerceAtLeast(0),
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                )
            }
        }
    }
}
