package com.dmonlab.channeler.ui.thread

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.remote.FourChanUrls
import com.dmonlab.channeler.ui.components.BadgeChip
import com.dmonlab.channeler.ui.components.ViewedIndicator
import com.dmonlab.channeler.ui.components.formatFileSize
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppTextStyles
import java.util.Locale

/**
 * Clickable thumbnail with attachment metadata. Tapping invokes [onClick], which the
 * thread screen routes to the Milestone 3 media-viewer hook.
 */
@Composable
fun AttachmentPreview(
    boardCode: String,
    attachment: AttachmentMetadata,
    isOp: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    localUri: String? = null,
    isViewed: Boolean = false,
    blurPreview: Boolean = false,
) {
    val aspectRatio = remember(attachment) {
        val width = attachment.width ?: attachment.thumbnailWidth
        val height = attachment.height ?: attachment.thumbnailHeight
        if (width != null && height != null && width > 0 && height > 0) {
            width.toFloat() / height.toFloat()
        } else {
            1f
        }
    }.coerceIn(0.65f, 1.8f)
    val previewWidth = if (isOp) 240.dp else 140.dp
    val viewedDescription = stringResource(R.string.thread_media_viewed)

    Column(modifier = modifier) {
        Surface(
            modifier = Modifier
                .width(previewWidth)
                .aspectRatio(aspectRatio)
                .clickable(onClick = onClick),
            shape = ExpressiveShapes.mediaThumbSmall,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val previewModel = if (localUri != null && !attachment.isVideo) {
                    localUri
                } else {
                    FourChanUrls.thumbnailUrl(boardCode, attachment)
                }
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(previewModel)
                        .crossfade(true)
                        .build(),
                    contentDescription = attachment.fileName,
                    contentScale = ContentScale.Crop,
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
