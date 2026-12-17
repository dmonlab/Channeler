package com.dmonlab.channeler.data.navigation

import android.content.Context
import com.dmonlab.channeler.data.settings.SettingsKeyValueStore
import com.dmonlab.channeler.data.settings.SharedPreferencesKeyValueStore

enum class SavedLocationKind {
    BOARDS,
    CATALOG,
    THREAD,
    ARCHIVES,
    ARCHIVED_THREAD,
    FILTERS,
    SETTINGS,
}

data class SavedLocation(
    val kind: SavedLocationKind,
    val boardCode: String? = null,
    val threadId: Long? = null,
)

/** Persists the last meaningful navigation destination for opt-in launch restoration. */
interface LastLocationStore {
    fun load(): SavedLocation?
    fun save(location: SavedLocation)
    fun clear()
}

class SharedPreferencesLastLocationStore(
    private val store: SettingsKeyValueStore,
) : LastLocationStore {

    constructor(context: Context) : this(
        SharedPreferencesKeyValueStore(
            context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE),
        ),
    )

    override fun load(): SavedLocation? {
        val kind = store.getString(KEY_KIND)
            ?.let { name -> SavedLocationKind.entries.firstOrNull { it.name == name } }
            ?: return null
        val board = store.getString(KEY_BOARD)?.takeIf { it.isNotBlank() }
        val threadId = store.getString(KEY_THREAD_ID)?.toLongOrNull()?.takeIf { it > 0L }
        return when (kind) {
            SavedLocationKind.CATALOG -> if (board != null) SavedLocation(kind, board) else null
            SavedLocationKind.THREAD ->
                if (board != null && threadId != null) SavedLocation(kind, board, threadId) else null
            SavedLocationKind.ARCHIVED_THREAD ->
                if (board != null && threadId != null) SavedLocation(kind, board, threadId) else null
            else -> SavedLocation(kind)
        }
    }

    override fun save(location: SavedLocation) {
        store.putString(KEY_KIND, location.kind.name)
        val board = location.boardCode
        if (board.isNullOrBlank()) store.remove(KEY_BOARD) else store.putString(KEY_BOARD, board)
        val threadId = location.threadId
        if (threadId == null || threadId <= 0L) {
            store.remove(KEY_THREAD_ID)
        } else {
            store.putString(KEY_THREAD_ID, threadId.toString())
        }
    }

    override fun clear() {
        store.remove(KEY_KIND)
        store.remove(KEY_BOARD)
        store.remove(KEY_THREAD_ID)
    }

    companion object {
        const val PREFERENCES_NAME = "last_location"
        private const val KEY_KIND = "kind"
        private const val KEY_BOARD = "board_code"
        private const val KEY_THREAD_ID = "thread_id"
    }
}
