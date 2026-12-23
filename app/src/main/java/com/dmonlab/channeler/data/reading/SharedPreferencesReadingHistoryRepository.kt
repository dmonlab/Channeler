package com.dmonlab.channeler.data.reading

import android.content.Context
import com.dmonlab.channeler.data.settings.SharedPreferencesKeyValueStore
import com.dmonlab.channeler.data.settings.SettingsKeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * [ReadingHistoryRepository] backed by a [SettingsKeyValueStore] (SharedPreferences in
 * production, in-memory fake in JVM tests).
 *
 * Sets are kept in memory as hot StateFlows and mirrored to the store on every change, so
 * observers react immediately while views survive app restarts.
 */
class SharedPreferencesReadingHistoryRepository(
    private val store: SettingsKeyValueStore,
    private val maxViewedThreads: Int = DEFAULT_MAX_VIEWED_THREADS,
    private val maxViewedMedia: Int = DEFAULT_MAX_VIEWED_MEDIA,
    private val maxViewedPosts: Int = DEFAULT_MAX_VIEWED_POSTS,
    private val maxReadPositions: Int = DEFAULT_MAX_READ_POSITIONS,
) : ReadingHistoryRepository {

    init {
        require(maxViewedThreads > 0) { "maxViewedThreads must be positive" }
        require(maxViewedMedia > 0) { "maxViewedMedia must be positive" }
        require(maxViewedPosts > 0) { "maxViewedPosts must be positive" }
        require(maxReadPositions > 0) { "maxReadPositions must be positive" }
    }

    private val lock = Any()

    private val viewedThreadsSet: LinkedHashSet<String> =
        loadOrderedSet(KEY_VIEWED_THREADS, KEY_VIEWED_THREADS_ORDER, maxViewedThreads)
    private val _viewedThreads = MutableStateFlow<Set<String>>(viewedThreadsSet.toSet())
    override val viewedThreads: StateFlow<Set<String>> = _viewedThreads.asStateFlow()

    private val viewedMediaSet: LinkedHashSet<String> =
        loadOrderedSet(KEY_VIEWED_MEDIA, KEY_VIEWED_MEDIA_ORDER, maxViewedMedia)
    private val _viewedMedia = MutableStateFlow<Set<String>>(viewedMediaSet.toSet())
    override val viewedMedia: StateFlow<Set<String>> = _viewedMedia.asStateFlow()

    private val viewedPostsSet: LinkedHashSet<String> =
        loadOrderedSet(KEY_VIEWED_POSTS, KEY_VIEWED_POSTS_ORDER, maxViewedPosts)
    private val _viewedPosts = MutableStateFlow<Set<String>>(viewedPostsSet.toSet())
    override val viewedPosts: StateFlow<Set<String>> = _viewedPosts.asStateFlow()

    private val readPositionKeys: LinkedHashSet<String> =
        loadReadPositionKeys(maxReadPositions)

    override fun markThreadViewed(boardCode: String, threadId: Long) {
        addToSet(
            orderKey = KEY_VIEWED_THREADS_ORDER,
            value = ReadingHistoryRepository.threadKey(boardCode, threadId),
            backing = viewedThreadsSet,
            maxSize = maxViewedThreads,
            flow = _viewedThreads,
        )
    }

    override fun markMediaViewed(boardCode: String, tim: Long) {
        if (tim <= 0L) return
        addToSet(
            orderKey = KEY_VIEWED_MEDIA_ORDER,
            value = ReadingHistoryRepository.mediaKey(boardCode, tim),
            backing = viewedMediaSet,
            maxSize = maxViewedMedia,
            flow = _viewedMedia,
        )
    }

    override fun markPostsViewed(boardCode: String, threadId: Long, postIds: Collection<Long>) {
        if (postIds.isEmpty()) return
        val keys = postIds
            .filter { it > 0L }
            .map { ReadingHistoryRepository.postKey(boardCode, threadId, it) }
        if (keys.isEmpty()) return
        mergeIntoSet(
            orderKey = KEY_VIEWED_POSTS_ORDER,
            values = keys,
            backing = viewedPostsSet,
            maxSize = maxViewedPosts,
            flow = _viewedPosts,
        )
    }

    override fun saveReadPosition(boardCode: String, threadId: Long, index: Int) {
        val key = positionKey(boardCode, threadId)
        val clamped = if (index < 0) 0 else index
        synchronized(lock) {
            store.putInt(key, clamped)
            readPositionKeys.remove(key)
            readPositionKeys.add(key)
            while (readPositionKeys.size > maxReadPositions) {
                val oldest = readPositionKeys.iterator().next()
                readPositionKeys.remove(oldest)
                store.remove(oldest)
            }
            store.putString(KEY_READ_POSITION_ORDER, encodeOrder(readPositionKeys))
        }
    }

    override fun clearReadPosition(boardCode: String, threadId: Long) {
        val key = positionKey(boardCode, threadId)
        synchronized(lock) {
            store.remove(key)
            if (readPositionKeys.remove(key)) {
                store.putString(KEY_READ_POSITION_ORDER, encodeOrder(readPositionKeys))
            }
        }
    }

    override fun readPosition(boardCode: String, threadId: Long): Int? {
        val value = synchronized(lock) {
            store.getInt(positionKey(boardCode, threadId), -1)
        }
        return if (value >= 0) value else null
    }

    private fun loadOrderedSet(
        legacyKey: String,
        orderKey: String,
        maxSize: Int,
    ): LinkedHashSet<String> {
        val ordered = LinkedHashSet<String>()
        val rawOrder = store.getString(orderKey)
        if (!rawOrder.isNullOrEmpty()) {
            rawOrder.split('\n').forEach { entry ->
                if (entry.isNotEmpty()) ordered.add(entry)
            }
        }
        val legacy = store.getStringSet(legacyKey)
        val hadLegacy = !legacy.isNullOrEmpty()
        if (hadLegacy) {
            legacy.forEach { entry ->
                if (entry.isNotEmpty()) ordered.add(entry)
            }
        }
        val pruned = trimToLimit(ordered, maxSize)
        if (hadLegacy || pruned) {
            store.putString(orderKey, encodeOrder(ordered))
            if (hadLegacy) {
                store.remove(legacyKey)
            }
        }
        return ordered
    }

    private fun loadReadPositionKeys(maxSize: Int): LinkedHashSet<String> {
        val ordered = LinkedHashSet<String>()
        val rawOrder = store.getString(KEY_READ_POSITION_ORDER)
        if (!rawOrder.isNullOrEmpty()) {
            rawOrder.split('\n').forEach { entry ->
                if (entry.isNotEmpty()) ordered.add(entry)
            }
        }
        var changed = false
        while (ordered.size > maxSize) {
            val oldest = ordered.iterator().next()
            ordered.remove(oldest)
            store.remove(oldest)
            changed = true
        }
        if (changed) {
            store.putString(KEY_READ_POSITION_ORDER, encodeOrder(ordered))
        }
        return ordered
    }

    private fun addToSet(
        orderKey: String,
        value: String,
        backing: LinkedHashSet<String>,
        maxSize: Int,
        flow: MutableStateFlow<Set<String>>,
    ) {
        synchronized(lock) {
            if (value in backing) return
            backing.add(value)
            trimToLimit(backing, maxSize)
            store.putString(orderKey, encodeOrder(backing))
            flow.value = backing.toSet()
        }
    }

    private fun mergeIntoSet(
        orderKey: String,
        values: Collection<String>,
        backing: LinkedHashSet<String>,
        maxSize: Int,
        flow: MutableStateFlow<Set<String>>,
    ) {
        synchronized(lock) {
            var addedAny = false
            for (value in values) {
                if (backing.add(value)) {
                    addedAny = true
                }
            }
            if (!addedAny) return
            trimToLimit(backing, maxSize)
            store.putString(orderKey, encodeOrder(backing))
            flow.value = backing.toSet()
        }
    }

    private fun trimToLimit(set: LinkedHashSet<String>, maxSize: Int): Boolean {
        var trimmed = false
        val iterator = set.iterator()
        while (set.size > maxSize && iterator.hasNext()) {
            iterator.next()
            iterator.remove()
            trimmed = true
        }
        return trimmed
    }

    private fun encodeOrder(entries: Collection<String>): String =
        entries.joinToString("\n")

    private fun positionKey(boardCode: String, threadId: Long): String =
        "read_pos_${boardCode}_$threadId"

    companion object {
        const val PREFERENCES_NAME = "channeler_reading_history"

        const val DEFAULT_MAX_VIEWED_THREADS = 500
        const val DEFAULT_MAX_VIEWED_MEDIA = 2_000
        const val DEFAULT_MAX_VIEWED_POSTS = 5_000
        const val DEFAULT_MAX_READ_POSITIONS = 500

        private const val KEY_VIEWED_THREADS = "viewed_threads"
        private const val KEY_VIEWED_MEDIA = "viewed_media"
        private const val KEY_VIEWED_POSTS = "viewed_posts"

        private const val KEY_VIEWED_THREADS_ORDER = "viewed_threads_order"
        private const val KEY_VIEWED_MEDIA_ORDER = "viewed_media_order"
        private const val KEY_VIEWED_POSTS_ORDER = "viewed_posts_order"
        private const val KEY_READ_POSITION_ORDER = "read_pos_order"

        /** Production factory reading/writing the app's reading-history SharedPreferences. */
        fun create(context: Context): SharedPreferencesReadingHistoryRepository =
            SharedPreferencesReadingHistoryRepository(
                SharedPreferencesKeyValueStore(
                    context.applicationContext.getSharedPreferences(
                        PREFERENCES_NAME,
                        Context.MODE_PRIVATE,
                    ),
                ),
            )
    }
}
