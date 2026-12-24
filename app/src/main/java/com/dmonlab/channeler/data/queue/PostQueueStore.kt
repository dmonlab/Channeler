package com.dmonlab.channeler.data.queue

import android.content.Context
import androidx.core.content.edit
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/** Persists the single active image batch so process death pauses instead of losing it. */
interface PostQueueStore {
    fun load(): PostQueueBatch?
    fun save(batch: PostQueueBatch?)
}

class SharedPreferencesPostQueueStore(
    context: Context,
) : PostQueueStore {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )
    private val adapter = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()
        .adapter(PostQueueBatch::class.java)

    override fun load(): PostQueueBatch? {
        val raw = preferences.getString(KEY_BATCH, null) ?: return null
        return runCatching { adapter.fromJson(raw) }.getOrNull()
    }

    override fun save(batch: PostQueueBatch?) {
        if (batch == null) {
            preferences.edit { remove(KEY_BATCH) }
        } else {
            val raw = runCatching { adapter.toJson(batch) }.getOrNull() ?: return
            preferences.edit { putString(KEY_BATCH, raw) }
        }
    }

    private companion object {
        const val PREFERENCES_NAME = "post_image_queue"
        const val KEY_BATCH = "active_batch"
    }
}
