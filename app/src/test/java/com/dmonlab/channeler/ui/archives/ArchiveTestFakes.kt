package com.dmonlab.channeler.ui.archives

import com.dmonlab.channeler.data.archive.ArchiveSyncPreferences
import com.dmonlab.channeler.data.archive.ArchiveThreadKey
import com.dmonlab.channeler.data.archive.ArchivedMedia
import com.dmonlab.channeler.data.archive.ArchivedThread
import com.dmonlab.channeler.data.archive.ArchivedThreadStatus
import com.dmonlab.channeler.data.filter.FilterRule
import com.dmonlab.channeler.data.media.DownloadedMediaItem
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.data.repository.ArchiveRepository
import com.dmonlab.channeler.data.repository.ArchiveSyncResult
import com.dmonlab.channeler.data.repository.ArchiveSyncSummary
import com.dmonlab.channeler.data.repository.FilterRuleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeArchiveRepository : ArchiveRepository {

    val threadsFlow = MutableStateFlow<List<ArchivedThread>>(emptyList())
    private val threadStates = MutableStateFlow<Map<Pair<String, Long>, ArchivedThread?>>(emptyMap())
    private val postStates = MutableStateFlow<Map<Pair<String, Long>, List<Post>>>(emptyMap())
    private val mediaStates = MutableStateFlow<Map<Pair<String, Long>, List<ArchivedMedia>>>(emptyMap())

    val syncedThreads = mutableListOf<Pair<String, Long>>()
    val unwatchedThreads = mutableListOf<Pair<String, Long>>()
    val pausedCalls = mutableListOf<Triple<String, Long, Boolean>>()
    val recordedMedia = mutableListOf<DownloadedMediaItem>()
    var syncAllCalls = 0
    var syncResultProvider: (String, Long) -> ArchiveSyncResult = { board, threadId ->
        ArchiveSyncResult.Success(
            thread = ArchivedThread(boardCode = board, threadId = threadId),
            addedPosts = 0,
        )
    }
    var syncAllSummary = ArchiveSyncSummary()
    var progressSteps: List<Pair<Int, Int>> = emptyList()

    override val threads: Flow<List<ArchivedThread>> = threadsFlow

    override fun observeThread(boardCode: String, threadId: Long): Flow<ArchivedThread?> {
        val key = key(boardCode, threadId)
        return threadStates.map { it[key] }
    }

    override fun observePosts(boardCode: String, threadId: Long): Flow<List<Post>> {
        val key = key(boardCode, threadId)
        return postStates.map { it[key].orEmpty() }
    }

    override fun observeMedia(boardCode: String, threadId: Long): Flow<List<ArchivedMedia>> {
        val key = key(boardCode, threadId)
        return mediaStates.map { it[key].orEmpty() }
    }

    fun setArchivedThread(thread: ArchivedThread) {
        val key = key(thread.boardCode, thread.threadId)
        threadStates.update { it + (key to thread) }
        threadsFlow.update { threads ->
            threads.filterNot {
                it.boardCode == thread.boardCode && it.threadId == thread.threadId
            } + thread
        }
    }

    fun setPosts(boardCode: String, threadId: Long, posts: List<Post>) {
        postStates.update { it + (key(boardCode, threadId) to posts) }
    }

    fun setMedia(boardCode: String, threadId: Long, media: List<ArchivedMedia>) {
        mediaStates.update { it + (key(boardCode, threadId) to media) }
    }

    override suspend fun getThread(boardCode: String, threadId: Long): ArchivedThread? {
        val key = key(boardCode, threadId)
        return threadStates.value[key] ?: threadsFlow.value.firstOrNull {
            ArchiveThreadKey.normalizeBoardCode(it.boardCode) == key.first && it.threadId == key.second
        }
    }

    override suspend fun getPosts(boardCode: String, threadId: Long): List<Post> =
        postStates.value[key(boardCode, threadId)].orEmpty()

    override suspend fun getMedia(boardCode: String, threadId: Long): List<ArchivedMedia> =
        mediaStates.value[key(boardCode, threadId)].orEmpty()

    override suspend fun watchThread(
        boardCode: String,
        threadId: Long,
        snapshot: ChanThread?,
    ): ArchiveSyncResult = ArchiveSyncResult.Success(
        thread = ArchivedThread(
            boardCode = ArchiveThreadKey.normalizeBoardCode(boardCode),
            threadId = threadId,
            postCount = snapshot?.posts?.size ?: 0,
        ),
        addedPosts = snapshot?.posts?.size ?: 0,
    )

    override suspend fun unwatchThread(boardCode: String, threadId: Long) {
        val normalized = ArchiveThreadKey.normalizeBoardCode(boardCode)
        unwatchedThreads += normalized to threadId
        threadStates.update { it - (normalized to threadId) }
        threadsFlow.update { threads ->
            threads.filterNot {
                ArchiveThreadKey.normalizeBoardCode(it.boardCode) == normalized && it.threadId == threadId
            }
        }
        postStates.update { it - (normalized to threadId) }
        mediaStates.update { it - (normalized to threadId) }
    }

    override suspend fun syncThread(boardCode: String, threadId: Long): ArchiveSyncResult {
        val normalized = ArchiveThreadKey.normalizeBoardCode(boardCode)
        syncedThreads += normalized to threadId
        return syncResultProvider(normalized, threadId)
    }

    override suspend fun syncAllActiveThreads(
        allowMetered: Boolean,
        onProgress: (completed: Int, total: Int) -> Unit,
    ): ArchiveSyncSummary {
        syncAllCalls++
        progressSteps.forEach { (completed, total) -> onProgress(completed, total) }
        return syncAllSummary
    }

    override suspend fun setPaused(boardCode: String, threadId: Long, paused: Boolean) {
        val normalized = ArchiveThreadKey.normalizeBoardCode(boardCode)
        pausedCalls += Triple(normalized, threadId, paused)
        val key = normalized to threadId
        val existing = threadStates.value[key] ?: return
        val nextStatus = when {
            paused && existing.status == ArchivedThreadStatus.ACTIVE -> ArchivedThreadStatus.PAUSED
            !paused && existing.status == ArchivedThreadStatus.PAUSED -> ArchivedThreadStatus.ACTIVE
            else -> existing.status
        }
        setArchivedThread(existing.copy(status = nextStatus))
    }

    override suspend fun updateThreadPreferences(
        boardCode: String,
        threadId: Long,
        wifiOnly: Boolean?,
        syncIntervalMinutes: Int?,
    ) = Unit

    override suspend fun recordDownloadedMedia(item: DownloadedMediaItem) {
        recordedMedia += item
    }

    val pruneLimitCalls = mutableListOf<Int>()
    var pruneRemoved = 0

    override suspend fun pruneToLimit(maxThreads: Int): Int {
        pruneLimitCalls += maxThreads
        return pruneRemoved
    }

    private fun key(boardCode: String, threadId: Long): Pair<String, Long> =
        ArchiveThreadKey.normalizeBoardCode(boardCode) to threadId
}

class FakeFilterRuleRepository(
    initialRules: List<FilterRule> = emptyList(),
) : FilterRuleRepository {

    val rulesFlow = MutableStateFlow(initialRules)
    override val rules: Flow<List<FilterRule>> = rulesFlow

    override suspend fun getRules(): List<FilterRule> = rulesFlow.value

    override suspend fun getEnabledRules(): List<FilterRule> = rulesFlow.value.filter { it.isEnabled }

    override suspend fun saveRule(rule: FilterRule): FilterRule = rule

    override suspend fun setRuleEnabled(id: Long, enabled: Boolean) = Unit

    override suspend fun deleteRule(id: Long) = Unit
}

class FakeArchiveSyncPreferences(
    initialWifiOnly: Boolean = false,
    initialIntervalMinutes: Int = 30,
) : ArchiveSyncPreferences {

    private val _wifiOnly = MutableStateFlow(initialWifiOnly)
    override val wifiOnly: StateFlow<Boolean> = _wifiOnly.asStateFlow()

    private val _syncIntervalMinutes = MutableStateFlow(initialIntervalMinutes)
    override val syncIntervalMinutes: StateFlow<Int> = _syncIntervalMinutes.asStateFlow()

    private val _backgroundSyncEnabled = MutableStateFlow(true)
    override val backgroundSyncEnabled: StateFlow<Boolean> = _backgroundSyncEnabled.asStateFlow()

    private val _maxArchivedThreads = MutableStateFlow(100)
    override val maxArchivedThreads: StateFlow<Int> = _maxArchivedThreads.asStateFlow()

    private val _saveAttachmentMedia = MutableStateFlow(true)
    override val saveAttachmentMedia: StateFlow<Boolean> = _saveAttachmentMedia.asStateFlow()

    var wifiOnlyChanges = 0
    var intervalChanges = 0
    var backgroundSyncChanges = 0
    var maxArchivedThreadChanges = 0
    var saveAttachmentMediaChanges = 0

    override fun setWifiOnly(enabled: Boolean) {
        wifiOnlyChanges++
        _wifiOnly.value = enabled
    }

    override fun setSyncIntervalMinutes(minutes: Int) {
        intervalChanges++
        _syncIntervalMinutes.value = minutes.coerceAtLeast(ArchiveThreadKey.MIN_SYNC_INTERVAL_MINUTES)
    }

    override fun setBackgroundSyncEnabled(enabled: Boolean) {
        backgroundSyncChanges++
        _backgroundSyncEnabled.value = enabled
    }

    override fun setMaxArchivedThreads(maxThreads: Int) {
        maxArchivedThreadChanges++
        _maxArchivedThreads.value = maxThreads.coerceAtLeast(0)
    }

    override fun setSaveAttachmentMedia(enabled: Boolean) {
        saveAttachmentMediaChanges++
        _saveAttachmentMedia.value = enabled
    }
}
