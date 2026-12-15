package com.dmonlab.channeler.ui.media

import com.dmonlab.channeler.data.media.ThreadMediaItem
import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.remote.FourChanUrls

/**
 * Request handed to the full-screen media viewer when a thumbnail in the thread view is
 * tapped.
 *
 * [items] carries every media attachment in the thread (in thread order) and [startIndex]
 * points at the tapped attachment, which lets the viewer swipe between all of them. The
 * original single-attachment fields stay populated for callers that only have one item.
 */
data class MediaViewerRequest(
    val boardCode: String,
    val postId: Long,
    val attachment: AttachmentMetadata,
    val threadId: Long = 0L,
    val items: List<ThreadMediaItem> = emptyList(),
    val startIndex: Int = 0,
) {
    val thumbnailUrl: String get() = FourChanUrls.thumbnailUrl(boardCode, attachment)
    val mediaUrl: String get() = FourChanUrls.mediaUrl(boardCode, attachment)

    /** Full swipeable list; falls back to the single requested attachment. */
    val mediaItems: List<ThreadMediaItem>
        get() = items.ifEmpty {
            listOf(
                ThreadMediaItem(
                    boardCode = boardCode,
                    threadId = threadId,
                    postId = postId,
                    attachment = attachment,
                    indexInThread = 0,
                ),
            )
        }

    /** Coerced index of the initially visible attachment. */
    val initialIndex: Int
        get() = startIndex.coerceIn(0, (mediaItems.size - 1).coerceAtLeast(0))

    val currentItem: ThreadMediaItem
        get() = itemAt(initialIndex)

    fun itemAt(index: Int): ThreadMediaItem =
        mediaItems[index.coerceIn(0, (mediaItems.size - 1).coerceAtLeast(0))]

    companion object {

        /**
         * Builds a viewer request from a thread and the tapped attachment's position in
         * its media list. Returns null when [startIndex] is out of range.
         */
        fun fromThread(
            thread: ChanThread,
            items: List<ThreadMediaItem>,
            startIndex: Int,
        ): MediaViewerRequest? {
            val item = items.getOrNull(startIndex) ?: return null
            return MediaViewerRequest(
                boardCode = thread.boardCode,
                postId = item.postId,
                attachment = item.attachment,
                threadId = thread.threadId,
                items = items,
                startIndex = startIndex,
            )
        }

        /** Builds a request around a single [ThreadMediaItem] (optionally in a list). */
        fun fromItem(
            item: ThreadMediaItem,
            allItems: List<ThreadMediaItem> = listOf(item),
        ): MediaViewerRequest {
            val resolvedItems = allItems.ifEmpty { listOf(item) }
            val index = resolvedItems.indexOfFirst { candidate ->
                candidate.postId == item.postId &&
                    candidate.attachment.tim == item.attachment.tim &&
                    candidate.attachment.ext.equals(item.attachment.ext, ignoreCase = true)
            }.takeIf { it >= 0 } ?: 0
            return MediaViewerRequest(
                boardCode = item.boardCode,
                postId = item.postId,
                attachment = item.attachment,
                threadId = item.threadId,
                items = resolvedItems,
                startIndex = index,
            )
        }
    }
}
