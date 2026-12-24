package com.dmonlab.channeler.ui.media

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.unit.IntSize
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

internal const val MediaMinZoom = 1f
internal const val MediaMaxZoom = 5f
internal const val MediaDoubleTapZoom = 2.5f

/** Slightly zoomed images below this level magnet back to fully fit on gesture end. */
internal const val MediaMagnetSnapThreshold = 1.12f

internal fun shouldMagnetSnap(scale: Float): Boolean =
    scale > MediaMinZoom && scale <= MediaMagnetSnapThreshold

/**
 * Shared zoom/pan state for every full-screen media page (images and videos).
 *
 * The page is transformed around its center: [scale] is bounded to
 * [MediaMinZoom]..[MediaMaxZoom] and [offset] is clamped so zoomed content cannot be
 * panned completely out of view.
 */
@Stable
internal class MediaZoomState {
    var scale by mutableFloatStateOf(MediaMinZoom)
        private set

    var offset by mutableStateOf(Offset.Zero)
        private set

    var containerSize by mutableStateOf(IntSize.Zero)
        private set

    val isZoomed: Boolean
        get() = scale > MediaMinZoom

    fun onContainerSizeChanged(size: IntSize) {
        containerSize = size
        offset = if (scale > MediaMinZoom) {
            clampMediaOffset(offset, scale, size)
        } else {
            Offset.Zero
        }
    }

    fun reset() {
        scale = MediaMinZoom
        offset = Offset.Zero
    }

    /** Snaps a near-fit image back to 1x when the current gesture ends. */
    suspend fun settleAfterGesture(spec: FiniteAnimationSpec<Float>) {
        if (shouldMagnetSnap(scale)) animateReset(spec)
    }

    /** Smoothly returns to 1x while the viewer collapses back to its thumbnail. */
    suspend fun animateReset(spec: FiniteAnimationSpec<Float>) {
        val startScale = scale
        val startOffset = offset
        if (startScale == MediaMinZoom && startOffset == Offset.Zero) return
        Animatable(0f).animateTo(
            targetValue = 1f,
            animationSpec = spec,
        ) {
            val remaining = 1f - value
            scale = MediaMinZoom + (startScale - MediaMinZoom) * remaining
            offset = Offset(
                x = startOffset.x * remaining,
                y = startOffset.y * remaining,
            )
        }
    }

    fun applyGesture(centroid: Offset, pan: Offset, zoom: Float) {
        val newScale = (scale * zoom).coerceIn(MediaMinZoom, MediaMaxZoom)
        val appliedZoom = if (scale == 0f) 1f else newScale / scale
        val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
        val newOffset = (centroid - center) * (1f - appliedZoom) +
            pan + offset * appliedZoom
        scale = newScale
        offset = clampMediaOffset(newOffset, newScale, containerSize)
    }

    fun toggleDoubleTapZoom(tap: Offset) {
        if (scale > MediaMinZoom) {
            reset()
        } else {
            val appliedZoom = MediaDoubleTapZoom / scale
            val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
            val newOffset = (tap - center) * (1f - appliedZoom) +
                offset * appliedZoom
            scale = MediaDoubleTapZoom
            offset = clampMediaOffset(newOffset, MediaDoubleTapZoom, containerSize)
        }
    }
}

@Composable
internal fun rememberMediaZoomState(key: Any?): MediaZoomState =
    remember(key) { MediaZoomState() }

/** Applies the shared zoom/pan transform to a media layer. */
internal fun Modifier.mediaZoomTransform(state: MediaZoomState): Modifier =
    graphicsLayer {
        scaleX = state.scale
        scaleY = state.scale
        translationX = state.offset.x
        translationY = state.offset.y
    }

/**
 * Attaches shared pinch/pan/double-tap/tap handling to a media page.
 *
 * While unzoomed, single-finger drags are intentionally not consumed so the parent
 * `HorizontalPager` keeps swiping between attachments. Once zoomed in (or during a
 * multi-touch pinch) pointer movement is consumed and pans the media instead.
 */
@Composable
internal fun Modifier.mediaZoomGestures(
    state: MediaZoomState,
    gestureKey: Any?,
    onTap: () -> Unit = {},
): Modifier {
    val currentOnTap by rememberUpdatedState(onTap)
    val motion = LocalMotionSpecs.current
    return this
        .pointerInput(gestureKey, state, motion) {
            coroutineScope {
                var settleJob: Job? = null
                detectZoomPan(
                    canStartGesture = { state.isZoomed },
                    onGestureStart = {
                        settleJob?.cancel()
                        settleJob = null
                    },
                    onGesture = { centroid, pan, zoom ->
                        state.applyGesture(centroid, pan, zoom)
                    },
                    onGestureEnd = {
                        settleJob?.cancel()
                        settleJob = launch {
                            state.settleAfterGesture(motion.fade<Float>())
                        }
                    },
                )
            }
        }
        .pointerInput(gestureKey, state) {
            detectTapGestures(
                onTap = { currentOnTap() },
                onDoubleTap = { tap -> state.toggleDoubleTapZoom(tap) },
            )
        }
}

private fun clampMediaOffset(offset: Offset, scale: Float, containerSize: IntSize): Offset {
    if (scale <= MediaMinZoom || containerSize.width <= 0 || containerSize.height <= 0) {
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
    onGestureStart: () -> Unit,
    onGesture: (centroid: Offset, pan: Offset, zoom: Float) -> Unit,
    onGestureEnd: () -> Unit,
) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        onGestureStart()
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
        onGestureEnd()
    }
}
