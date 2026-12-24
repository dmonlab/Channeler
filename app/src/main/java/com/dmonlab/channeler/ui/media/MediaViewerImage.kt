package com.dmonlab.channeler.ui.media

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.media.HighQualityPreviewPolicy
import com.dmonlab.channeler.data.media.ThumbnailAspectPolicy
import com.dmonlab.channeler.data.media.ThreadMediaItem
import com.dmonlab.channeler.ui.theme.LocalAppSettings
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs

/**
 * Full-screen image page with pinch-to-zoom, panning and double-tap zoom/reset.
 *
 * The low-resolution thread thumbnail is drawn underneath the full-resolution image
 * until the latter has loaded, using the same bounds and transform so loading never
 * changes the image's extent. When the image is at 1x a single-finger drag is *not*
 * consumed, so the parent `HorizontalPager` keeps swiping between attachments. Once
 * zoomed in, drags pan the zoomed image instead.
 */
@Composable
fun MediaImagePage(
    item: ThreadMediaItem,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    isSharedTarget: Boolean = true,
    onTap: () -> Unit = {},
    onZoomChanged: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val source = item.playbackUrl
    val thumbnailSource = item.thumbnailUrl
    val motion = LocalMotionSpecs.current
    val zoomState = rememberMediaZoomState(source)
    var fullImageReady by remember(source) { mutableStateOf(false) }
    val sharedKey = remember(item) { MediaTransitionKey.from(item) }
    val settings = LocalAppSettings.current
    val targetAspectRatio = ThumbnailAspectPolicy.targetAspectRatio(item.attachment)
    val sourceAspectRatio = ThumbnailAspectPolicy.sourceAspectRatio(
        item.attachment,
        settings.thumbnailAspectMode,
    )
    val sharedBoundsEnabled = isSharedTarget && ThumbnailAspectPolicy.shouldMorphSharedBounds(
        sourceAspectRatio = sourceAspectRatio,
        targetAspectRatio = targetAspectRatio,
    )
    val highQualityPreview = settings.highQualityImagePreviews &&
        HighQualityPreviewPolicy.allows(item.attachment)
    val fullImageRequest = remember(context, source, sharedKey, highQualityPreview) {
        ImageRequest.Builder(context)
            .data(source)
            .apply {
                // When the in-thread preview loaded the original still image, reuse that
                // same decoded image instead of fetching it again for the viewer. Keep
                // this separate from the low-resolution preview cache key so the
                // thumbnail can never be mistaken for the full image.
                if (highQualityPreview) memoryCacheKey(sharedKey.highQualityCacheKey)
            }
            .crossfade(true)
            .build()
    }
    val thumbnailRequest = remember(context, thumbnailSource, sharedKey) {
        ImageRequest.Builder(context)
            .data(thumbnailSource)
            .memoryCacheKey(sharedKey.cacheKey)
            .placeholderMemoryCacheKey(sharedKey.cacheKey)
            .crossfade(true)
            .build()
    }

    // Reset zoom/pan when leaving the active page or returning to it.
    LaunchedEffect(isActive) {
        zoomState.reset()
    }
    // Unzoom smoothly during dismissal so the collapsing shared-element preview
    // matches the restored thumbnail instead of snapping at the end.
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { zoomState.onContainerSizeChanged(it) }
            .mediaZoomGestures(
                state = zoomState,
                gestureKey = source,
                onTap = onTap,
            ),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            val (fittedWidth, fittedHeight) = ThumbnailAspectPolicy.fitAspectSize(
                containerWidth = maxWidth.value,
                containerHeight = maxHeight.value,
                aspectRatio = targetAspectRatio,
            )
            Box(
                modifier = Modifier
                    .then(
                        if (sharedBoundsEnabled) {
                            Modifier.mediaSharedBounds(sharedKey)
                        } else {
                            Modifier
                        },
                    )
                    .size(fittedWidth.dp, fittedHeight.dp)
                    .mediaZoomTransform(zoomState),
                contentAlignment = Alignment.Center,
            ) {
                // Low-res preview in the same bounds/transform as the full image. It appears
                // immediately (often from Coil's memory cache) and fades out once the full
                // resolution image has loaded, so zoom/pan and bounds never jump.
                AnimatedVisibility(
                    visible = !fullImageReady,
                    enter = EnterTransition.None,
                    exit = fadeOut(motion.fade()),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    AsyncImage(
                        model = thumbnailRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                SubcomposeAsyncImage(
                    model = fullImageRequest,
                    contentDescription = item.fileName,
                    contentScale = ContentScale.Fit,
                    onSuccess = { fullImageReady = true },
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                        }
                    },
                    error = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                modifier = Modifier
                                    .windowInsetsPadding(mediaViewerSafeInsets())
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = Color.White,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.media_viewer_image_error_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.media_viewer_image_error_message),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    },
                )
            }
        }
    }
}
