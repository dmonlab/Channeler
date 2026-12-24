package com.dmonlab.channeler.ui.archives

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.archive.ArchivedThread
import com.dmonlab.channeler.data.archive.ArchivedThreadStatus
import com.dmonlab.channeler.data.archive.findSavedMedia
import com.dmonlab.channeler.data.comment.QuoteReference
import com.dmonlab.channeler.data.media.BatchDownloadState
import com.dmonlab.channeler.data.media.ThreadMediaItem
import com.dmonlab.channeler.data.media.ThreadMediaList
import com.dmonlab.channeler.data.media.toDownloadRequest
import com.dmonlab.channeler.domain.filter.PostFilterState
import com.dmonlab.channeler.domain.filter.ThreadFilterResolver
import com.dmonlab.channeler.ui.components.BadgeChip
import com.dmonlab.channeler.ui.components.EmptyState
import com.dmonlab.channeler.ui.components.ExpressiveSnackbar
import com.dmonlab.channeler.ui.components.animateOrJumpToItem
import com.dmonlab.channeler.ui.components.formatDateTime
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppSettings
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import com.dmonlab.channeler.ui.theme.LocalAppTextStyles
import com.dmonlab.channeler.ui.media.MediaDownloadViewModel
import com.dmonlab.channeler.ui.media.MediaViewerRequest
import com.dmonlab.channeler.ui.media.MediaViewerThreadSyncEffect
import com.dmonlab.channeler.ui.media.ThreadMediaDownloadBar
import com.dmonlab.channeler.ui.navigation.LocalShellChromeInsets
import com.dmonlab.channeler.ui.thread.FilteredPostPlaceholder
import com.dmonlab.channeler.ui.thread.ThreadFilterBanner
import com.dmonlab.channeler.ui.thread.ThreadPostCard
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ArchivedThreadRoute(
    boardCode: String,
    threadId: Long,
    downloadViewModel: MediaDownloadViewModel,
    onBack: () -> Unit,
    onMediaClick: (MediaViewerRequest) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ArchivedThreadViewModel = viewModel(
        key = "archive_thread_${boardCode}_$threadId",
        factory = ArchivedThreadViewModel.factory(boardCode, threadId),
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val batchDownloadState by downloadViewModel.batchState.collectAsStateWithLifecycle()

    ArchivedThreadScreen(
        uiState = uiState,
        batchDownloadState = batchDownloadState,
        onBack = onBack,
        onMediaClick = onMediaClick,
        onRevealPost = viewModel::revealPost,
        onDownloadAll = { mediaItems ->
            downloadViewModel.downloadAll(mediaItems.map { item -> item.toDownloadRequest() })
        },
        onCancelDownloadAll = downloadViewModel::cancelBatch,
        onRetryFailedDownloads = downloadViewModel::retryFailedBatch,
        onSavePosition = viewModel::saveReadPosition,
        modifier = modifier,
    )
}

@OptIn(FlowPreview::class)
@Composable
fun ArchivedThreadScreen(
    uiState: ArchivedThreadUiState,
    batchDownloadState: BatchDownloadState,
    onBack: () -> Unit,
    onMediaClick: (MediaViewerRequest) -> Unit,
    onRevealPost: (Long) -> Unit,
    onDownloadAll: (List<ThreadMediaItem>) -> Unit,
    onCancelDownloadAll: () -> Unit,
    onRetryFailedDownloads: () -> Unit,
    modifier: Modifier = Modifier,
    onSavePosition: (Int) -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current
    val motionSpecs = LocalMotionSpecs.current
    val chrome = LocalShellChromeInsets.current
    var highlightedPostId by remember { mutableStateOf<Long?>(null) }
    var pendingScrollPostId by remember { mutableStateOf<Long?>(null) }
    var restoredPosition by remember { mutableStateOf(false) }
    val currentOnSavePosition by rememberUpdatedState(onSavePosition)

    LaunchedEffect(highlightedPostId) {
        val id = highlightedPostId
        if (id != null) {
            delay(2_500L)
            if (highlightedPostId == id) {
                highlightedPostId = null
            }
        }
    }

    val thread = uiState.chanThread
    val filteredPosts = uiState.filteredPosts
    val blurMediaPreviews = LocalAppSettings.current.blurNsfwMediaPreviews && uiState.isNsfwBoard

    // Restore the saved read position once the archived post list is available.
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

    // Persist the read position as the user scrolls.
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .debounce(400)
            .collect { index ->
                if (restoredPosition) currentOnSavePosition(index)
            }
    }

    val mediaItems = remember(thread, filteredPosts, uiState.media) {
        if (thread == null) {
            emptyList()
        } else {
            val visiblePosts = ThreadFilterResolver.visiblePosts(filteredPosts)
            ThreadMediaList.fromPosts(
                boardCode = uiState.boardCode,
                threadId = uiState.threadId,
                posts = visiblePosts,
            ).map { item ->
                val saved = uiState.media.findSavedMedia(item.postId, item.attachment)
                if (saved != null) item.copy(localUri = saved.contentUri) else item
            }
        }
    }
    val mediaHeaderCount = if (mediaItems.isNotEmpty()) 1 else 0
    val filterHeaderCount = if (filteredPosts.any { post ->
            post.state == PostFilterState.HIDDEN || post.state == PostFilterState.COLLAPSED
        }
    ) {
        1
    } else {
        0
    }
    // The archived thread header is always the first LazyColumn item.
    val headerItemCount = 1 + mediaHeaderCount + filterHeaderCount

    MediaViewerThreadSyncEffect(
        listState = listState,
        boardCode = uiState.boardCode,
        threadId = uiState.threadId,
        filteredPosts = filteredPosts,
        headerItemCount = headerItemCount,
    )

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
                // No saved content to jump to.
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

    val archivedThread = uiState.thread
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

            archivedThread == null -> EmptyState(
                icon = Icons.Filled.Info,
                title = stringResource(R.string.archives_thread_not_found_title),
                message = stringResource(R.string.archives_thread_not_found_message),
                actionLabel = stringResource(R.string.action_back),
                onAction = onBack,
                modifier = Modifier.padding(top = chrome.top, bottom = chrome.bottom),
            )

            thread == null -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = chrome.top, bottom = chrome.bottom),
            ) {
                ArchivedThreadHeader(
                    thread = archivedThread,
                    postCount = uiState.posts.size,
                    savedMediaCount = uiState.media.size,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
                EmptyState(
                    icon = Icons.Filled.Info,
                    title = stringResource(R.string.archives_thread_not_found_title),
                    message = stringResource(R.string.archives_thread_no_posts),
                    modifier = Modifier.weight(1f),
                )
            }

            else -> {
                val hiddenCount = filteredPosts.count { it.isHidden }
                val collapsedCount = filteredPosts.count { it.isCollapsed }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = chrome.top + 8.dp,
                        bottom = chrome.scrollContentBottomPadding(96.dp),
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "archive_header") {
                        ArchivedThreadHeader(
                            thread = archivedThread,
                            postCount = uiState.posts.size,
                            savedMediaCount = uiState.media.size,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                    if (mediaItems.isNotEmpty()) {
                                item(key = "archive_media_actions") {
                                    ThreadMediaDownloadBar(
                                        mediaCount = mediaItems.size,
                                        batchState = batchDownloadState,
                                        threadId = uiState.threadId,
                                        onDownloadAll = { onDownloadAll(mediaItems) },
                                        onCancel = onCancelDownloadAll,
                                        onRetryFailed = onRetryFailedDownloads,
                                    )
                                }
                            }
                            if (hiddenCount + collapsedCount > 0) {
                                item(key = "archive_filter_banner") {
                                    ThreadFilterBanner(
                                        hiddenCount = hiddenCount,
                                        collapsedCount = collapsedCount,
                                    )
                                }
                            }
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
                                    PostFilterState.HIDDEN, PostFilterState.COLLAPSED ->
                                        FilteredPostPlaceholder(
                                            post = post,
                                            isHidden = filtered.verdict.isHidden,
                                            ruleNames = filtered.matchedRuleNames,
                                            onReveal = { onRevealPost(post.postId) },
                                        )

                                    PostFilterState.NORMAL, PostFilterState.HIGHLIGHTED ->
                                        ThreadPostCard(
                                            post = post,
                                            isHighlighted = post.postId == highlightedPostId,
                                            isFilterHighlighted = filtered.state == PostFilterState.HIGHLIGHTED,
                                            filterRuleNames = filtered.matchedRuleNames,
                                            isRevealed = filtered.isRevealed,
                                            localMediaUri = uiState.media
                                                .findSavedMedia(post.postId, post.attachment)
                                                ?.contentUri,
                                            blurMediaPreview = blurMediaPreviews,
                                            onQuoteClick = onQuoteClick,
                                            onMediaClick = { attachment ->
                                                val index = ThreadMediaList.findIndex(
                                                    items = mediaItems,
                                                    postId = post.postId,
                                                    attachment = attachment,
                                                )
                                                val request = if (index >= 0) {
                                                    MediaViewerRequest.fromThread(
                                                        thread,
                                                        mediaItems,
                                                        index,
                                                    )
                                                } else {
                                                    null
                                                }
                                                val saved = uiState.media.findSavedMedia(
                                                    post.postId,
                                                    attachment,
                                                )
                                                val fallbackItem = ThreadMediaItem(
                                                    boardCode = uiState.boardCode,
                                                    threadId = uiState.threadId,
                                                    postId = post.postId,
                                                    attachment = attachment,
                                                    indexInThread = 0,
                                                    localUri = saved?.contentUri,
                                                )
                                                onMediaClick(
                                                    request ?: MediaViewerRequest.fromItem(fallbackItem),
                                                )
                                            },
                                        )
                                }
                            }
                    item(key = "archive_footer") {
                        ArchivedThreadFooter(postCount = uiState.posts.size)
                    }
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
    }
}

@Composable
private fun ArchivedThreadHeader(
    thread: ArchivedThread,
    postCount: Int,
    savedMediaCount: Int,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val styles = LocalAppTextStyles.current
    ExpressiveCard(
        modifier = modifier.fillMaxWidth(),
        shape = ExpressiveShapes.card,
        containerColor = scheme.surfaceContainerLow,
        accentBorder = thread.status == ArchivedThreadStatus.ACTIVE,
        accentIntensity = 0.55f,
        contentPadding = PaddingValues(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(
                        R.string.archives_thread_title,
                        thread.boardCode,
                        thread.threadId,
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                ArchiveStatusChip(status = thread.status)
            }
            Text(
                text = stringResource(
                    R.string.archives_thread_offline_header,
                    postCount,
                    savedMediaCount,
                ),
                style = styles.metadata,
                color = scheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (thread.lastActivityMillis > 0L) {
                Text(
                    text = stringResource(
                        R.string.archives_last_sync,
                        formatDateTime(thread.lastActivityMillis),
                    ),
                    style = styles.metadata,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ArchiveStatusChip(status: ArchivedThreadStatus) {
    val scheme = MaterialTheme.colorScheme
    val (textRes, container, content) = when (status) {
        ArchivedThreadStatus.ACTIVE -> Triple(
            R.string.archives_status_active,
            scheme.primaryContainer,
            scheme.onPrimaryContainer,
        )

        ArchivedThreadStatus.ARCHIVED_404 -> Triple(
            R.string.archives_status_archived_404,
            scheme.errorContainer,
            scheme.onErrorContainer,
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

@Composable
private fun ArchivedThreadFooter(postCount: Int) {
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
            Text(
                text = stringResource(R.string.archives_thread_footer, postCount),
                style = LocalAppTextStyles.current.metadata,
            )
        }
    }
}
