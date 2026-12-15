package com.dmonlab.channeler.data.media

import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.data.remote.FourChanUrls

/**
 * One media attachment in a thread, with its stable position in the thread's media list.
 *
 * The media viewer swipes across this list, so every attachment carries the post/thread
 * context plus URL, MIME and display-name builders.
 */
data class ThreadMediaItem(
    val boardCode: String,
    val threadId: Long,
    val postId: Long,
    val attachment: AttachmentMetadata,
    val indexInThread: Int,
    val localUri: String? = null,
) {
    val mediaUrl: String get() = FourChanUrls.mediaUrl(boardCode, attachment)
    val thumbnailUrl: String get() = FourChanUrls.thumbnailUrl(boardCode, attachment)

    /** Prefers a locally archived copy (for offline viewing) before the CDN URL. */
    val playbackUrl: String get() = localUri?.takeIf { it.isNotBlank() } ?: mediaUrl
    val fileName: String get() = attachment.fileName
    val extension: String get() = attachment.ext
    val mimeType: String get() = MediaMimeTypes.mimeTypeForExtension(attachment.ext)
    val displayName: String get() = MediaFileNames.buildDisplayName(boardCode, attachment)
    val isVideo: Boolean get() = attachment.isVideo
    val isImage: Boolean get() = !attachment.isVideo
    val kind: MediaKind get() = MediaMimeTypes.kindForExtension(attachment.ext)
}

/** Extracts attachments from thread posts in display order and indexes them. */
object ThreadMediaList {

    /** OP first, then replies in chronological order; posts without media are skipped. */
    fun fromThread(thread: ChanThread): List<ThreadMediaItem> =
        fromPosts(thread.boardCode, thread.threadId, thread.posts)

    /** Builds the media list from an arbitrary (for example filter-visible) post list. */
    fun fromPosts(
        boardCode: String,
        threadId: Long,
        posts: List<Post>,
    ): List<ThreadMediaItem> {
        val items = mutableListOf<ThreadMediaItem>()
        posts.forEach { post ->
            val attachment = post.attachment ?: return@forEach
            items += ThreadMediaItem(
                boardCode = boardCode,
                threadId = threadId,
                postId = post.postId,
                attachment = attachment,
                indexInThread = items.size,
            )
        }
        return items
    }

    /** Finds the position of the attachment tapped in a post. */
    fun findIndex(
        items: List<ThreadMediaItem>,
        postId: Long,
        attachment: AttachmentMetadata,
    ): Int = items.indexOfFirst { item ->
        item.postId == postId &&
            item.attachment.tim == attachment.tim &&
            item.attachment.ext.equals(attachment.ext, ignoreCase = true)
    }
}
