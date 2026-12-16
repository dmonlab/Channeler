package com.dmonlab.channeler.ui.media

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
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
import com.dmonlab.channeler.ui.components.formatFileSize
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.FrostedSurface
import com.dmonlab.channeler.ui.theme.LocalAppSettings
import com.dmonlab.channeler.ui.theme.LocalAppTextStyles
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import com.dmonlab.channeler.ui.theme.LocalSurfaceEffects
import com.dmonlab.channeler.ui.theme.ambientAccentBorder

/**
 * Full-screen, immersive image/WebM viewer.
 *
 * Hosted by the app shell above the navigation graph so it covers the whole window
 * (edge-to-edge), hides the system bars while open, and restores them on exit. Swiping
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
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(view) { view.context.findActivity() }

    val items = remember(request) { request.mediaItems }
    val initialPage = remember(request) { request.initialIndex }
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { items.size },
    )
    val snackbarHostState = remember { SnackbarHostState() }
    val settings = LocalAppSettings.current
    val motion = LocalMotionSpecs.current
    val surfaceEffects = LocalSurfaceEffects.current
    // Session-scoped mute: persists across swipes within this viewer, and a fresh
    // session (viewer exited and reopened) starts from the Settings default.
    val muteSession = remember { MediaMuteSession(defaultMuted = settings.videoMutedByDefault) }
    var controlsVisible by remember { mutableStateOf(true) }

    val singleStates by downloadViewModel.singleStates.collectAsStateWithLifecycle()
    val singleEvent by downloadViewModel.singleEvent.collectAsStateWithLifecycle()

    BackHandler(onBack = onDismiss)

    // Immersive mode: hide system bars while viewing, restore them on exit.
    DisposableEffect(activity, view) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        val previousKeepScreenOn = view.keepScreenOn
        view.keepScreenOn = true
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            view.keepScreenOn = previousKeepScreenOn
        }
    }

    // Fade/scale entry from the tapped thumbnail toward the full-screen page.
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    LaunchedEffect(pagerState.currentPage) { controlsVisible = true }
    // Mark each settled media page as viewed (persisted reading history).
    LaunchedEffect(pagerState.currentPage) {
        val item = items.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
        onMediaViewed(item)
    }
    val entryAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = motion.fade(),
        label = "mediaViewerAlpha",
    )
    val entryScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.94f,
        animationSpec = motion.emphasized(),
        label = "mediaViewerScale",
    )
    val viewerInsets = mediaViewerSafeInsets()

    LaunchedEffect(singleEvent?.id) {
        val event = singleEvent ?: return@LaunchedEffect
        downloadViewModel.consumeSingleEvent(event.id)
        val message = when (event.kind) {
            SingleDownloadEventKind.SUCCESS ->
                context.getString(R.string.media_download_saved, event.fileName)

            SingleDownloadEventKind.FAILURE ->
                context.getString(
                    R.string.media_download_failed,
                    event.fileName,
                    event.message.orEmpty(),
                )

            SingleDownloadEventKind.SKIPPED -> {
                val reason = event.message
                if (reason.isNullOrBlank()) {
                    context.getString(R.string.media_download_skipped, event.fileName)
                } else {
                    context.getString(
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
            .graphicsLayer {
                alpha = entryAlpha
                scaleX = entryScale
                scaleY = entryScale
            }
            .background(
                Color.Black.copy(
                    alpha = MediaViewerLayout.viewerBackdropAlpha(surfaceEffects.blurEnabled),
                ),
            ),
    ) {
        if (items.isNotEmpty()) {
            val currentPage = pagerState.currentPage.coerceIn(0, items.lastIndex)

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondBoundsPageCount = 1,
            ) { page ->
                val item = items[page]
                val isActive = currentPage == page
                val isSettled = !pagerState.isScrollInProgress
                when {
                    item.isVideo -> MediaVideoPage(
                        item = item,
                        isActive = isActive,
                        isSettled = isSettled,
                        isMuted = muteSession.isMuted,
                        onToggleMute = { muteSession.toggle() },
                        controlsVisible = controlsVisible,
                        onToggleControls = { controlsVisible = !controlsVisible },
                        modifier = Modifier.fillMaxSize(),
                    )

                    else -> MediaImagePage(
                        item = item,
                        isActive = isActive,
                        onTap = { controlsVisible = !controlsVisible },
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
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                MediaViewerTopBar(
                    item = currentItem,
                    index = currentPage,
                    total = items.size,
                    singleState = singleState,
                    onClose = onDismiss,
                    onSave = { downloadViewModel.downloadSingle(currentItem.toDownloadRequest()) },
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
    val shape = ExpressiveShapes.floatingBar
    val viewerInsets = mediaViewerSafeInsets()
    val effects = LocalSurfaceEffects.current
    // The overlay bar sits over the app shell, which is frosted via content-layer blur
    // (platformBlur) gated by blurEnabled — not window backdrop blur. Key the scrim to
    // the same gate so the bar is lighter exactly when the shell behind it is blurred.
    val overlayAlpha = MediaViewerLayout.overlayScrimAlpha(effects.blurEnabled)

    val statusText = when (singleState?.status) {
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
    val statusColor = when (singleState?.status) {
        SingleDownloadStatus.FAILED -> Color(0xFFFF8A80)
        SingleDownloadStatus.SUCCESS -> Color(0xFF8CE99A)
        else -> Color.White.copy(alpha = 0.82f)
    }

    val saveEnabled = singleState?.status != SingleDownloadStatus.IN_PROGRESS &&
        singleState?.status != SingleDownloadStatus.SUCCESS
    val saveLabel = when (singleState?.status) {
        SingleDownloadStatus.SUCCESS -> stringResource(R.string.media_download_saved_short)
        else -> stringResource(R.string.media_download_button)
    }
    val showInfoStatus = statusText != null && singleState?.status != SingleDownloadStatus.SUCCESS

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
            shape = shape,
            containerColor = Color.Black.copy(alpha = overlayAlpha),
            solidContainerColor = Color.Black.copy(alpha = overlayAlpha),
            contentColor = Color.White,
            borderColor = Color.White.copy(alpha = 0.18f),
            accentBorder = true,
            accentWidth = 1.dp,
            accentIntensity = 0.6f,
            accentColors = listOf(Color.White, scheme.primary, scheme.tertiary),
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
                        tint = Color.White,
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
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = metaLine,
                        style = styles.metadata,
                        color = Color.White.copy(alpha = 0.84f),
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
                MediaViewerActionPill(
                    onClick = onSave,
                    enabled = saveEnabled,
                ) {
                    when (singleState?.status) {
                        SingleDownloadStatus.IN_PROGRESS -> {
                            val progress = singleState.progress
                            if (progress != null) {
                                CircularProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White,
                                )
                            } else {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White,
                                )
                            }
                        }

                        SingleDownloadStatus.SUCCESS -> Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = Color(0xFF8CE99A),
                            modifier = Modifier.size(18.dp),
                        )

                        else -> Icon(
                            imageVector = MediaIcons.Download,
                            contentDescription = null,
                            tint = if (singleState?.status == SingleDownloadStatus.FAILED) {
                                Color(0xFFFF8A80)
                            } else {
                                Color.White
                            },
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = saveLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Floating translucent pill used for primary media actions (Save/Download). */
@Composable
private fun MediaViewerActionPill(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = ExpressiveShapes.pill
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (enabled) {
                    Color.White.copy(alpha = 0.18f)
                } else {
                    Color.White.copy(alpha = 0.08f)
                },
            )
            .clickable(enabled = enabled, onClick = onClick)
            .ambientAccentBorder(
                shape = shape,
                active = enabled,
                width = 1.dp,
                intensity = 0.65f,
                inactiveColor = Color.White.copy(alpha = 0.22f),
                accentColors = listOf(Color.White, scheme.primary, scheme.tertiary),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = content,
        )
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
