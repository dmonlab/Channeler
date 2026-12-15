package com.dmonlab.channeler.data.repository

import com.dmonlab.channeler.data.archive.ArchivedMedia
import com.dmonlab.channeler.data.archive.ArchivedThread
import com.dmonlab.channeler.data.media.DownloadedMediaItem
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.DataError
import com.dmonlab.channeler.data.model.Post
import kotlinx.coroutines.flow.Flow

/** Result of watching, syncing or refreshing one archived thread. */
sealed interface ArchiveSyncResult {

    data class Success(
        val thread: ArchivedThread,
        val addedPosts: Int,
        val notModified: Boolean = false,
        val servedFromCache: Boolean = false,
    ) : ArchiveSyncResult

    /** The source thread returned 404 (or was pruned); saved posts/media are retained. */
    data class NotFound(val thread: ArchivedThread?) : ArchiveSyncResult

    data class NotWatched(val boardCode: String, val threadId: Long) : ArchiveSyncResult

    data class Failure(
        val error: DataError,
        val thread: ArchivedThread? = null,
    ) : ArchiveSyncResult
}

/** Aggregate result of a batch sync over all active watched threads. */
data class ArchiveSyncSummary(
    val syncedThreads: Int = 0,
    val addedPosts: Int = 0,
    val archived404Threads: Int = 0,
    val failedThreads: Int = 0,
    val notModifiedThreads: Int = 0,
) {
    val checkedThreads: Int get() = syncedThreads + archived404Threads + failedThreads
    val hasWork: Boolean get() = checkedThreads > 0
}

/**
 * Persistence and synchronization boundary for Milestone 5 thread archival.
 *
 * Raw post snapshots are stored unfiltered and filters are applied at presentation time.
 * Syncs compare fetched posts against saved post IDs and append only new posts, preserving
 * existing snapshots. All network fetches go through the shared rate-limited,
 * conditional-cached [ThreadRepository].
 */
interface ArchiveRepository {

    val threads: Flow<List<ArchivedThread>>

    fun observeThread(boardCode: String, threadId: Long): Flow<ArchivedThread?>

    fun observePosts(boardCode: String, threadId: Long): Flow<List<Post>>

    fun observeMedia(boardCode: String, threadId: Long): Flow<List<ArchivedMedia>>

    suspend fun getThread(boardCode: String, threadId: Long): ArchivedThread?

    suspend fun getPosts(boardCode: String, threadId: Long): List<Post>

    suspend fun getMedia(boardCode: String, threadId: Long): List<ArchivedMedia>

    /**
     * Watches and archives a thread. When [snapshot] is already loaded by Thread Detail it
     * is saved without an extra network request; otherwise the shared [ThreadRepository]
     * is fetched (rate-limited and conditional-cached).
     */
    suspend fun watchThread(
        boardCode: String,
        threadId: Long,
        snapshot: ChanThread? = null,
    ): ArchiveSyncResult

    /** Removes the watched thread, saved posts and media associations (files stay on device). */
    suspend fun unwatchThread(boardCode: String, threadId: Long)

    /** Fetches a watched thread, appends new posts and transitions 404 to `ARCHIVED_404`. */
    suspend fun syncThread(boardCode: String, threadId: Long): ArchiveSyncResult

    /**
     * Sequentially syncs every `ACTIVE` watched thread through the shared rate-limited
     * repository/cache stack. `PAUSED` and `ARCHIVED_404` threads are skipped.
     */
    suspend fun syncAllActiveThreads(
        allowMetered: Boolean = true,
        onProgress: (completed: Int, total: Int) -> Unit = { _, _ -> },
    ): ArchiveSyncSummary

    /** Pauses/resumes an active watched thread (`ACTIVE <-> PAUSED`). */
    suspend fun setPaused(boardCode: String, threadId: Long, paused: Boolean)

    /** Updates optional per-thread sync preferences. */
    suspend fun updateThreadPreferences(
        boardCode: String,
        threadId: Long,
        wifiOnly: Boolean? = null,
        syncIntervalMinutes: Int? = null,
    )

    /** Persists a downloaded media record and links it to the archived thread if watched. */
    suspend fun recordDownloadedMedia(item: DownloadedMediaItem)

    /**
     * Prunes the least-recently-updated archived threads until at most [maxThreads]
     * remain (`0` means unlimited). Returns the number of removed threads.
     */
    suspend fun pruneToLimit(maxThreads: Int): Int = 0
}
