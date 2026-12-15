package com.dmonlab.channeler.ui.media

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.graphics.Brush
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
import com.dmonlab.channeler.ui.components.formatFileSize
import com.dmonlab.channeler.ui.theme.LocalAnimationSettings
import com.dmonlab.channeler.ui.theme.LocalAppSettings

/**
 * Full-screen, immersive image/WebM viewer.
 *
 * Hosted by the app shell above the navigation graph so it covers the whole window
 * (edge-to-edge), hides the system bars while open, and restores them on exit. Swiping
 * moves across every media attachment in the thread; the top bar shows post number,
 * filename, dimensions, file size, position and a Save action.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaViewerScreen(
    request: MediaViewerRequest,
    downloadViewModel: MediaDownloadViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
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
    val animationSettings = LocalAnimationSettings.current
    // Session-scoped mute: persists across swipes within this viewer, and a fresh
    // session (viewer exited and reopened) starts from the Settings default.
    val muteSession = remember { MediaMuteSession(defaultMuted = settings.videoMutedByDefault) }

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
    val entryAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = animationSettings.durationMillis(220)),
        label = "mediaViewerAlpha",
    )
    val entryScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.94f,
        animationSpec = tween(durationMillis = animationSettings.durationMillis(220)),
        label = "mediaViewerScale",
    )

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
            .background(Color.Black),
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
                        modifier = Modifier.fillMaxSize(),
                    )

                    else -> MediaImagePage(
                        item = item,
                        isActive = isActive,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            val currentItem = items[currentPage]
            val singleState = singleStates[currentItem.mediaUrl]
            MediaViewerTopBar(
                item = currentItem,
                index = currentPage,
                total = items.size,
                singleState = singleState,
                onClose = onDismiss,
                onSave = { downloadViewModel.downloadSingle(currentItem.toDownloadRequest()) },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 96.dp),
        )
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
        else -> Color.White.copy(alpha = 0.78f)
    }

    val saveEnabled = singleState?.status != SingleDownloadStatus.IN_PROGRESS &&
        singleState?.status != SingleDownloadStatus.SUCCESS

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = 0.82f),
                        Color.Transparent,
                    ),
                ),
            )
            .statusBarsPadding()
            .displayCutoutPadding()
            .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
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
                    .padding(horizontal = 4.dp),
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
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (statusText != null) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = onSave,
                enabled = saveEnabled,
            ) {
                when (singleState?.status) {
                    SingleDownloadStatus.IN_PROGRESS -> {
                        val progress = singleState.progress
                        if (progress != null) {
                            CircularProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = Color.White,
                            )
                        } else {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = Color.White,
                            )
                        }
                    }

                    SingleDownloadStatus.SUCCESS -> Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = stringResource(R.string.media_download_saved_short),
                        tint = Color(0xFF8CE99A),
                    )

                    else -> Icon(
                        imageVector = MediaIcons.Download,
                        contentDescription = stringResource(R.string.media_download_button),
                        tint = if (singleState?.status == SingleDownloadStatus.FAILED) {
                            Color(0xFFFF8A80)
                        } else {
                            Color.White
                        },
                    )
                }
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
