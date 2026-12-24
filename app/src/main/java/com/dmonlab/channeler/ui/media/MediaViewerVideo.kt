package com.dmonlab.channeler.ui.media

import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.media.ThumbnailAspectPolicy
import com.dmonlab.channeler.data.media.ThreadMediaItem
import com.dmonlab.channeler.ui.components.ChannelerTonalButton
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.FrostedSurface
import com.dmonlab.channeler.ui.theme.LocalAppSettings
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import kotlinx.coroutines.delay

/**
 * WebM/MP4 page.
 *
 * The active page and its immediate neighbors ([shouldPreload]) keep a prepared
 * [ExoPlayer] alive, so swiping onto a video never creates a player, starts a network
 * request or buffers mid-gesture. Only the active, settled page is allowed to play;
 * preloaded neighbors stay paused. Pages outside the preload window show a lightweight
 * thumbnail placeholder and release their player when they leave composition. `ON_STOP`
 * pauses playback so backgrounding never keeps audio/video running.
 */
@Composable
fun MediaVideoPage(
    item: ThreadMediaItem,
    isActive: Boolean,
    isSettled: Boolean,
    shouldPreload: Boolean = false,
    modifier: Modifier = Modifier,
    isSharedTarget: Boolean = true,
    isMuted: Boolean = true,
    controlsVisible: Boolean = true,
    onToggleControls: () -> Unit = {},
    onZoomChanged: (Boolean) -> Unit = {},
    controlsState: MediaVideoControlsState? = null,
) {
    val zoomState = rememberMediaZoomState(item.playbackUrl)
    val motion = LocalMotionSpecs.current
    // Reset zoom/pan when leaving the active page or returning to it.
    LaunchedEffect(isActive) {
        zoomState.reset()
    }
    val mediaViewerOpen = LocalMediaViewerOpen.current
    LaunchedEffect(mediaViewerOpen) {
        if (!mediaViewerOpen) {
            zoomState.animateReset(motion.fade(MEDIA_VIEWER_TRANSITION_MILLIS))
        }
    }
    // Report zoom changes so the pager can stop switching pages while zoomed.
    val currentOnZoomChanged by rememberUpdatedState(onZoomChanged)
    LaunchedEffect(isActive, zoomState.isZoomed) {
        if (isActive) currentOnZoomChanged(zoomState.isZoomed)
    }
    if (!isActive && !shouldPreload) {
        InactiveVideoPlaceholder(item = item, modifier = modifier)
        return
    }
    VideoPlayerContent(
        item = item,
        isActive = isActive,
        isSettled = isSettled,
        isMuted = isMuted,
        controlsVisible = controlsVisible,
        onToggleControls = onToggleControls,
        controlsState = controlsState,
        zoomState = zoomState,
        isSharedTarget = isSharedTarget,
        modifier = modifier,
    )
}

@Composable
private fun InactiveVideoPlaceholder(
    item: ThreadMediaItem,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(item.thumbnailUrl)
                .crossfade(true)
                .build(),
            contentDescription = item.fileName,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
            loading = {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(scheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = scheme.primary,
                            strokeWidth = 2.dp,
                        )
                    }
                }
            },
            error = {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(scheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = scheme.error,
                        )
                    }
                }
            },
        )
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(scheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = scheme.onSurface,
            )
        }
    }
}

@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
@Composable
private fun VideoPlayerContent(
    item: ThreadMediaItem,
    isActive: Boolean,
    isSettled: Boolean,
    isMuted: Boolean,
    controlsVisible: Boolean,
    onToggleControls: () -> Unit,
    controlsState: MediaVideoControlsState?,
    zoomState: MediaZoomState,
    modifier: Modifier = Modifier,
    isSharedTarget: Boolean = true,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val source = item.playbackUrl
    val thumbnailSource = item.thumbnailUrl
    val scheme = MaterialTheme.colorScheme
    val currentOnToggleControls by rememberUpdatedState(onToggleControls)
    val currentControlsVisible by rememberUpdatedState(controlsVisible)
    val currentIsActive by rememberUpdatedState(isActive)
    val sharedKey = remember(item) { MediaTransitionKey.from(item) }
    val shareBoundsEnabled = ThumbnailAspectPolicy.shouldMorphSharedBounds(
        sourceAspectRatio = ThumbnailAspectPolicy.sourceAspectRatio(
            item.attachment,
            LocalAppSettings.current.thumbnailAspectMode,
        ),
        targetAspectRatio = ThumbnailAspectPolicy.targetAspectRatio(
            item.attachment,
            fallback = 16f / 9f,
        ),
    )
    val thumbnailRequest = remember(context, thumbnailSource, sharedKey) {
        ImageRequest.Builder(context)
            .data(thumbnailSource)
            .memoryCacheKey(sharedKey.cacheKey)
            .placeholderMemoryCacheKey(sharedKey.cacheKey)
            .crossfade(true)
            .build()
    }

    val exoPlayer = remember(source) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = if (isMuted) 0f else 1f
            setMediaItem(
                MediaItem.Builder()
                    .setUri(source)
                    .setMimeType(item.mimeType)
                    .build(),
            )
            prepare()
        }
    }

    // Keep the player's volume in sync with viewer-session mute state (including when
    // the page is recreated while muted/unmuted).
    LaunchedEffect(exoPlayer, isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    var userPaused by remember(source) { mutableStateOf(false) }
    var isPlaying by remember(source) { mutableStateOf(false) }
    var playbackState by remember(source) { mutableStateOf(Player.STATE_IDLE) }
    var playerError by remember(source) { mutableStateOf<PlaybackException?>(null) }
    var durationMs by remember(source) { mutableStateOf(0L) }
    var positionMs by remember(source) { mutableStateOf(0L) }
    var isScrubbing by remember(source) { mutableStateOf(false) }
    var scrubPositionMs by remember(source) { mutableStateOf(0L) }
    var wasPlayingBeforeStop by remember(source) { mutableStateOf(false) }
    var hasRenderedFirstFrame by remember(source) { mutableStateOf(false) }
    var videoAspectRatio by remember(source) {
        mutableStateOf(mediaAspectRatio(item, fallback = 16f / 9f))
    }

    // Release the player as soon as this page leaves composition (dismiss/exit or once
    // it is no longer an active/preloaded neighbor of the settled page).
    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                playbackState = state
                if (state == Player.STATE_READY) {
                    playerError = null
                    val duration = exoPlayer.duration
                    if (duration != C.TIME_UNSET && duration > 0L) {
                        durationMs = duration
                    }
                }
            }

            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
            }

            override fun onPlayerError(error: PlaybackException) {
                playerError = error
                playbackState = Player.STATE_IDLE
                isPlaying = false
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    val ratio = videoSize.width * videoSize.pixelWidthHeightRatio /
                        videoSize.height
                    if (ratio > 0f) {
                        videoAspectRatio = ratio
                    }
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    // Pause on ON_STOP (app backgrounded) and resume only if playback was running.
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    wasPlayingBeforeStop = exoPlayer.playWhenReady
                    exoPlayer.pause()
                }

                Lifecycle.Event.ON_START -> {
                    if (
                        wasPlayingBeforeStop &&
                        currentIsActive &&
                        !userPaused &&
                        playerError == null
                    ) {
                        exoPlayer.play()
                    }
                }

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Drive play/pause from page focus (active + settled in pager) and explicit user
    // pause. Preloaded neighbor players stay prepared but paused until swiped onto.
    LaunchedEffect(exoPlayer, isActive, isSettled, userPaused, playerError) {
        if (isActive && playerError == null && isSettled && !userPaused) {
            exoPlayer.play()
        } else {
            exoPlayer.pause()
        }
    }

    // Poll playback position for the scrubber only while the controls are visible and the
    // video is actually advancing, so a hidden or paused player never emits redundant
    // state that would drive pointless recomposition.
    LaunchedEffect(exoPlayer) {
        while (true) {
            if (currentIsActive && currentControlsVisible && isPlaying && !isScrubbing) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                val duration = exoPlayer.duration
                if (duration != C.TIME_UNSET && duration > 0L) {
                    durationMs = duration
                }
            }
            delay(250L)
        }
    }

    fun retryPlayback() {
        playerError = null
        userPaused = false
        exoPlayer.prepare()
        exoPlayer.play()
    }

    // Publish the active player's state to the viewport-anchored controls overlay.
    // Neighbor pages are preloaded but stay silent so they never overwrite the active
    // page's controls while the user is still swiping.
    if (controlsState != null && isActive) {
        val publishedIsPlaying = isPlaying
        val publishedHasError = playerError != null
        val publishedPositionMs = positionMs
        val publishedDurationMs = durationMs
        val publishedIsScrubbing = isScrubbing
        val publishedScrubPositionMs = scrubPositionMs
        SideEffect {
            controlsState.publish(
                source = source,
                isPlaying = publishedIsPlaying,
                hasError = publishedHasError,
                positionMs = publishedPositionMs,
                durationMs = publishedDurationMs,
                isScrubbing = publishedIsScrubbing,
                scrubPositionMs = publishedScrubPositionMs,
                onTogglePlay = {
                    if (playerError != null) {
                        retryPlayback()
                    } else if (isPlaying) {
                        userPaused = true
                        exoPlayer.pause()
                    } else {
                        userPaused = false
                        if (playbackState == Player.STATE_IDLE ||
                            playbackState == Player.STATE_ENDED
                        ) {
                            exoPlayer.prepare()
                        }
                        exoPlayer.play()
                    }
                },
                onRetry = { retryPlayback() },
                onScrubStart = { target ->
                    isScrubbing = true
                    scrubPositionMs = target
                    positionMs = target
                },
                onScrubMove = { target ->
                    scrubPositionMs = target
                    positionMs = target
                },
                onScrubFinish = { target ->
                    exoPlayer.seekTo(target)
                    positionMs = target
                    isScrubbing = false
                },
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { zoomState.onContainerSizeChanged(it) },
            contentAlignment = Alignment.Center,
        ) {
            val containerWidth = maxWidth
            val containerHeight = maxHeight
            val containerRatio = if (containerHeight > 0.dp) {
                containerWidth / containerHeight
            } else {
                16f / 9f
            }
            val videoWidth: Dp
            val videoHeight: Dp
            if (videoAspectRatio >= containerRatio) {
                videoWidth = containerWidth
                videoHeight = containerWidth / videoAspectRatio
            } else {
                videoHeight = containerHeight
                videoWidth = containerHeight * videoAspectRatio
            }
            // Both the TextureView and the loading thumbnail share this transform, so
            // gesture zoom/pan never changes bounds or jumps between preview and video.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .mediaZoomTransform(zoomState),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier.size(videoWidth, videoHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    // Persistent shared-element target for the thumbnail-to-viewer container
                    // transform. It sits behind the video surface, so it is covered once a
                    // frame renders but remains available for the reverse transition on exit.
                    Box(
                        modifier = Modifier
                            .then(
                                if (isSharedTarget && shareBoundsEnabled) {
                                    Modifier.mediaSharedBounds(sharedKey)
                                } else {
                                    Modifier
                                },
                            )
                            .fillMaxSize(),
                    ) {
                        AsyncImage(
                            model = thumbnailRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    AndroidView(
                        factory = { androidContext ->
                            TextureView(androidContext).also { textureView ->
                                exoPlayer.setVideoTextureView(textureView)
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            // Keep the shared thumbnail preview visible underneath until
                            // the first video frame is ready; one preview only avoids
                            // ghosting during the shared-element transition.
                            .graphicsLayer {
                                alpha = if (hasRenderedFirstFrame) 1f else 0f
                            },
                    )
                }
            }
        }
        // Transparent gesture surface above the AndroidView (so Compose reliably receives
        // touches) but below the controls/error UI, which stay unzoomed and tappable.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .mediaZoomGestures(
                    state = zoomState,
                    gestureKey = source,
                    onTap = { currentOnToggleControls() },
                ),
        )

        val error = playerError
        if (error != null && isActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(mediaViewerSafeInsets())
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                ExpressiveCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = ExpressiveShapes.cardLarge,
                    containerColor = scheme.surfaceContainerHigh,
                    contentColor = scheme.onSurface,
                    borderColor = null,
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = scheme.error,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.media_viewer_video_error_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                R.string.media_viewer_video_error_message,
                                error.errorCodeName,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        ChannelerTonalButton(onClick = { retryPlayback() }) {
                            Text(stringResource(R.string.action_retry))
                        }
                    }
                }
            }
        } else if (
            isActive &&
            (playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_IDLE)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(scheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = scheme.primary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

    }
}

/** Aspect ratio from attachment metadata so preview/video bounds match before decoding. */
private fun mediaAspectRatio(item: ThreadMediaItem, fallback: Float): Float {
    val attachment = item.attachment
    val width = attachment.width ?: attachment.thumbnailWidth
    val height = attachment.height ?: attachment.thumbnailHeight
    if (width == null || height == null || width <= 0 || height <= 0) return fallback
    val ratio = width.toFloat() / height.toFloat()
    return if (ratio.isFinite() && ratio > 0f) ratio else fallback
}
