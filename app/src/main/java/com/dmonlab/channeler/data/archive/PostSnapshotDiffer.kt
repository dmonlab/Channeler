package com.dmonlab.channeler.data.archive

import com.dmonlab.channeler.data.model.Post

/**
 * Pure diff logic for incremental thread archival syncs.
 *
 * Syncs append only posts whose IDs aren't already saved, preserving the incoming
 * snapshot order and ignoring duplicate post IDs within the fetched payload. Existing
 * saved snapshots are never overwritten or removed, so archived history stays intact.
 */
object PostSnapshotDiffer {

    data class Diff(
        val newPosts: List<Post> = emptyList(),
        val totalPostCount: Int = 0,
        val existingPostCount: Int = 0,
    ) {
        val addedCount: Int get() = newPosts.size
    }

    fun diff(
        existingPostIds: Collection<Long>,
        incomingPosts: List<Post>,
    ): Diff {
        val existing = existingPostIds.toSet()
        val seen = existing.toMutableSet()
        val newPosts = ArrayList<Post>()
        for (post in incomingPosts) {
            if (seen.add(post.postId)) {
                newPosts += post
            }
        }
        return Diff(
            newPosts = newPosts,
            totalPostCount = seen.size,
            existingPostCount = existing.size,
        )
    }
}
