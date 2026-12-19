package com.dmonlab.channeler.ui.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil.imageLoader
import coil.request.ImageRequest
import com.dmonlab.channeler.data.media.ThreadMediaItem

/**
 * Warms images and thumbnails around [anchorPage] into Coil's memory cache.
 *
 * Full-size prefetches are decoded to the viewer's window bounds (rather than original
 * resolution) so only screen-sized bitmaps are held in memory. Video stream prefetching
 * is handled by the pages themselves, which keep a prepared player alive; this effect
 * only warms their poster thumbnails and the still-image pages.
 */
@Composable
internal fun MediaViewerPreloadEffects(
    items: List<ThreadMediaItem>,
    anchorPage: Int,
) {
    val context = LocalContext.current.applicationContext
    val imageLoader = context.imageLoader
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val targetWidth = remember(configuration.screenWidthDp, density) {
        with(density) { configuration.screenWidthDp.dp.roundToPx() }.coerceAtLeast(1)
    }
    val targetHeight = remember(configuration.screenHeightDp, density) {
        with(density) { configuration.screenHeightDp.dp.roundToPx() }.coerceAtLeast(1)
    }

    LaunchedEffect(items, anchorPage, imageLoader, targetWidth, targetHeight) {
        if (items.isEmpty()) return@LaunchedEffect

        val thumbnailRequests = LinkedHashSet<String>()
        MediaPreloadPolicy.thumbnailPrefetchIndices(items.size, anchorPage).forEach { index ->
            if (index == anchorPage) return@forEach
            val url = items[index].thumbnailUrl
            if (url.isNotBlank() && thumbnailRequests.add(url)) {
                imageLoader.enqueue(
                    ImageRequest.Builder(context)
                        .data(url)
                        .crossfade(true)
                        .build(),
                )
            }
        }

        val fullImageRequests = LinkedHashSet<String>()
        MediaPreloadPolicy.imagePrefetchIndices(items.size, anchorPage).forEach { index ->
            if (index == anchorPage) return@forEach
            val item = items[index]
            if (!item.isImage) return@forEach
            val url = item.playbackUrl
            if (url.isNotBlank() && fullImageRequests.add(url)) {
                imageLoader.enqueue(
                    ImageRequest.Builder(context)
                        .data(url)
                        .size(targetWidth, targetHeight)
                        .crossfade(true)
                        .build(),
                )
            }
        }
    }
}
