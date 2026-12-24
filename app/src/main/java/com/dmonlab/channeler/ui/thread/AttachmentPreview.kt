package com.dmonlab.channeler.ui.thread

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.media.HighQualityPreviewPolicy
import com.dmonlab.channeler.data.media.ThumbnailAspectPolicy
import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.remote.FourChanUrls
import com.dmonlab.channeler.ui.components.BadgeChip
import com.dmonlab.channeler.ui.components.ViewedIndicator
import com.dmonlab.channeler.ui.components.formatFileSize
import com.dmonlab.channeler.ui.media.LocalMediaViewerOpen
import com.dmonlab.channeler.ui.media.LocalSharedElementVisibilityScope
import com.dmonlab.channeler.ui.media.MEDIA_VIEWER_TRANSITION_MILLIS
import com.dmonlab.channeler.ui.media.MediaTransitionKey
import com.dmonlab.channeler.ui.media.mediaSharedBounds
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppSettings
import com.dmonlab.channeler.ui.theme.LocalAppTextStyles
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import java.util.Locale

/**
 * Clickable thumbnail with attachment metadata. Tapping invokes [onClick], which the
 * thread screen routes to the Milestone 3 media-viewer hook.
 */
@Composable
fun AttachmentPreview(
    boardCode: String,
    threadId: Long,
    postId: Long,
    attachment: AttachmentMetadata,
    isOp: Boolean,
    onClick: () -> Unit,
    maxPreviewWidthDp: Float = if (isOp) 240f else 140f,
    modifier: Modifier = Modifier,
    localUri: String? = null,
    isViewed: Boolean = false,
    blurPreview: Boolean = false,
) {
    val settings = LocalAppSettings.current
    val thumbnailAspectMode = settings.thumbnailAspectMode
    val maxPreviewWidth = maxPreviewWidthDp
    val (thumbnailWidth, thumbnailHeight) = remember(
        attachment,
        thumbnailAspectMode,
        maxPreviewWidth,
    ) {
        ThumbnailAspectPolicy.thumbnailBoxSize(
            maxWidth = maxPreviewWidth,
            attachment = attachment,
            mode = thumbnailAspectMode,
        )
    }
    val useFullAspect = ThumbnailAspectPolicy.usesFullAspect(attachment, thumbnailAspectMode)
    val imageContentScale = if (useFullAspect) ContentScale.Fit else ContentScale.Crop
    val sourceAspect = ThumbnailAspectPolicy.sourceAspectRatio(attachment, thumbnailAspectMode)
    val targetAspect = ThumbnailAspectPolicy.targetAspectRatio(
        attachment = attachment,
        fallback = if (attachment.isVideo) 16f / 9f else 1f,
    )
    val sharedBoundsEnabled = ThumbnailAspectPolicy.shouldMorphSharedBounds(
        sourceAspectRatio = sourceAspect,
        targetAspectRatio = targetAspect,
    )
    val viewedDescription = stringResource(R.string.thread_media_viewed)
    val hasLocalImage = localUri != null && !attachment.isVideo
    val highQualityImagePreviews = settings.highQualityImagePreviews &&
        !hasLocalImage &&
        HighQualityPreviewPolicy.allows(attachment)
    val sharedKey = remember(boardCode, threadId, postId, attachment.tim) {
        MediaTransitionKey.from(boardCode, threadId, postId, attachment.tim)
    }
    val mediaViewerOpen = LocalMediaViewerOpen.current
    val motionSpecs = LocalMotionSpecs.current
    val baseModel = if (hasLocalImage) localUri else FourChanUrls.thumbnailUrl(boardCode, attachment)
    val highQualityModel = if (highQualityImagePreviews) {
        FourChanUrls.mediaUrl(boardCode, attachment)
    } else {
        null
    }
    val context = LocalContext.current
    val baseRequest = remember(context, baseModel, sharedKey) {
        ImageRequest.Builder(context)
            .data(baseModel)
            .memoryCacheKey(sharedKey.cacheKey)
            .placeholderMemoryCacheKey(sharedKey.cacheKey)
            .crossfade(true)
            .build()
    }
    val highQualityRequest = remember(context, highQualityModel, sharedKey) {
        highQualityModel?.let { model ->
            ImageRequest.Builder(context)
                .data(model)
                .memoryCacheKey(sharedKey.highQualityCacheKey)
                .build()
        }
    }
    var highQualityLoaded by remember(highQualityModel) {
        mutableStateOf(false)
    }
    val highQualityAlpha by animateFloatAsState(
        targetValue = if (highQualityLoaded) 1f else 0f,
        animationSpec = motionSpecs.fade(),
        label = "attachmentHighQualityAlpha",
    )

    Column(modifier = modifier) {
        Surface(
            modifier = Modifier
                .size(thumbnailWidth.dp, thumbnailHeight.dp)
                .clickable(onClick = onClick),
            shape = ExpressiveShapes.mediaThumbSmall,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
        ) {
            Box(modifier = Modifier.fillMaxSize().alpha(if (mediaViewerOpen) 0f else 1f)) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = !mediaViewerOpen,
                    enter = fadeIn(
                        animationSpec = motionSpecs.fade(MEDIA_VIEWER_TRANSITION_MILLIS),
                    ),
                    exit = fadeOut(
                        animationSpec = motionSpecs.fade(MEDIA_VIEWER_TRANSITION_MILLIS),
                    ),
                ) {
                    val sourceScope = this
                    CompositionLocalProvider(
                        LocalSharedElementVisibilityScope provides sourceScope,
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            SubcomposeAsyncImage(
                                model = baseRequest,
                                contentDescription = attachment.fileName,
                                contentScale = imageContentScale,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (blurPreview) Modifier.blur(20.dp) else Modifier),
                                loading = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            strokeWidth = 2.dp,
                                        )
                                    }
                                },
                                error = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Warning,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                            )
                            if (highQualityRequest != null) {
                                AsyncImage(
                                    model = highQualityRequest,
                                    contentDescription = null,
                                    contentScale = imageContentScale,
                                    onSuccess = { highQualityLoaded = true },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { alpha = highQualityAlpha }
                                        .then(if (blurPreview) Modifier.blur(20.dp) else Modifier),
                                )
                            }
                            if (sharedBoundsEnabled) {
                                // Empty bounds anchor for the thumbnail side of the shared
                                // transform. The visible cropped thumbnail stays outside
                                // sharedBounds so it cannot be hoisted into the transition
                                // overlay and ghost behind the viewer's unrolling image.
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .mediaSharedBounds(sharedKey),
                                )
                            }
                        }
                    }
                }

                if (attachment.isVideo) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(44.dp)
                            .background(Color.Black, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                        )
                    }
                }

                ViewedIndicator(
                    contentDescription = viewedDescription.takeIf { isViewed },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .alpha(if (isViewed) 1f else 0f),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )

                val badgeText = when {
                    attachment.isSpoiler -> stringResource(R.string.badge_spoiler)
                    attachment.isVideo -> attachment.ext.removePrefix(".").uppercase(Locale.US)
                    else -> null
                }
                if (badgeText != null) {
                    BadgeChip(
                        text = badgeText,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp),
                        containerColor = Color.Black,
                        contentColor = Color.White,
                    )
                }
                if (localUri != null) {
                    BadgeChip(
                        text = stringResource(R.string.badge_saved),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(4.dp),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        val sizeText = formatFileSize(attachment.fileSizeBytes)
        val dimensionText = if (attachment.width != null && attachment.height != null) {
            "${attachment.width}×${attachment.height}"
        } else {
            null
        }
        val meta = listOfNotNull(attachment.fileName, dimensionText, sizeText).joinToString(" · ")
        Surface(
            shape = ExpressiveShapes.pill,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
            Text(
                text = meta,
                style = LocalAppTextStyles.current.metadata,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}
