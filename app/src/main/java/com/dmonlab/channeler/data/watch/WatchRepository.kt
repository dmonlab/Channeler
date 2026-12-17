package com.dmonlab.channeler.data.watch

import com.dmonlab.channeler.data.model.DataErrorKind
import com.dmonlab.channeler.data.model.FetchResult
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.data.repository.ThreadRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Platform notification hook; a no-op is used in tests and when notifications are off. */
fun interface WatchNotifier {
    fun notifyItems(items: List<InboxItem>)
}

enum class WatchCheckOutcome {
    UPDATED,
    BASELINE_SET,
    NOT_MODIFIED,
    PAUSED,
    ENDED,
    FAILED,
}

data class WatchCheckResult(
    val outcome: WatchCheckOutcome,
    val newItems: List<InboxItem> = emptyList(),
    val error: String? = null,
)

interface WatchRepository {
    val threads: Flow<List<WatchedThread>>
    val inbox: Flow<List<InboxItem>>
    val unreadCount: Flow<Int>

    fun observeThread(boardCode: String, threadId: Long): Flow<WatchedThread?>

    suspend fun getThread(boardCode: String, threadId: Long): WatchedThread?

    /** Records a successfully submitted post and applies auto-watch defaults. */
    suspend fun recordOwnPost(
        boardCode: String,
        threadId: Long,
        postId: Long,
        isOp: Boolean,
        excerpt: String,
    )

    suspend fun addManualWatch(
        boardCode: String,
        threadId: Long,
        mode: WatchMode,
        intervalMinutes: Int,
        notificationsEnabled: Boolean,
    ): WatchedThread

    suspend fun recordPostReceipt(boardCode: String, threadId: Long, postId: Long, excerpt: String)

    /** Tracks an existing post so DIRECT_REPLIES watches notify on its replies. */
    suspend fun trackPost(boardCode: String, threadId: Long, postId: Long, excerpt: String) {}

    suspend fun checkThread(boardCode: String, threadId: Long): WatchCheckResult

    suspend fun checkDue(nowMillis: Long = System.currentTimeMillis()): WatchSyncSummary

    suspend fun setMode(boardCode: String, threadId: Long, mode: WatchMode)
    suspend fun setNotificationsEnabled(boardCode: String, threadId: Long, enabled: Boolean)
    suspend fun setIntervalMinutes(boardCode: String, threadId: Long, minutes: Int)
    suspend fun setPaused(boardCode: String, threadId: Long, paused: Boolean)
    suspend fun removeThread(boardCode: String, threadId: Long)

    suspend fun markRead(itemId: Long)
    suspend fun markThreadRead(boardCode: String, threadId: Long)
    suspend fun markAllRead()
    suspend fun clearReadInbox()
    suspend fun clearAll()
}

class RoomWatchRepository(
    private val dao: WatchDao,
    private val threadRepository: ThreadRepository,
    private val preferences: WatchPreferences,
    private val notifier: WatchNotifier = WatchNotifier { },
) : WatchRepository {

    override val threads: Flow<List<WatchedThread>> =
        dao.observeThreads().map { list -> list.map { it.toModel() } }

    override val inbox: Flow<List<InboxItem>> =
        dao.observeInbox().map { list -> list.map { it.toModel() } }

    override val unreadCount: Flow<Int> = inbox.map { items -> items.count { !it.isRead } }

    override fun observeThread(boardCode: String, threadId: Long): Flow<WatchedThread?> =
        dao.observeThread(boardCode, threadId).map { it?.toModel() }

    override suspend fun getThread(boardCode: String, threadId: Long): WatchedThread? =
        dao.getThread(boardCode, threadId)?.toModel()

    override suspend fun recordOwnPost(
        boardCode: String,
        threadId: Long,
        postId: Long,
        isOp: Boolean,
        excerpt: String,
    ) {
        if (postId <= 0L) return
        val board = normalizeBoard(boardCode)
        dao.deleteInvalidOwnPosts()
        dao.upsertOwnPost(
            OwnPostEntity(
                boardCode = board,
                threadId = threadId,
                postId = postId,
                isOp = isOp,
                excerpt = excerpt.take(EXCERPT_LIMIT),
                recordedAtMillis = System.currentTimeMillis(),
            ),
        )
        val shouldWatch = if (isOp) {
            preferences.autoWatchCreated.value
        } else {
            preferences.autoWatchReplied.value
        }
        if (!shouldWatch) return
        val existing = dao.getThread(board, threadId)
        if (existing != null) {
            if (existing.lastSeenPostId < postId) {
                dao.upsertThread(existing.copy(lastSeenPostId = postId))
            }
            return
        }
        val source = if (isOp) WatchSource.CREATED else WatchSource.REPLIED
        val mode = if (isOp) {
            preferences.createdWatchMode.value
        } else {
            preferences.repliedWatchMode.value
        }
        dao.upsertThread(
            WatchedThreadEntity(
                boardCode = board,
                threadId = threadId,
                subject = null,
                excerpt = excerpt.take(EXCERPT_LIMIT),
                source = source.name,
                mode = mode.name,
                status = WatchStatus.ACTIVE.name,
                notificationsEnabled = true,
                intervalMinutes = preferences.checkIntervalMinutes.value,
                baselinePending = false,
                lastSeenPostId = postId,
                lastCheckedAtMillis = 0L,
                lastError = null,
                addedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun trackPost(boardCode: String, threadId: Long, postId: Long, excerpt: String) {
        if (postId <= 0L) return
        val board = normalizeBoard(boardCode)
        dao.deleteInvalidOwnPosts()
        dao.upsertOwnPost(
            OwnPostEntity(
                boardCode = board,
                threadId = threadId,
                postId = postId,
                isOp = false,
                excerpt = excerpt.take(EXCERPT_LIMIT),
                recordedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun addManualWatch(
        boardCode: String,
        threadId: Long,
        mode: WatchMode,
        intervalMinutes: Int,
        notificationsEnabled: Boolean,
    ): WatchedThread {
        val board = normalizeBoard(boardCode)
        val entity = WatchedThreadEntity(
            boardCode = board,
            threadId = threadId,
            subject = null,
            excerpt = "",
            source = WatchSource.MANUAL.name,
            mode = mode.name,
            status = WatchStatus.ACTIVE.name,
            notificationsEnabled = notificationsEnabled,
            intervalMinutes = sanitizeWatchInterval(intervalMinutes),
            baselinePending = true,
            lastSeenPostId = 0L,
            lastCheckedAtMillis = 0L,
            lastError = null,
            addedAtMillis = System.currentTimeMillis(),
        )
        dao.upsertThread(entity)
        return entity.toModel()
    }

    override suspend fun recordPostReceipt(
        boardCode: String,
        threadId: Long,
        postId: Long,
        excerpt: String,
    ) {
        val board = normalizeBoard(boardCode)
        val item = InboxItem(
            boardCode = board,
            threadId = threadId,
            postId = postId,
            kind = InboxItemKind.OWN_POST_CONFIRMED,
            title = "Your post was published",
            excerpt = excerpt.take(EXCERPT_LIMIT),
            createdAtMillis = System.currentTimeMillis(),
        )
        val id = dao.insertInboxItem(item.toEntity())
        if (id > 0L && preferences.notificationsEnabled.value) {
            notifier.notifyItems(listOf(item.copy(id = id)))
        }
    }

    override suspend fun checkThread(boardCode: String, threadId: Long): WatchCheckResult {
        val board = normalizeBoard(boardCode)
        val entity = dao.getThread(board, threadId)
            ?: return WatchCheckResult(WatchCheckOutcome.FAILED, error = "Thread is not watched")
        if (entity.status != WatchStatus.ACTIVE.name) {
            return WatchCheckResult(WatchCheckOutcome.PAUSED)
        }
        val now = System.currentTimeMillis()
        return when (val result = threadRepository.getThread(board, threadId)) {
            is FetchResult.Success -> {
                val thread = result.data
                val seen = entity.lastSeenPostId
                val maxPostId = thread.posts.maxOfOrNull { it.postId } ?: seen
                if (entity.baselinePending) {
                    dao.upsertThread(
                        entity.copy(
                            subject = thread.op.subject,
                            excerpt = thread.posts.firstOrNull { it.isOp }?.parsedComment?.plainText
                                ?.take(EXCERPT_LIMIT)
                                ?: entity.excerpt,
                            baselinePending = false,
                            lastSeenPostId = maxOf(seen, maxPostId),
                            lastCheckedAtMillis = now,
                            lastError = null,
                        ),
                    )
                    return WatchCheckResult(WatchCheckOutcome.BASELINE_SET)
                }
                dao.deleteInvalidOwnPosts()
                val ownIds = dao.ownPostIds(board, threadId).toSet()
                val mode = WatchMode.entries.firstOrNull { it.name == entity.mode } ?: WatchMode.ALL_POSTS
                val newPosts = thread.posts
                    .filter { it.postId > seen }
                    .filter { post -> !post.isOwnOrOpInSameThread(post, ownIds, entity.source) }
                    .filter { post -> mode == WatchMode.DIRECT_REPLIES && post.quotesOneOf(ownIds) || mode != WatchMode.DIRECT_REPLIES }
                val newItems = newPosts.map { post ->
                    InboxItem(
                        boardCode = board,
                        threadId = threadId,
                        postId = post.postId,
                        kind = InboxItemKind.WATCH_UPDATE,
                        title = thread.op.subject?.takeIf { it.isNotBlank() }
                            ?: post.authorName?.takeIf { it.isNotBlank() }
                            ?: "New reply in /$board/",
                        excerpt = post.parsedComment.plainText.take(EXCERPT_LIMIT),
                        createdAtMillis = post.timestampSeconds.takeIf { it > 0L }?.times(1000L) ?: now,
                    )
                }
                val inserted = newItems.mapNotNull { item ->
                    val id = dao.insertInboxItem(item.toEntity())
                    if (id > 0L) item.copy(id = id) else null
                }
                dao.upsertThread(
                    entity.copy(
                        subject = thread.op.subject ?: entity.subject,
                        excerpt = thread.posts.firstOrNull { it.isOp }?.parsedComment?.plainText
                            ?.take(EXCERPT_LIMIT)
                            ?: entity.excerpt,
                        lastSeenPostId = maxOf(seen, maxPostId),
                        lastCheckedAtMillis = now,
                        lastError = null,
                    ),
                )
                if (inserted.isNotEmpty() && entity.notificationsEnabled && preferences.notificationsEnabled.value) {
                    notifier.notifyItems(inserted)
                }
                WatchCheckResult(WatchCheckOutcome.UPDATED, newItems = inserted)
            }

            is FetchResult.Failure -> {
                if (result.error.kind == DataErrorKind.NOT_FOUND) {
                    val recentlyPosted = (entity.source == WatchSource.CREATED.name ||
                        entity.source == WatchSource.REPLIED.name) &&
                        now - entity.addedAtMillis < NEW_POST_VISIBILITY_GRACE_MILLIS
                    if (recentlyPosted) {
                        // Freshly created threads/replies can briefly 404 while 4chan
                        // propagates them; keep watching instead of marking them ended.
                        dao.upsertThread(
                            entity.copy(
                                lastCheckedAtMillis = now,
                                lastError = result.error.message,
                            ),
                        )
                        WatchCheckResult(WatchCheckOutcome.FAILED, error = result.error.message)
                    } else {
                        dao.upsertThread(
                            entity.copy(
                                status = WatchStatus.ENDED.name,
                                lastCheckedAtMillis = now,
                                lastError = result.error.message,
                            ),
                        )
                        WatchCheckResult(WatchCheckOutcome.ENDED, error = result.error.message)
                    }
                } else {
                    dao.upsertThread(
                        entity.copy(
                            lastCheckedAtMillis = now,
                            lastError = result.error.message,
                        ),
                    )
                    WatchCheckResult(WatchCheckOutcome.FAILED, error = result.error.message)
                }
            }
        }
    }

    override suspend fun checkDue(nowMillis: Long): WatchSyncSummary {
        dao.deleteInvalidOwnPosts()
        var checked = 0
        var newItems = 0
        var failed = 0
        var ended = 0
        for (entity in dao.getThreads().map { it.toModel() }) {
            if (!entity.isDue(nowMillis)) continue
            checked++
            when (val result = checkThread(entity.boardCode, entity.threadId)) {
                is WatchCheckResult -> {
                    newItems += result.newItems.size
                    if (result.outcome == WatchCheckOutcome.FAILED) failed++
                    if (result.outcome == WatchCheckOutcome.ENDED) ended++
                }
            }
        }
        return WatchSyncSummary(checked, newItems, failed, ended)
    }

    override suspend fun setMode(boardCode: String, threadId: Long, mode: WatchMode) =
        updateThread(boardCode, threadId) { it.copy(mode = mode.name) }

    override suspend fun setNotificationsEnabled(boardCode: String, threadId: Long, enabled: Boolean) =
        updateThread(boardCode, threadId) { it.copy(notificationsEnabled = enabled) }

    override suspend fun setIntervalMinutes(boardCode: String, threadId: Long, minutes: Int) =
        updateThread(boardCode, threadId) { it.copy(intervalMinutes = sanitizeWatchInterval(minutes)) }

    override suspend fun setPaused(boardCode: String, threadId: Long, paused: Boolean) =
        updateThread(boardCode, threadId) {
            if (it.status == WatchStatus.ENDED.name) it
            else it.copy(status = if (paused) WatchStatus.PAUSED.name else WatchStatus.ACTIVE.name)
        }

    override suspend fun removeThread(boardCode: String, threadId: Long) {
        val board = normalizeBoard(boardCode)
        dao.deleteThread(board, threadId)
        dao.deleteOwnPosts(board, threadId)
        dao.deleteThreadKindInbox(board, threadId, InboxItemKind.WATCH_UPDATE.name)
    }

    override suspend fun markRead(itemId: Long) = dao.markRead(itemId)

    override suspend fun markThreadRead(boardCode: String, threadId: Long) =
        dao.markThreadRead(normalizeBoard(boardCode), threadId)

    override suspend fun markAllRead() = dao.markAllRead()

    override suspend fun clearReadInbox() = dao.deleteReadInbox()

    override suspend fun clearAll() {
        dao.deleteAllThreads()
        dao.deleteAllOwnPosts()
        dao.deleteAllInbox()
    }

    private suspend fun updateThread(
        boardCode: String,
        threadId: Long,
        transform: (WatchedThreadEntity) -> WatchedThreadEntity,
    ) {
        val board = normalizeBoard(boardCode)
        val entity = dao.getThread(board, threadId) ?: return
        dao.upsertThread(transform(entity))
    }

    private fun Post.isOwnOrOpInSameThread(post: Post, ownIds: Set<Long>, source: String): Boolean =
        post.postId in ownIds || (post.isOp && source == WatchSource.CREATED.name)

    private fun Post.quotesOneOf(ownIds: Set<Long>): Boolean =
        ownIds.isNotEmpty() && quotedPostIds().any { it in ownIds }

    private fun normalizeBoard(raw: String): String =
        raw.trim().trim('/').lowercase()

    private fun WatchedThreadEntity.toModel() = WatchedThread(
        boardCode = boardCode,
        threadId = threadId,
        subject = subject,
        excerpt = excerpt,
        source = WatchSource.entries.firstOrNull { it.name == source } ?: WatchSource.MANUAL,
        mode = WatchMode.entries.firstOrNull { it.name == mode } ?: WatchMode.ALL_POSTS,
        status = WatchStatus.entries.firstOrNull { it.name == status } ?: WatchStatus.ACTIVE,
        notificationsEnabled = notificationsEnabled,
        intervalMinutes = sanitizeWatchInterval(intervalMinutes),
        baselinePending = baselinePending,
        lastSeenPostId = lastSeenPostId,
        lastCheckedAtMillis = lastCheckedAtMillis,
        lastError = lastError,
        addedAtMillis = addedAtMillis,
    )

    private fun InboxItemEntity.toModel() = InboxItem(
        id = id,
        boardCode = boardCode,
        threadId = threadId,
        postId = postId,
        kind = InboxItemKind.entries.firstOrNull { it.name == kind } ?: InboxItemKind.WATCH_UPDATE,
        title = title,
        excerpt = excerpt,
        createdAtMillis = createdAtMillis,
        isRead = isRead,
    )

    private fun InboxItem.toEntity() = InboxItemEntity(
        boardCode = boardCode,
        threadId = threadId,
        postId = postId,
        kind = kind.name,
        title = title,
        excerpt = excerpt,
        createdAtMillis = createdAtMillis,
        isRead = isRead,
    )

    companion object {
        const val EXCERPT_LIMIT = 240
        const val NEW_POST_VISIBILITY_GRACE_MILLIS = 120_000L
    }
}
