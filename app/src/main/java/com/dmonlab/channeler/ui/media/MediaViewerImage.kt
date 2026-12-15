package com.dmonlab.channeler.ui.media

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.media.ThreadMediaItem

private const val MinZoom = 1f
private const val MaxZoom = 5f
private const val DoubleTapZoom = 2.5f

/**
 * Full-screen image page with pinch-to-zoom, panning and double-tap zoom/reset.
 *
 * When the image is at 1x a single-finger drag is *not* consumed, so the parent
 * `HorizontalPager` keeps swiping between attachments. Once zoomed in, drags pan the
 * zoomed image instead.
 */
@Composable
fun MediaImagePage(
    item: ThreadMediaItem,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    onTap: () -> Unit = {},
) {
    val context = LocalContext.current
    val source = item.playbackUrl
    var scale by remember(source) { mutableFloatStateOf(MinZoom) }
    var offset by remember(source) { mutableStateOf(Offset.Zero) }
    var containerSize by remember(source) { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(isActive) {
        if (!isActive) {
            scale = MinZoom
            offset = Offset.Zero
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { containerSize = it },
        contentAlignment = Alignment.Center,
    ) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(source)
                .crossfade(true)
                .build(),
            contentDescription = item.fileName,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
                .pointerInput(source) {
                    detectZoomPan(canStartGesture = { scale > MinZoom }) { centroid, pan, zoom ->
                        val newScale = (scale * zoom).coerceIn(MinZoom, MaxZoom)
                        val appliedZoom = if (scale == 0f) 1f else newScale / scale
                        val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
                        val newOffset = (centroid - center) * (1f - appliedZoom) +
                            pan + offset * appliedZoom
                        scale = newScale
                        offset = clampOffset(newOffset, newScale, containerSize)
                    }
                }
                .pointerInput(source) {
                    detectTapGestures(
                        onTap = { onTap() },
                        onDoubleTap = { tap ->
                            if (scale > MinZoom) {
                                scale = MinZoom
                                offset = Offset.Zero
                            } else {
                                val appliedZoom = DoubleTapZoom / scale
                                val center = Offset(
                                    containerSize.width / 2f,
                                    containerSize.height / 2f,
                                )
                                val newOffset = (tap - center) * (1f - appliedZoom) +
                                    offset * appliedZoom
                                scale = DoubleTapZoom
                                offset = clampOffset(newOffset, DoubleTapZoom, containerSize)
                            }
                        },
                    )
                },
            loading = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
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
                        .background(Color.Black),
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
                            color = Color.White.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            },
        )
    }
}

private fun clampOffset(offset: Offset, scale: Float, containerSize: IntSize): Offset {
    if (scale <= MinZoom || containerSize.width <= 0 || containerSize.height <= 0) {
        return Offset.Zero
    }
    val maxX = (containerSize.width * (scale - 1f)) / 2f
    val maxY = (containerSize.height * (scale - 1f)) / 2f
    return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY),
    )
}

/**
 * Pinch/pan detector that only consumes pointer events when zooming or already zoomed,
 * leaving unzoomed horizontal drags to the pager.
 */
private suspend fun PointerInputScope.detectZoomPan(
    canStartGesture: () -> Boolean,
    onGesture: (centroid: Offset, pan: Offset, zoom: Float) -> Unit,
) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var allowPan = canStartGesture()
        var multiTouch = false
        var event: PointerEvent
        do {
            event = awaitPointerEvent()
            val zoom = event.calculateZoom()
            val pan = event.calculatePan()
            if (event.changes.count { it.pressed } > 1) {
                multiTouch = true
                allowPan = true
            }
            if (multiTouch || allowPan) {
                if (zoom != 1f || pan != Offset.Zero) {
                    onGesture(event.calculateCentroid(useCurrent = false), pan, zoom)
                }
                event.changes.forEach { change ->
                    if (change.positionChanged()) {
                        change.consume()
                    }
                }
            }
        } while (event.changes.any { it.pressed })
    }
}
