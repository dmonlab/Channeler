package com.dmonlab.channeler.ui.media

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.media.ThreadMediaItem
import com.dmonlab.channeler.data.media.toDownloadRequest
import com.dmonlab.channeler.ui.components.ExpressiveSnackbar
import com.dmonlab.channeler.ui.components.SignaturePill
import com.dmonlab.channeler.ui.components.SignaturePillStyle
import com.dmonlab.channeler.ui.components.formatFileSize
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.FrostedSurface
import com.dmonlab.channeler.ui.theme.LocalAppSettings
import com.dmonlab.channeler.ui.theme.LocalAppTextStyles
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs

/**
 * Full-screen, immersive image/WebM viewer.
 *
 * Hosted by the app shell above the navigation graph so it covers the whole window
 * (edge-to-edge). System bars stay visible in portrait and are hidden for immersive
 * landscape viewing; they are restored on exit. Swiping
 * moves across every media attachment in the thread; the floating top bar shows post
 * number, filename, dimensions, file size, position and a Save pill, and tapping the
 * media toggles the overlays with expiring spring motion.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaViewerScreen(
    request: MediaViewerRequest,
    downloadViewModel: MediaDownloadViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onMediaViewed: (ThreadMediaItem) -> Unit = {},
    onActiveItemChanged: (ThreadMediaItem) -> Unit = {},
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val activity = remember(view) { view.context.findActivity() }
    val configuration = LocalConfiguration.current
    val hideSystemBars = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val items = remember(request) { request.mediaItems }
    val initialPage = remember(request) { request.initialIndex }
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { items.size },
    )
    val snackbarHostState = remember { SnackbarHostState() }
    val settings = LocalAppSettings.current
    val motion = LocalMotionSpecs.current
    // Session-scoped mute: persists across swipes within this viewer, and a fresh
    // session (viewer exited and reopened) starts from the Settings default.
    val muteSession = remember { MediaMuteSession(defaultMuted = settings.videoMutedByDefault) }
    val videoControlsState = remember { MediaVideoControlsState() }
    var controlsVisible by remember { mutableStateOf(true) }
    var currentPageZoomed by remember { mutableStateOf(false) }
    // The viewer's "current" page only advances once the pager settles. Reading
    // PagerState.currentPage directly would switch the top bar, active player and
    // controls at the swipe midpoint, making them jump/recompose mid-gesture. It also
    // anchors preloading so crossing the midpoint cannot kick off new work while the
    // user's finger is still moving.
    var settledPage by remember(items) {
        mutableIntStateOf(initialPage.coerceIn(0, (items.size - 1).coerceAtLeast(0)))
    }
    LaunchedEffect(pagerState, items) {
        snapshotFlow { pagerState.isScrollInProgress to pagerState.currentPage }
            .collect { (scrolling, page) ->
                if (!scrolling && items.isNotEmpty()) {
                    settledPage = page.coerceIn(0, items.lastIndex)
                }
            }
    }
    MediaViewerPreloadEffects(items = items, anchorPage = settledPage)

    val singleStates by downloadViewModel.singleStates.collectAsStateWithLifecycle()
    val singleEvent by downloadViewModel.singleEvent.collectAsStateWithLifecycle()

    val currentOnActiveItemChanged by rememberUpdatedState(onActiveItemChanged)
    // Report the page that is about to become visible when dismissing too, so a swipe
    // that is still settling still leaves the thread on the right reply.
    val dismissWithSync: () -> Unit = {
        items.getOrNull(pagerState.currentPage.coerceIn(0, (items.size - 1).coerceAtLeast(0)))
            ?.let(currentOnActiveItemChanged)
        onDismiss()
    }

    // Predictive back previews the dismissal by fading the dark backdrop and sliding the
    // viewer chrome away with the gesture. The shared-element collapse still runs on commit,
    // and a cancelled gesture springs these layers back into place.
    var backGestureActive by remember { mutableStateOf(false) }
    var backGestureProgress by remember { mutableFloatStateOf(0f) }
    val backProgress by animateFloatAsState(
        targetValue = if (backGestureActive) backGestureProgress else 0f,
        animationSpec = if (backGestureActive) {
            snap()
        } else {
            motion.fade(MEDIA_VIEWER_TRANSITION_MILLIS)
        },
        label = "mediaViewerPredictiveBack",
    )
    PredictiveBackHandler { progress ->
        backGestureActive = true
        backGestureProgress = 0f
        try {
            progress.collect { event ->
                backGestureProgress = event.progress.coerceIn(0f, 1f)
            }
            dismissWithSync()
        } catch (cancellation: kotlinx.coroutines.CancellationException) {
            backGestureActive = false
            throw cancellation
        }
    }
    val chromeShiftPx = with(LocalDensity.current) { 20.dp.toPx() }

    // Portrait keeps status/navigation bars visible for context and easy system
    // interaction; landscape hides them for an edge-to-edge, space-constrained viewing
    // experience. System bar icon colors are handled by the system automatically.
    DisposableEffect(activity, view, hideSystemBars) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousKeepScreenOn = view.keepScreenOn
        view.keepScreenOn = true
        if (controller != null) {
            if (hideSystemBars) {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            view.keepScreenOn = previousKeepScreenOn
        }
    }

    // Controls start visible and reset to visible whenever the pager settles.
    LaunchedEffect(settledPage) {
        controlsVisible = true
        currentPageZoomed = false
    }
    // Mark each settled media page as viewed (persisted reading history) and keep the
    // thread behind the viewer on the matching reply when that setting is enabled.
    LaunchedEffect(settledPage) {
        val item = items.getOrNull(settledPage) ?: return@LaunchedEffect
        onMediaViewed(item)
        currentOnActiveItemChanged(item)
    }
    val viewerInsets = mediaViewerSafeInsets()

    LaunchedEffect(singleEvent?.id) {
        val event = singleEvent ?: return@LaunchedEffect
        downloadViewModel.consumeSingleEvent(event.id)
        val message = when (event.kind) {
            SingleDownloadEventKind.SUCCESS ->
                resources.getString(R.string.media_download_saved, event.fileName)

            SingleDownloadEventKind.FAILURE ->
                resources.getString(
                    R.string.media_download_failed,
                    event.fileName,
                    event.message.orEmpty(),
                )

            SingleDownloadEventKind.SKIPPED -> {
                val reason = event.message
                if (reason.isNullOrBlank()) {
                    resources.getString(R.string.media_download_skipped, event.fileName)
                } else {
                    resources.getString(
                        R.string.media_download_skipped_reason,
                        event.fileName,
                        reason,
                    )
                }
            }
        }
        snackbarHostState.showSnackbar(message)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                MediaViewerLayout.ViewerBackdropColor.copy(
                    alpha = (1f - backProgress * 0.75f).coerceIn(0f, 1f),
                ),
            ),
    ) {
        if (items.isNotEmpty()) {
            val currentPage = settledPage.coerceIn(0, items.lastIndex)

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = !currentPageZoomed,
                beyondViewportPageCount = 1,
            ) { page ->
                val item = items[page]
                val isActive = currentPage == page
                val isSettled = !pagerState.isScrollInProgress
                when {
                    item.isVideo -> MediaVideoPage(
                        item = item,
                        isActive = isActive,
                        isSettled = isSettled,
                        isSharedTarget = page == currentPage,
                        shouldPreload = MediaPreloadPolicy.shouldPreloadVideo(
                            page = page,
                            itemCount = items.size,
                            anchorPage = settledPage,
                        ),
                        isMuted = muteSession.isMuted,
                        controlsVisible = controlsVisible,
                        onToggleControls = { controlsVisible = !controlsVisible },
                        onZoomChanged = { zoomed ->
                            if (page == currentPage) currentPageZoomed = zoomed
                        },
                        controlsState = videoControlsState,
                        modifier = Modifier.fillMaxSize(),
                    )

                    else -> MediaImagePage(
                        item = item,
                        isActive = isActive,
                        isSharedTarget = page == currentPage,
                        onTap = { controlsVisible = !controlsVisible },
                        onZoomChanged = { zoomed ->
                            if (page == currentPage) currentPageZoomed = zoomed
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            val currentItem = items[currentPage]
            val singleState = singleStates[currentItem.mediaUrl]
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(motion.fade()) + slideInVertically(
                    initialOffsetY = { -it / 3 },
                    animationSpec = motion.emphasized(),
                ),
                exit = fadeOut(motion.fade()) + slideOutVertically(
                    targetOffsetY = { -it / 3 },
                    animationSpec = motion.emphasized(),
                ),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        alpha = 1f - backProgress
                        translationY = -chromeShiftPx * backProgress
                    },
            ) {
                MediaViewerTopBar(
                    item = currentItem,
                    index = currentPage,
                    total = items.size,
                    singleState = singleState,
                    onClose = dismissWithSync,
                    onSave = { downloadViewModel.downloadSingle(currentItem.toDownloadRequest()) },
                )
            }

            // Bottom video controls are viewport-anchored chrome too: only the media
            // pages scroll under them, and their contents switch once the pager settles.
            AnimatedVisibility(
                visible = controlsVisible && currentItem.isVideo,
                enter = fadeIn(motion.fade()) + slideInVertically(
                    initialOffsetY = { it / 3 },
                    animationSpec = motion.emphasized(),
                ),
                exit = fadeOut(motion.fade()) + slideOutVertically(
                    targetOffsetY = { it / 3 },
                    animationSpec = motion.emphasized(),
                ),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer {
                        alpha = 1f - backProgress
                        translationY = chromeShiftPx * backProgress
                    },
            ) {
                MediaVideoControlsOverlay(
                    state = videoControlsState,
                    isMuted = muteSession.isMuted,
                    onToggleMute = { muteSession.toggle() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(
                    viewerInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                )
                .padding(bottom = MediaViewerLayout.snackbarBottomPadding()),
        ) { data ->
            ExpressiveSnackbar(data = data)
        }
    }
}

@Composable
private fun MediaViewerTopBar(
    item: ThreadMediaItem,
    index: Int,
    total: Int,
    singleState: SingleDownloadUiState?,
    onClose: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val attachment = item.attachment
    val dimensionText = if (attachment.width != null && attachment.height != null) {
        "${attachment.width}×${attachment.height}"
    } else {
        null
    }
    val sizeText = formatFileSize(attachment.fileSizeBytes)
    val metaLine = listOfNotNull(
        stringResource(R.string.media_viewer_post_number, item.postId),
        dimensionText,
        sizeText,
        stringResource(R.string.media_viewer_index, index + 1, total),
    ).joinToString(" · ")
    val styles = LocalAppTextStyles.current
    val scheme = MaterialTheme.colorScheme
    val viewerInsets = mediaViewerSafeInsets()
    val status = singleState?.status

    val statusText = when (status) {
        SingleDownloadStatus.IN_PROGRESS -> singleState.progress?.let { progress ->
            stringResource(
                R.string.media_download_progress_percent,
                (progress * 100f).toInt(),
            )
        } ?: stringResource(R.string.media_download_in_progress)

        SingleDownloadStatus.SUCCESS -> stringResource(R.string.media_download_saved_short)
        SingleDownloadStatus.FAILED -> stringResource(R.string.media_download_failed_short)
        SingleDownloadStatus.SKIPPED -> stringResource(R.string.media_download_skipped_short)
        null -> null
    }
    val statusColor = when (status) {
        SingleDownloadStatus.FAILED -> scheme.error
        SingleDownloadStatus.SUCCESS -> scheme.secondary
        else -> scheme.onSurfaceVariant
    }
    // IN_PROGRESS stays visually enabled; loading blocks duplicate taps in SignaturePill.
    val saveEnabled = status != SingleDownloadStatus.SUCCESS
    val saveLabel = when (status) {
        SingleDownloadStatus.IN_PROGRESS -> stringResource(R.string.media_download_in_progress)
        SingleDownloadStatus.SUCCESS -> stringResource(R.string.media_download_saved_short)
        else -> stringResource(R.string.media_download_button)
    }
    val saveIcon = if (status == SingleDownloadStatus.SUCCESS) {
        Icons.Filled.Check
    } else {
        MediaIcons.Download
    }
    val showInfoStatus = statusText != null && status != SingleDownloadStatus.SUCCESS

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                viewerInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        FrostedSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveShapes.cardLarge,
            containerColor = scheme.surfaceContainerHigh,
            contentColor = scheme.onSurface,
            borderColor = null,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.media_viewer_close),
                        tint = scheme.onSurface,
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp),
                ) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = metaLine,
                        style = styles.metadata,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (showInfoStatus && statusText != null) {
                        Text(
                            text = statusText,
                            style = styles.metadata,
                            color = statusColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                SignaturePill(
                    text = saveLabel,
                    onClick = onSave,
                    enabled = saveEnabled,
                    style = SignaturePillStyle.SOLID,
                    icon = saveIcon,
                    loading = status == SingleDownloadStatus.IN_PROGRESS,
                    loadingProgress = if (status == SingleDownloadStatus.IN_PROGRESS) {
                        singleState.progress
                    } else {
                        null
                    },
                )
            }
        }
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
