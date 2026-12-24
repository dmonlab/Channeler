@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.dmonlab.channeler.ui.media

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import com.dmonlab.channeler.data.media.ThreadMediaItem
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import java.util.Locale

/** Shared duration for the media-viewer container transform and its backdrop fade. */
const val MEDIA_VIEWER_TRANSITION_MILLIS = 320

/** Stable identity for the thumbnail/full-screen media shared-element pair. */
data class MediaTransitionKey(
    val boardCode: String,
    val threadId: Long,
    val postId: Long,
    val tim: Long,
) {
    val cacheKey: String
        get() = "channeler-media-$boardCode-$threadId-$postId-$tim"

    val highQualityCacheKey: String
        get() = "$cacheKey-hq"

    companion object {
        fun from(
            boardCode: String,
            threadId: Long,
            postId: Long,
            tim: Long,
        ): MediaTransitionKey = MediaTransitionKey(
            boardCode = boardCode.lowercase(Locale.US),
            threadId = threadId,
            postId = postId,
            tim = tim,
        )

        fun from(item: ThreadMediaItem): MediaTransitionKey = MediaTransitionKey(
            boardCode = item.boardCode.lowercase(Locale.US),
            threadId = item.threadId,
            postId = item.postId,
            tim = item.attachment.tim,
        )
    }
}

/**
 * Shared-transition scope supplied by the app shell so attachment thumbnails inside the
 * navigation graph and the media-viewer overlay animate in the same coordinate space.
 */
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/**
 * Visibility scope of the currently composed route or overlay. Shared elements use the
 * scope they are being shown or hidden with.
 */
val LocalSharedElementVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Whether the full-screen media viewer is open. Source attachment thumbnails hide
 * while it is open so both ends of the shared bounds transition animate together.
 */
val LocalMediaViewerOpen = staticCompositionLocalOf { false }

/**
 * Expressive container-transform bounds for a media thumbnail and its full-screen page.
 * Centered crop scaling keeps the aspect ratio intact while the growing clip unrolls the
 * thumbnail's cropped overflow into the viewer's fitted media rectangle. Enter/exit are
 * intentionally instant: only the viewer content is drawn during the transform (the
 * thumbnail side is an empty bounds anchor), so sharedBounds must not crossfade a second,
 * differently-cropped copy behind it. No-ops when the shared-transition scope is absent.
 */
@Composable
fun Modifier.mediaSharedBounds(key: MediaTransitionKey): Modifier {
    val sharedTransitionScope = LocalSharedTransitionScope.current ?: return this
    val visibilityScope = LocalSharedElementVisibilityScope.current ?: return this
    val motionSpecs = LocalMotionSpecs.current
    return with(sharedTransitionScope) {
        sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = visibilityScope,
            enter = EnterTransition.None,
            exit = ExitTransition.None,
            boundsTransform = { _, _ -> motionSpecs.fade<Rect>(MEDIA_VIEWER_TRANSITION_MILLIS) },
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                ContentScale.Crop,
                Alignment.Center,
            ),
            clipInOverlayDuringTransition = OverlayClip(ExpressiveShapes.mediaThumbSmall),
        )
    }
}
