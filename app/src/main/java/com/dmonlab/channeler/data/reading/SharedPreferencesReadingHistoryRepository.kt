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
) : ReadingHistoryRepository {

    private val _viewedThreads = MutableStateFlow(loadSet(KEY_VIEWED_THREADS))
    override val viewedThreads: StateFlow<Set<String>> = _viewedThreads.asStateFlow()

    private val _viewedMedia = MutableStateFlow(loadSet(KEY_VIEWED_MEDIA))
    override val viewedMedia: StateFlow<Set<String>> = _viewedMedia.asStateFlow()

    private val _viewedPosts = MutableStateFlow(loadSet(KEY_VIEWED_POSTS))
    override val viewedPosts: StateFlow<Set<String>> = _viewedPosts.asStateFlow()

    override fun markThreadViewed(boardCode: String, threadId: Long) {
        addToSet(
            KEY_VIEWED_THREADS,
            ReadingHistoryRepository.threadKey(boardCode, threadId),
            _viewedThreads,
        )
    }

    override fun markMediaViewed(boardCode: String, tim: Long) {
        if (tim <= 0L) return
        addToSet(KEY_VIEWED_MEDIA, ReadingHistoryRepository.mediaKey(boardCode, tim), _viewedMedia)
    }

    override fun markPostsViewed(boardCode: String, threadId: Long, postIds: Collection<Long>) {
        if (postIds.isEmpty()) return
        val keys = postIds
            .filter { it > 0L }
            .map { ReadingHistoryRepository.postKey(boardCode, threadId, it) }
            .toSet()
        mergeIntoSet(KEY_VIEWED_POSTS, keys, _viewedPosts)
    }

    override fun saveReadPosition(boardCode: String, threadId: Long, index: Int) {
        store.putInt(positionKey(boardCode, threadId), if (index < 0) 0 else index)
    }

    override fun clearReadPosition(boardCode: String, threadId: Long) {
        store.remove(positionKey(boardCode, threadId))
    }

    override fun readPosition(boardCode: String, threadId: Long): Int? {
        val value = store.getInt(positionKey(boardCode, threadId), -1)
        return if (value >= 0) value else null
    }

    private fun loadSet(key: String): Set<String> =
        store.getStringSet(key)?.toSet() ?: emptySet()

    private fun addToSet(key: String, value: String, flow: MutableStateFlow<Set<String>>) {
        if (value in flow.value) return
        val next = flow.value + value
        store.putStringSet(key, next)
        flow.value = next
    }

    private fun mergeIntoSet(key: String, values: Set<String>, flow: MutableStateFlow<Set<String>>) {
        val additions = values - flow.value
        if (additions.isEmpty()) return
        val next = flow.value + additions
        store.putStringSet(key, next)
        flow.value = next
    }

    private fun positionKey(boardCode: String, threadId: Long): String =
        "read_pos_${boardCode}_$threadId"

    companion object {
        const val PREFERENCES_NAME = "channeler_reading_history"

        private const val KEY_VIEWED_THREADS = "viewed_threads"
        private const val KEY_VIEWED_MEDIA = "viewed_media"
        private const val KEY_VIEWED_POSTS = "viewed_posts"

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
