package com.dmonlab.channeler.data.archive

import com.dmonlab.channeler.data.comment.CommentParser
import com.dmonlab.channeler.data.media.DownloadedMediaItem
import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.DataError
import com.dmonlab.channeler.data.model.DataErrorKind
import com.dmonlab.channeler.data.model.FetchResult
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.data.repository.ArchiveSyncResult
import com.dmonlab.channeler.data.repository.ThreadRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomArchiveRepositoryTest {

    private fun attachment(tim: Long = 55L) = AttachmentMetadata(
        tim = tim,
        ext = ".png",
        width = 100,
        height = 100,
        fileSizeBytes = 2048L,
        originalFilename = "pic",
    )

    private fun post(
        id: Long,
        threadId: Long = 100L,
        isOp: Boolean = false,
        comment: String = "comment $id",
        attachment: AttachmentMetadata? = null,
    ) = Post(
        boardCode = "g",
        postId = id,
        threadId = threadId,
        isOp = isOp,
        authorName = "Anonymous",
        subject = if (isOp) "OP subject" else null,
        rawComment = comment,
        parsedComment = CommentParser.parse(comment),
        attachment = attachment,
        timestampSeconds = id,
    )

    private fun thread(
        threadId: Long = 100L,
        posts: List<Post>,
        lastModifiedSeconds: Long? = 1000L,
    ): ChanThread = ChanThread(
        boardCode = "g",
        threadId = threadId,
        op = posts.first(),
        replies = posts.drop(1),
        lastModifiedSeconds = lastModifiedSeconds,
    )

    private class FakeThreadRepository(
        var responder: suspend (String, Long) -> FetchResult<ChanThread>,
    ) : ThreadRepository {
        val requests = mutableListOf<Pair<String, Long>>()

        override suspend fun getThread(boardCode: String, threadId: Long): FetchResult<ChanThread> {
            requests += boardCode to threadId
            return responder(boardCode, threadId)
        }
    }

    private class FakeThreadDao : ArchiveThreadDao {
        private val state = MutableStateFlow<Map<Pair<String, Long>, ArchivedThreadEntity>>(emptyMap())

        override fun observeAll(): Flow<List<ArchivedThreadEntity>> = state.map { map ->
            map.values.sortedWith(
                compareByDescending<ArchivedThreadEntity> { it.updatedAtMillis }
                    .thenBy { it.boardCode }
                    .thenByDescending { it.threadId },
            )
        }

        override suspend fun getAll(): List<ArchivedThreadEntity> = state.value.values.toList()

        override fun observeThread(boardCode: String, threadId: Long): Flow<ArchivedThreadEntity?> =
            state.map { it[boardCode to threadId] }

        override suspend fun getThread(boardCode: String, threadId: Long): ArchivedThreadEntity? =
            state.value[boardCode to threadId]

        override suspend fun getThreadsByStatus(status: String): List<ArchivedThreadEntity> =
            state.value.values
                .filter { it.status == status }
                .sortedWith(compareBy<ArchivedThreadEntity> { it.updatedAtMillis }.thenBy { it.threadId })

        override suspend fun upsert(entity: ArchivedThreadEntity) {
            state.update { it + ((entity.boardCode to entity.threadId) to entity) }
        }

        override suspend fun delete(boardCode: String, threadId: Long) {
            state.update { it - (boardCode to threadId) }
        }
    }

    private class FakePostDao : ArchivePostDao {
        private val state = MutableStateFlow<Map<Triple<String, Long, Long>, ArchivedPostEntity>>(emptyMap())

        private fun sorted(entities: Collection<ArchivedPostEntity>): List<ArchivedPostEntity> =
            entities.sortedWith(
                compareBy<ArchivedPostEntity> { it.sortIndex }
                    .thenBy { it.timestampSeconds }
                    .thenBy { it.postId },
            )

        override fun observeForThread(boardCode: String, threadId: Long): Flow<List<ArchivedPostEntity>> =
            state.map { map ->
                sorted(map.values.filter { it.boardCode == boardCode && it.threadId == threadId })
            }

        override suspend fun getForThread(boardCode: String, threadId: Long): List<ArchivedPostEntity> =
            sorted(
                state.value.values.filter {
                    it.boardCode == boardCode && it.threadId == threadId
                },
            )

        override suspend fun getPostIds(boardCode: String, threadId: Long): List<Long> =
            getForThread(boardCode, threadId).map { it.postId }

        override suspend fun insertAll(entities: List<ArchivedPostEntity>): List<Long> {
            val result = mutableListOf<Long>()
            state.update { current ->
                val next = current.toMutableMap()
                entities.forEach { entity ->
                    val key = Triple(entity.boardCode, entity.threadId, entity.postId)
                    if (key !in next) {
                        next[key] = entity
                        result += 1L
                    } else {
                        result += -1L
                    }
                }
                next
            }
            return result
        }

        override suspend fun count(boardCode: String, threadId: Long): Int =
            getForThread(boardCode, threadId).size

        override suspend fun countWithMedia(boardCode: String, threadId: Long): Int =
            getForThread(boardCode, threadId).count { it.attachmentTim != null }

        override suspend fun deleteForThread(boardCode: String, threadId: Long) {
            state.update { current ->
                current.filterKeys { (board, thread, _) ->
                    !(board == boardCode && thread == threadId)
                }
            }
        }
    }

    private class FakeMediaDao : ArchiveMediaDao {
        private val state = MutableStateFlow<Map<String, ArchivedMediaEntity>>(emptyMap())
        private var nextId = 1L

        private fun sorted(entities: Collection<ArchivedMediaEntity>): List<ArchivedMediaEntity> =
            entities.sortedWith(
                compareByDescending<ArchivedMediaEntity> { it.downloadedAtMillis }
                    .thenByDescending { it.id },
            )

        override fun observeForThread(boardCode: String, threadId: Long): Flow<List<ArchivedMediaEntity>> =
            state.map { map ->
                sorted(map.values.filter { it.boardCode == boardCode && it.threadId == threadId })
            }

        override suspend fun getForThread(boardCode: String, threadId: Long): List<ArchivedMediaEntity> =
            sorted(
                state.value.values.filter {
                    it.boardCode == boardCode && it.threadId == threadId
                },
            )

        override suspend fun upsert(entity: ArchivedMediaEntity): Long {
            val existing = state.value[entity.mediaKey]
            val id = existing?.id ?: nextId++
            state.update { it + (entity.mediaKey to entity.copy(id = id)) }
            return id
        }

        override suspend fun countForThread(boardCode: String, threadId: Long): Int =
            state.value.values.count { it.boardCode == boardCode && it.threadId == threadId }

        override suspend fun deleteForThread(boardCode: String, threadId: Long) {
            state.update { current ->
                current.filterValues { !(it.boardCode == boardCode && it.threadId == threadId) }
            }
        }
    }

    private class Harness {
        val threadDao = FakeThreadDao()
        val postDao = FakePostDao()
        val mediaDao = FakeMediaDao()
        val threadRepository = FakeThreadRepository { _, _ ->
            FetchResult.Failure(DataError(DataErrorKind.NOT_FOUND, "not configured"))
        }
        var now = 1_000L
        val repository = RoomArchiveRepository(
            threadDao = threadDao,
            postDao = postDao,
            mediaDao = mediaDao,
            threadRepository = threadRepository,
            clock = { now },
        )
    }

    @Test
    fun watchSavesRawSnapshotAndIncrementalSyncDedupes() = runBlocking {
        val harness = Harness()
        val initialPosts = listOf(
            post(10L, isOp = true, comment = "&gt;green<br>OP"),
            post(11L, attachment = attachment(77L)),
        )
        harness.threadRepository.responder = {
            _, _ -> FetchResult.Success(thread(posts = initialPosts))
        }

        val watched = harness.repository.watchThread("G", 100L)

        assertTrue(watched is ArchiveSyncResult.Success)
        watched as ArchiveSyncResult.Success
        assertEquals(2, watched.addedPosts)
        assertEquals(ArchivedThreadStatus.ACTIVE, watched.thread.status)
        assertEquals(2, watched.thread.postCount)
        assertEquals(1, watched.thread.mediaCount)
        assertEquals("OP subject", watched.thread.subject)
        assertEquals("g", watched.thread.boardCode)

        val savedPosts = harness.repository.getPosts("g", 100L)
        assertEquals(listOf(10L, 11L), savedPosts.map { it.postId })
        // Raw comment is parsed into structured spans when read back from Room.
        assertFalse(savedPosts.first().parsedComment.isEmpty)
        assertTrue(savedPosts.first().parsedComment.plainText.contains("green"))
        assertEquals(77L, savedPosts.last().attachment?.tim)

        val incoming = listOf(
            post(10L, isOp = true, comment = "&gt;green<br>OP"),
            post(11L, attachment = attachment(77L)),
            post(12L),
            post(12L),
        )
        harness.threadRepository.responder = {
            _, _ -> FetchResult.Success(thread(posts = incoming, lastModifiedSeconds = 2000L))
        }
        harness.now = 2_000L

        val synced = harness.repository.syncThread("g", 100L)

        assertTrue(synced is ArchiveSyncResult.Success)
        synced as ArchiveSyncResult.Success
        assertEquals(1, synced.addedPosts)
        assertEquals(3, synced.thread.postCount)
        assertEquals(1, synced.thread.newPostCount)
        assertEquals(2000L, synced.thread.lastModifiedSeconds)
        assertEquals(listOf(10L, 11L, 12L), harness.repository.getPosts("g", 100L).map { it.postId })

        // A 304-style response adds nothing and resets the new-post count.
        harness.threadRepository.responder = { _, _ ->
            FetchResult.Success(thread(posts = incoming), notModified = true, servedFromCache = true)
        }
        val upToDate = harness.repository.syncThread("g", 100L)
        upToDate as ArchiveSyncResult.Success
        assertEquals(0, upToDate.addedPosts)
        assertEquals(0, upToDate.thread.newPostCount)
        assertTrue(upToDate.notModified)
        assertEquals(3, harness.repository.getPosts("g", 100L).size)
    }

    @Test
    fun watchWithLoadedSnapshotAvoidsExtraNetworkRequest() = runBlocking {
        val harness = Harness()
        val snapshot = thread(posts = listOf(post(10L, isOp = true), post(11L)))

        val result = harness.repository.watchThread("g", 100L, snapshot = snapshot)

        assertTrue(result is ArchiveSyncResult.Success)
        assertTrue(harness.threadRepository.requests.isEmpty())
        assertEquals(2, harness.repository.getPosts("g", 100L).size)
    }

    @Test
    fun sync404MarksArchived404WhileKeepingPostsAndMedia() = runBlocking {
        val harness = Harness()
        val snapshot = thread(posts = listOf(post(10L, isOp = true), post(11L, attachment = attachment())))
        harness.repository.watchThread("g", 100L, snapshot = snapshot)
        harness.repository.recordDownloadedMedia(
            DownloadedMediaItem(
                mediaUrl = "https://i.4cdn.org/g/55.png",
                boardCode = "g",
                threadId = 100L,
                postId = 11L,
                tim = 55L,
                extension = ".png",
                displayName = "g_55_pic.png",
                mimeType = "image/png",
                sizeBytes = 2048L,
                contentUri = "content://media/external/images/media/1",
                savedToGallery = true,
                downloadedAtMillis = 500L,
            ),
        )
        assertEquals(1, harness.repository.getMedia("g", 100L).size)

        harness.now = 2_500L
        harness.threadRepository.responder = { _, _ ->
            FetchResult.Failure(DataError(DataErrorKind.NOT_FOUND, "gone", httpCode = 404))
        }

        val result = harness.repository.syncThread("g", 100L)

        assertTrue(result is ArchiveSyncResult.NotFound)
        val thread = harness.repository.getThread("g", 100L)
        assertNotNull(thread)
        assertEquals(ArchivedThreadStatus.ARCHIVED_404, thread?.status)
        assertEquals(2_500L, thread?.lastCheckedAtMillis)
        assertEquals(2, harness.repository.getPosts("g", 100L).size)
        assertEquals(1, harness.repository.getMedia("g", 100L).size)
        assertEquals(1, thread?.savedMediaCount)
    }

    @Test
    fun statusTransitionsActivePausedAndArchived404() = runBlocking {
        val harness = Harness()
        val snapshot = thread(posts = listOf(post(10L, isOp = true), post(11L)))
        harness.repository.watchThread("g", 100L, snapshot = snapshot)
        assertEquals(ArchivedThreadStatus.ACTIVE, harness.repository.getThread("g", 100L)?.status)

        harness.repository.setPaused("g", 100L, paused = true)
        assertEquals(ArchivedThreadStatus.PAUSED, harness.repository.getThread("g", 100L)?.status)

        // Paused threads are skipped by batch sync.
        harness.threadRepository.responder = { _, _ ->
            FetchResult.Success(thread(posts = listOf(post(10L, isOp = true), post(11L))))
        }
        val summaryWhilePaused = harness.repository.syncAllActiveThreads()
        assertEquals(0, summaryWhilePaused.checkedThreads)
        assertTrue(harness.threadRepository.requests.isEmpty())

        harness.repository.setPaused("g", 100L, paused = false)
        assertEquals(ArchivedThreadStatus.ACTIVE, harness.repository.getThread("g", 100L)?.status)

        harness.repository.setPaused("g", 100L, paused = true)
        harness.threadRepository.responder = { _, _ ->
            FetchResult.Failure(DataError(DataErrorKind.NOT_FOUND, "gone", httpCode = 404))
        }
        val result = harness.repository.syncThread("g", 100L)
        assertTrue(result is ArchiveSyncResult.NotFound)
        assertEquals(ArchivedThreadStatus.ARCHIVED_404, harness.repository.getThread("g", 100L)?.status)

        // Pause/resume toggles are no-ops once a thread is archived (404).
        harness.repository.setPaused("g", 100L, paused = true)
        assertEquals(ArchivedThreadStatus.ARCHIVED_404, harness.repository.getThread("g", 100L)?.status)
        harness.repository.setPaused("g", 100L, paused = false)
        assertEquals(ArchivedThreadStatus.ARCHIVED_404, harness.repository.getThread("g", 100L)?.status)
    }

    @Test
    fun syncAllProcessesOnlyActiveThreadsAndReportsProgress() = runBlocking {
        val harness = Harness()
        val first = thread(posts = listOf(post(10L, threadId = 100L, isOp = true)))
        val second = thread(
            threadId = 200L,
            posts = listOf(post(20L, threadId = 200L, isOp = true)),
        )
        harness.repository.watchThread("g", 100L, snapshot = first)
        harness.repository.watchThread("g", 200L, snapshot = second)
        harness.repository.setPaused("g", 200L, paused = true)

        harness.threadRepository.responder = { _, threadId ->
            when (threadId) {
                100L -> FetchResult.Success(
                    thread(posts = listOf(post(10L, isOp = true), post(12L))),
                )

                else -> FetchResult.Failure(DataError(DataErrorKind.NOT_FOUND, "gone"))
            }
        }
        val progress = mutableListOf<Pair<Int, Int>>()

        val summary = harness.repository.syncAllActiveThreads { completed, total ->
            progress += completed to total
        }

        assertEquals(1, summary.syncedThreads)
        assertEquals(1, summary.addedPosts)
        assertEquals(0, summary.archived404Threads)
        assertEquals(0, summary.failedThreads)
        assertEquals(listOf(1 to 1), progress)
        assertEquals(listOf("g" to 100L), harness.threadRepository.requests)
        assertEquals(ArchivedThreadStatus.PAUSED, harness.repository.getThread("g", 200L)?.status)
    }

    @Test
    fun syncFailurePreservesSnapshotAndStatus() = runBlocking {
        val harness = Harness()
        harness.repository.watchThread(
            "g",
            100L,
            snapshot = thread(posts = listOf(post(10L, isOp = true), post(11L))),
        )
        harness.threadRepository.responder = { _, _ ->
            FetchResult.Failure(DataError(DataErrorKind.NETWORK, "offline"))
        }
        harness.now = 3_000L

        val result = harness.repository.syncThread("g", 100L)

        assertTrue(result is ArchiveSyncResult.Failure)
        val thread = harness.repository.getThread("g", 100L)
        assertEquals(ArchivedThreadStatus.ACTIVE, thread?.status)
        assertEquals(2, thread?.postCount)
        assertEquals(2, harness.repository.getPosts("g", 100L).size)
        assertEquals(3_000L, thread?.lastCheckedAtMillis)
    }

    @Test
    fun recordDownloadedMediaReplacesByKeyAndLinksToThreadThenUnwatchDeletes() = runBlocking {
        val harness = Harness()
        harness.repository.watchThread(
            "g",
            100L,
            snapshot = thread(posts = listOf(post(10L, isOp = true), post(11L, attachment = attachment(88L)))),
        )
        val item = DownloadedMediaItem(
            mediaUrl = "https://i.4cdn.org/g/88.png",
            boardCode = "g",
            threadId = 100L,
            postId = 11L,
            tim = 88L,
            extension = ".png",
            displayName = "g_88_pic.png",
            mimeType = "image/png",
            sizeBytes = 2048L,
            contentUri = "content://media/external/images/media/1",
            savedToGallery = true,
            downloadedAtMillis = 500L,
        )

        harness.repository.recordDownloadedMedia(item)
        val firstMedia = harness.repository.getMedia("g", 100L)
        assertEquals(1, firstMedia.size)
        assertEquals(1, harness.repository.getThread("g", 100L)?.savedMediaCount)
        assertEquals("content://media/external/images/media/1", firstMedia.single().contentUri)

        harness.repository.recordDownloadedMedia(
            item.copy(
                contentUri = "content://media/external/images/media/2",
                downloadedAtMillis = 600L,
            ),
        )
        val updatedMedia = harness.repository.getMedia("g", 100L)
        assertEquals(1, updatedMedia.size)
        assertEquals("content://media/external/images/media/2", updatedMedia.single().contentUri)
        assertEquals(1, harness.repository.getThread("g", 100L)?.savedMediaCount)

        harness.repository.unwatchThread("g", 100L)

        assertNull(harness.repository.getThread("g", 100L))
        assertTrue(harness.repository.getPosts("g", 100L).isEmpty())
        assertTrue(harness.repository.getMedia("g", 100L).isEmpty())
    }

    @Test
    fun pruneToLimitRemovesArchivedFirstThenOldestActive() = runBlocking {
        val harness = Harness()
        harness.now = 1_000L
        harness.repository.watchThread(
            "g",
            100L,
            snapshot = thread(threadId = 100L, posts = listOf(post(10L, threadId = 100L, isOp = true))),
        )
        harness.now = 2_000L
        harness.repository.watchThread(
            "g",
            200L,
            snapshot = thread(threadId = 200L, posts = listOf(post(20L, threadId = 200L, isOp = true))),
        )
        harness.now = 3_000L
        harness.repository.watchThread(
            "g",
            300L,
            snapshot = thread(threadId = 300L, posts = listOf(post(30L, threadId = 300L, isOp = true))),
        )

        // Mark thread 300 as gone (404) so it becomes ARCHIVED_404 (lowest prune priority).
        harness.threadRepository.responder = { _, _ ->
            FetchResult.Failure(DataError(DataErrorKind.NOT_FOUND, "gone", httpCode = 404))
        }
        harness.now = 4_000L
        harness.repository.syncThread("g", 300L)
        assertEquals(ArchivedThreadStatus.ARCHIVED_404, harness.repository.getThread("g", 300L)?.status)

        // Limit 2: archived 404 thread is pruned first even though it is the most recent.
        assertEquals(1, harness.repository.pruneToLimit(2))
        assertNull(harness.repository.getThread("g", 300L))
        assertNotNull(harness.repository.getThread("g", 100L))
        assertNotNull(harness.repository.getThread("g", 200L))

        // Limit 1: among remaining active threads the oldest updated one (100) goes.
        assertEquals(1, harness.repository.pruneToLimit(1))
        assertNull(harness.repository.getThread("g", 100L))
        assertNotNull(harness.repository.getThread("g", 200L))

        // Zero means unlimited and never prunes.
        assertEquals(0, harness.repository.pruneToLimit(0))
        assertNotNull(harness.repository.getThread("g", 200L))
    }

    @Test
    fun repositoryAppliesConfiguredThreadLimitAfterSnapshotWrites() = runBlocking {
        val harness = Harness()
        val limited = RoomArchiveRepository(
            threadDao = harness.threadDao,
            postDao = harness.postDao,
            mediaDao = harness.mediaDao,
            threadRepository = harness.threadRepository,
            clock = { harness.now },
            maxArchivedThreads = { 2 },
        )
        harness.threadRepository.responder = { _, threadId ->
            FetchResult.Success(
                thread(
                    threadId = threadId,
                    posts = listOf(post(threadId * 10, threadId = threadId, isOp = true)),
                ),
            )
        }

        harness.now = 1_000L
        limited.watchThread("g", 100L)
        harness.now = 2_000L
        limited.watchThread("g", 200L)
        harness.now = 3_000L
        limited.watchThread("g", 300L)

        assertNull(limited.getThread("g", 100L))
        assertNotNull(limited.getThread("g", 200L))
        assertNotNull(limited.getThread("g", 300L))
    }

    @Test
    fun multiTableMutationsExecuteInsideTransactions() = runBlocking {
        val harness = Harness()
        var transactionCount = 0
        val recordingRunner = object : ArchiveTransactionRunner {
            override suspend fun <T> runInTransaction(block: suspend () -> T): T {
                transactionCount++
                return block()
            }
        }
        val repo = RoomArchiveRepository(
            threadDao = harness.threadDao,
            postDao = harness.postDao,
            mediaDao = harness.mediaDao,
            threadRepository = harness.threadRepository,
            clock = { harness.now },
            transactionRunner = recordingRunner,
        )

        repo.watchThread("g", 100L, snapshot = thread(threadId = 100L, posts = listOf(post(10L, isOp = true))))
        assertEquals(1, transactionCount)

        repo.recordDownloadedMedia(
            DownloadedMediaItem(
                mediaUrl = "https://i.4cdn.org/g/55.png",
                boardCode = "g",
                threadId = 100L,
                postId = 10L,
                tim = 55L,
                extension = ".png",
                displayName = "g_55_pic.png",
                mimeType = "image/png",
                sizeBytes = 1024L,
                contentUri = "content://media/external/images/media/1",
                savedToGallery = true,
                downloadedAtMillis = 500L,
            ),
        )
        assertEquals(2, transactionCount)

        repo.watchThread("g", 200L, snapshot = thread(threadId = 200L, posts = listOf(post(20L, threadId = 200L, isOp = true))))
        assertEquals(3, transactionCount)

        assertEquals(1, repo.pruneToLimit(1))
        assertEquals(4, transactionCount)

        repo.unwatchThread("g", 200L)
        assertEquals(5, transactionCount)
    }
}
