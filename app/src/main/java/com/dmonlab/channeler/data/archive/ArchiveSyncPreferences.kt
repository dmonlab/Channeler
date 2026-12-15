package com.dmonlab.channeler.data.archive

import android.content.Context
import com.dmonlab.channeler.data.settings.SettingsKeyValueStore
import com.dmonlab.channeler.data.settings.SharedPreferencesKeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Global archive preferences shared by the Settings screen, Archives tab, WorkManager
 * scheduler and download policy.
 *
 * The sync interval is always clamped to [ArchiveThreadKey.MIN_SYNC_INTERVAL_MINUTES],
 * matching Android's 15-minute floor for periodic WorkManager work.
 */
interface ArchiveSyncPreferences {
    val wifiOnly: StateFlow<Boolean>
    val syncIntervalMinutes: StateFlow<Int>

    /** Global switch for periodic background sync; when off periodic work is cancelled. */
    val backgroundSyncEnabled: StateFlow<Boolean>

    /** Maximum number of archived threads to keep; `0` means unlimited. */
    val maxArchivedThreads: StateFlow<Int>

    /**
     * `true` stores text and attachment media; `false` is text-only archive mode, where
     * attachment downloads for watched threads are skipped while thread/post records
     * and filter rules are still preserved.
     */
    val saveAttachmentMedia: StateFlow<Boolean>

    fun setWifiOnly(enabled: Boolean)

    fun setSyncIntervalMinutes(minutes: Int)

    fun setBackgroundSyncEnabled(enabled: Boolean)

    fun setMaxArchivedThreads(maxThreads: Int)

    fun setSaveAttachmentMedia(enabled: Boolean)
}

/**
 * SharedPreferences-backed implementation with in-memory StateFlows for UI observation.
 */
class SharedPreferencesArchiveSyncPreferences(
    private val store: SettingsKeyValueStore,
) : ArchiveSyncPreferences {

    constructor(context: Context) : this(
        SharedPreferencesKeyValueStore(
            context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE),
        ),
    )

    private val _wifiOnly = MutableStateFlow(store.getBoolean(KEY_WIFI_ONLY, false))
    override val wifiOnly: StateFlow<Boolean> = _wifiOnly.asStateFlow()

    private val _syncIntervalMinutes = MutableStateFlow(
        sanitizeInterval(
            store.getInt(KEY_SYNC_INTERVAL, ArchiveThreadKey.DEFAULT_SYNC_INTERVAL_MINUTES),
        ),
    )
    override val syncIntervalMinutes: StateFlow<Int> = _syncIntervalMinutes.asStateFlow()

    private val _backgroundSyncEnabled = MutableStateFlow(
        store.getBoolean(KEY_BACKGROUND_SYNC, true),
    )
    override val backgroundSyncEnabled: StateFlow<Boolean> = _backgroundSyncEnabled.asStateFlow()

    private val _maxArchivedThreads = MutableStateFlow(
        sanitizeMaxArchivedThreads(
            store.getInt(KEY_MAX_ARCHIVED_THREADS, DEFAULT_MAX_ARCHIVED_THREADS),
        ),
    )
    override val maxArchivedThreads: StateFlow<Int> = _maxArchivedThreads.asStateFlow()

    private val _saveAttachmentMedia = MutableStateFlow(
        store.getBoolean(KEY_SAVE_ATTACHMENT_MEDIA, true),
    )
    override val saveAttachmentMedia: StateFlow<Boolean> = _saveAttachmentMedia.asStateFlow()

    override fun setWifiOnly(enabled: Boolean) {
        if (_wifiOnly.value == enabled) return
        _wifiOnly.value = enabled
        store.putBoolean(KEY_WIFI_ONLY, enabled)
    }

    override fun setSyncIntervalMinutes(minutes: Int) {
        val sanitized = sanitizeInterval(minutes)
        if (_syncIntervalMinutes.value == sanitized) return
        _syncIntervalMinutes.value = sanitized
        store.putInt(KEY_SYNC_INTERVAL, sanitized)
    }

    override fun setBackgroundSyncEnabled(enabled: Boolean) {
        if (_backgroundSyncEnabled.value == enabled) return
        _backgroundSyncEnabled.value = enabled
        store.putBoolean(KEY_BACKGROUND_SYNC, enabled)
    }

    override fun setMaxArchivedThreads(maxThreads: Int) {
        val sanitized = sanitizeMaxArchivedThreads(maxThreads)
        if (_maxArchivedThreads.value == sanitized) return
        _maxArchivedThreads.value = sanitized
        store.putInt(KEY_MAX_ARCHIVED_THREADS, sanitized)
    }

    override fun setSaveAttachmentMedia(enabled: Boolean) {
        if (_saveAttachmentMedia.value == enabled) return
        _saveAttachmentMedia.value = enabled
        store.putBoolean(KEY_SAVE_ATTACHMENT_MEDIA, enabled)
    }

    companion object {
        const val PREFERENCES_NAME = "archive_sync_preferences"
        const val DEFAULT_MAX_ARCHIVED_THREADS = 100
        const val UNLIMITED_MAX_ARCHIVED_THREADS = 0
        const val MAX_MAX_ARCHIVED_THREADS = 10_000

        private const val KEY_WIFI_ONLY = "wifi_only"
        private const val KEY_SYNC_INTERVAL = "sync_interval_minutes"
        private const val KEY_BACKGROUND_SYNC = "background_sync_enabled"
        private const val KEY_MAX_ARCHIVED_THREADS = "max_archived_threads"
        private const val KEY_SAVE_ATTACHMENT_MEDIA = "save_attachment_media"

        fun sanitizeInterval(minutes: Int): Int =
            minutes.coerceAtLeast(ArchiveThreadKey.MIN_SYNC_INTERVAL_MINUTES)

        fun sanitizeMaxArchivedThreads(maxThreads: Int): Int = when {
            maxThreads < 0 -> DEFAULT_MAX_ARCHIVED_THREADS
            maxThreads > MAX_MAX_ARCHIVED_THREADS -> MAX_MAX_ARCHIVED_THREADS
            else -> maxThreads
        }
    }
}
