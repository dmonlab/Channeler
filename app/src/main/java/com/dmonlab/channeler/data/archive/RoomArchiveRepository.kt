package com.dmonlab.channeler.data.archive

import androidx.room.RoomDatabase
import androidx.room.withTransaction
import com.dmonlab.channeler.data.media.DownloadedMediaItem
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.DataErrorKind
import com.dmonlab.channeler.data.model.FetchResult
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.data.repository.ArchiveRepository
import com.dmonlab.channeler.data.repository.ArchiveSyncResult
import com.dmonlab.channeler.data.repository.ArchiveSyncSummary
import com.dmonlab.channeler.data.repository.ThreadRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Transaction boundary seam so [RoomArchiveRepository] runs multi-table mutations inside a
 * real Room transaction in production while remaining testable with in-memory fake DAOs.
 */
interface ArchiveTransactionRunner {
    suspend fun <T> runInTransaction(block: suspend () -> T): T

    companion object {
        val Direct: ArchiveTransactionRunner = object : ArchiveTransactionRunner {
            override suspend fun <T> runInTransaction(block: suspend () -> T): T = block()
        }

        fun forDatabase(database: RoomDatabase): ArchiveTransactionRunner =
            object : ArchiveTransactionRunner {
                override suspend fun <T> runInTransaction(block: suspend () -> T): T =
                    database.withTransaction(block)
            }
    }
}

/**
 * Room-backed [ArchiveRepository].
 *
 * Owns post-snapshot diffing/deduplication, status transitions
 * (`ACTIVE <-> PAUSED`, `* -> ARCHIVED_404`) and downloaded-media association. All
 * remote thread reads go through the shared rate-limited [ThreadRepository].
 */
class RoomArchiveRepository(
    private val threadDao: ArchiveThreadDao,
    private val postDao: ArchivePostDao,
    private val mediaDao: ArchiveMediaDao,
    private val threadRepository: ThreadRepository,
    private val clock: () -> Long = System::currentTimeMillis,
    private val maxArchivedThreads: () -> Int = { 0 },
    private val transactionRunner: ArchiveTransactionRunner = ArchiveTransactionRunner.Direct,
) : ArchiveRepository {

    override val threads: Flow<List<ArchivedThread>> =
        threadDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeThread(boardCode: String, threadId: Long): Flow<ArchivedThread?> {
        val board = ArchiveThreadKey.normalizeBoardCode(boardCode)
        return threadDao.observeThread(board, threadId).map { it?.toDomain() }
    }

    override fun observePosts(boardCode: String, threadId: Long): Flow<List<Post>> {
        val board = ArchiveThreadKey.normalizeBoardCode(boardCode)
        return postDao.observeForThread(board, threadId).map { entities ->
            entities.map { it.toPost() }
        }
    }

    override fun observeMedia(boardCode: String, threadId: Long): Flow<List<ArchivedMedia>> {
        val board = ArchiveThreadKey.normalizeBoardCode(boardCode)
        return mediaDao.observeForThread(board, threadId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getThread(boardCode: String, threadId: Long): ArchivedThread? {
        val board = ArchiveThreadKey.normalizeBoardCode(boardCode)
        return threadDao.getThread(board, threadId)?.toDomain()
    }

    override suspend fun getPosts(boardCode: String, threadId: Long): List<Post> {
        val board = ArchiveThreadKey.normalizeBoardCode(boardCode)
        return postDao.getForThread(board, threadId).map { it.toPost() }
    }

    override suspend fun getMedia(boardCode: String, threadId: Long): List<ArchivedMedia> {
        val board = ArchiveThreadKey.normalizeBoardCode(boardCode)
        return mediaDao.getForThread(board, threadId).map { it.toDomain() }
    }

    override suspend fun watchThread(
        boardCode: String,
        threadId: Long,
        snapshot: ChanThread?,
    ): ArchiveSyncResult {
        val board = ArchiveThreadKey.normalizeBoardCode(boardCode)
        val existing = threadDao.getThread(board, threadId)
        if (snapshot != null) {
            return applySnapshot(board, threadId, snapshot, existing)
        }
        if (existing != null) {
            return syncThread(board, threadId)
        }
        return when (val result = threadRepository.getThread(board, threadId)) {
            is FetchResult.Success -> applySnapshot(
                board = board,
                threadId = threadId,
                snapshot = result.data,
                existing = null,
                notModified = result.notModified,
                servedFromCache = result.servedFromCache,
            )

            is FetchResult.Failure -> if (result.error.kind == DataErrorKind.NOT_FOUND) {
                ArchiveSyncResult.NotFound(null)
            } else {
                ArchiveSyncResult.Failure(result.error, null)
            }
        }
    }

    override suspend fun unwatchThread(boardCode: String, threadId: Long) {
        val board = ArchiveThreadKey.normalizeBoardCode(boardCode)
        transactionRunner.runInTransaction {
            deleteThreadRecords(board, threadId)
        }
    }

    override suspend fun syncThread(boardCode: String, threadId: Long): ArchiveSyncResult {
        val board = ArchiveThreadKey.normalizeBoardCode(boardCode)
        val existing = threadDao.getThread(board, threadId)
            ?: return ArchiveSyncResult.NotWatched(board, threadId)
        return when (val result = threadRepository.getThread(board, threadId)) {
            is FetchResult.Success -> applySnapshot(
                board = board,
                threadId = threadId,
                snapshot = result.data,
                existing = existing,
                notModified = result.notModified,
                servedFromCache = result.servedFromCache,
            )

            is FetchResult.Failure -> if (result.error.kind == DataErrorKind.NOT_FOUND) {
                markNotFound(existing)
            } else {
                val now = clock()
                val updated = existing.copy(
                    lastCheckedAtMillis = now,
                    updatedAtMillis = now,
                )
                threadDao.upsert(updated)
                ArchiveSyncResult.Failure(result.error, updated.toDomain())
            }
        }
    }

    override suspend fun syncAllActiveThreads(
        allowMetered: Boolean,
        onProgress: (completed: Int, total: Int) -> Unit,
    ): ArchiveSyncSummary {
        val active = threadDao.getThreadsByStatus(ArchivedThreadStatus.ACTIVE.name)
        val eligible = if (allowMetered) active else active.filterNot { it.wifiOnly }
        var synced = 0
        var addedPosts = 0
        var archived404 = 0
        var failed = 0
        var notModified = 0
        eligible.forEachIndexed { index, entity ->
            when (val result = syncThread(entity.boardCode, entity.threadId)) {
                is ArchiveSyncResult.Success -> {
                    synced++
                    addedPosts += result.addedPosts
                    if (result.notModified) notModified++
                }

                is ArchiveSyncResult.NotFound -> archived404++
                is ArchiveSyncResult.Failure -> failed++
                is ArchiveSyncResult.NotWatched -> Unit
            }
            onProgress(index + 1, eligible.size)
        }
        return ArchiveSyncSummary(
            syncedThreads = synced,
            addedPosts = addedPosts,
            archived404Threads = archived404,
            failedThreads = failed,
            notModifiedThreads = notModified,
        )
    }

    override suspend fun setPaused(boardCode: String, threadId: Long, paused: Boolean) {
        val board = ArchiveThreadKey.normalizeBoardCode(boardCode)
        val existing = threadDao.getThread(board, threadId) ?: return
        val nextStatus = when {
            paused && existing.status == ArchivedThreadStatus.ACTIVE.name ->
                ArchivedThreadStatus.PAUSED.name

            !paused && existing.status == ArchivedThreadStatus.PAUSED.name ->
                ArchivedThreadStatus.ACTIVE.name

            else -> existing.status
        }
        if (nextStatus != existing.status) {
            threadDao.upsert(
                existing.copy(
                    status = nextStatus,
                    updatedAtMillis = clock(),
                ),
            )
        }
    }

    override suspend fun updateThreadPreferences(
        boardCode: String,
        threadId: Long,
        wifiOnly: Boolean?,
        syncIntervalMinutes: Int?,
    ) {
        val board = ArchiveThreadKey.normalizeBoardCode(boardCode)
        val existing = threadDao.getThread(board, threadId) ?: return
        val interval = (syncIntervalMinutes ?: existing.syncIntervalMinutes)
            .coerceAtLeast(ArchiveThreadKey.MIN_SYNC_INTERVAL_MINUTES)
        threadDao.upsert(
            existing.copy(
                wifiOnly = wifiOnly ?: existing.wifiOnly,
                syncIntervalMinutes = interval,
                updatedAtMillis = clock(),
            ),
        )
    }

    override suspend fun recordDownloadedMedia(item: DownloadedMediaItem) {
        val board = ArchiveThreadKey.normalizeBoardCode(item.boardCode)
        val entity = item.toArchivedMediaEntity().copy(boardCode = board)
        transactionRunner.runInTransaction {
            mediaDao.upsert(entity)
            val threadId = item.threadId ?: return@runInTransaction
            val existing = threadDao.getThread(board, threadId) ?: return@runInTransaction
            val savedCount = mediaDao.countForThread(board, threadId)
            threadDao.upsert(
                existing.copy(
                    savedMediaCount = savedCount,
                    updatedAtMillis = clock(),
                ),
            )
        }
    }

    override suspend fun pruneToLimit(maxThreads: Int): Int {
        if (maxThreads <= 0) return 0
        return transactionRunner.runInTransaction {
            pruneToLimitLocked(maxThreads)
        }
    }

    private suspend fun pruneToLimitLocked(maxThreads: Int): Int {
        if (maxThreads <= 0) return 0
        val all = threadDao.getAll()
        if (all.size <= maxThreads) return 0
        val excess = all.size - maxThreads
        val candidates = all
            .sortedWith(
                compareBy<ArchivedThreadEntity> { prunePriority(it.status) }
                    .thenBy { it.updatedAtMillis }
                    .thenBy { it.boardCode }
                    .thenBy { it.threadId },
            )
            .take(excess)
        candidates.forEach { entity -> deleteThreadRecords(entity.boardCode, entity.threadId) }
        return candidates.size
    }

    private suspend fun deleteThreadRecords(board: String, threadId: Long) {
        postDao.deleteForThread(board, threadId)
        mediaDao.deleteForThread(board, threadId)
        threadDao.delete(board, threadId)
    }

    private fun prunePriority(status: String): Int = when (status) {
        ArchivedThreadStatus.ARCHIVED_404.name -> 0
        ArchivedThreadStatus.PAUSED.name -> 1
        else -> 2
    }

    private suspend fun applySnapshot(
        board: String,
        threadId: Long,
        snapshot: ChanThread,
        existing: ArchivedThreadEntity?,
        notModified: Boolean = false,
        servedFromCache: Boolean = false,
    ): ArchiveSyncResult.Success = transactionRunner.runInTransaction {
        val now = clock()
        val currentExisting = threadDao.getThread(board, threadId) ?: existing
        val existingPostIds = postDao.getPostIds(board, threadId)
        val diff = PostSnapshotDiffer.diff(existingPostIds, snapshot.posts)
        val sortIndexByPostId = snapshot.posts
            .mapIndexed { index, post -> post.postId to index }
            .toMap()
        val newEntities = diff.newPosts.map { post ->
            post.toArchivedPostEntity(
                boardCode = board,
                threadId = threadId,
                sortIndex = sortIndexByPostId[post.postId] ?: diff.totalPostCount,
                savedAtMillis = now,
            )
        }
        if (newEntities.isNotEmpty()) {
            postDao.insertAll(newEntities)
        }

        val postCount = postDao.count(board, threadId)
        val mediaCount = postDao.countWithMedia(board, threadId)
        val savedMediaCount = mediaDao.countForThread(board, threadId)
        val op = snapshot.op
        val nextStatus = when {
            currentExisting == null -> ArchivedThreadStatus.ACTIVE
            currentExisting.status == ArchivedThreadStatus.PAUSED.name -> ArchivedThreadStatus.PAUSED
            else -> ArchivedThreadStatus.ACTIVE
        }
        val updated = ArchivedThreadEntity(
            boardCode = board,
            threadId = threadId,
            subject = op.subject,
            excerpt = buildExcerpt(op),
            status = nextStatus.name,
            lastCheckedAtMillis = now,
            lastSyncedAtMillis = now,
            lastModifiedSeconds = snapshot.lastModifiedSeconds,
            lastModifiedHeader = currentExisting?.lastModifiedHeader,
            postCount = postCount,
            mediaCount = mediaCount,
            savedMediaCount = savedMediaCount,
            newPostCount = diff.addedCount,
            isSticky = snapshot.isSticky,
            isClosed = snapshot.isClosed,
            isThreadArchived = snapshot.isArchived,
            wifiOnly = currentExisting?.wifiOnly ?: false,
            syncIntervalMinutes = currentExisting?.syncIntervalMinutes
                ?: ArchiveThreadKey.DEFAULT_SYNC_INTERVAL_MINUTES,
            addedAtMillis = currentExisting?.addedAtMillis ?: now,
            updatedAtMillis = now,
        )
        threadDao.upsert(updated)
        val limit = maxArchivedThreads()
        if (limit > 0) {
            pruneToLimitLocked(limit)
        }
        ArchiveSyncResult.Success(
            thread = updated.toDomain(),
            addedPosts = diff.addedCount,
            notModified = notModified,
            servedFromCache = servedFromCache,
        )
    }

    private suspend fun markNotFound(existing: ArchivedThreadEntity): ArchiveSyncResult.NotFound {
        val now = clock()
        val updated = existing.copy(
            status = ArchivedThreadStatus.ARCHIVED_404.name,
            lastCheckedAtMillis = now,
            lastSyncedAtMillis = now,
            newPostCount = 0,
            updatedAtMillis = now,
        )
        threadDao.upsert(updated)
        return ArchiveSyncResult.NotFound(updated.toDomain())
    }

    private fun buildExcerpt(post: Post): String {
        val text = post.parsedComment.plainText
            .replace(ExcerptWhitespace, " ")
            .trim()
        return text.take(ExcerptMaxLength)
    }

    private companion object {
        const val ExcerptMaxLength = 180
        val ExcerptWhitespace = Regex("\\s+")
    }
}
