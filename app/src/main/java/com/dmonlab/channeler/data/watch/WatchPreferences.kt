package com.dmonlab.channeler.data.watch

import android.content.Context
import com.dmonlab.channeler.data.settings.SettingsKeyValueStore
import com.dmonlab.channeler.data.settings.SharedPreferencesKeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Global defaults for the lite thread watcher and its inbox notifications. */
interface WatchPreferences {
    val backgroundChecksEnabled: StateFlow<Boolean>
    val checkIntervalMinutes: StateFlow<Int>
    val notificationsEnabled: StateFlow<Boolean>
    val autoWatchCreated: StateFlow<Boolean>
    val autoWatchReplied: StateFlow<Boolean>
    val createdWatchMode: StateFlow<WatchMode>
    val repliedWatchMode: StateFlow<WatchMode>
    val manualWatchMode: StateFlow<WatchMode>

    fun setBackgroundChecksEnabled(enabled: Boolean)
    fun setCheckIntervalMinutes(minutes: Int)
    fun setNotificationsEnabled(enabled: Boolean)
    fun setAutoWatchCreated(enabled: Boolean)
    fun setAutoWatchReplied(enabled: Boolean)
    fun setCreatedWatchMode(mode: WatchMode)
    fun setRepliedWatchMode(mode: WatchMode)
    fun setManualWatchMode(mode: WatchMode)
}

class SharedPreferencesWatchPreferences(
    private val store: SettingsKeyValueStore,
) : WatchPreferences {

    constructor(context: Context) : this(
        SharedPreferencesKeyValueStore(
            context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE),
        ),
    )

    private fun boolFlow(key: String, default: Boolean) =
        MutableStateFlow(store.getBoolean(key, default))

    private fun modeFlow(key: String, default: WatchMode): MutableStateFlow<WatchMode> {
        val stored = store.getString(key)
        return MutableStateFlow(WatchMode.entries.firstOrNull { it.name == stored } ?: default)
    }

    private val _backgroundChecksEnabled = boolFlow(KEY_BACKGROUND, true)
    override val backgroundChecksEnabled: StateFlow<Boolean> = _backgroundChecksEnabled.asStateFlow()

    private val _checkIntervalMinutes = MutableStateFlow(
        sanitizeWatchInterval(store.getInt(KEY_INTERVAL, DEFAULT_WATCH_INTERVAL_MINUTES)),
    )
    override val checkIntervalMinutes: StateFlow<Int> = _checkIntervalMinutes.asStateFlow()

    private val _notificationsEnabled = boolFlow(KEY_NOTIFICATIONS, true)
    override val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _autoWatchCreated = boolFlow(KEY_AUTO_CREATED, true)
    override val autoWatchCreated: StateFlow<Boolean> = _autoWatchCreated.asStateFlow()

    private val _autoWatchReplied = boolFlow(KEY_AUTO_REPLIED, true)
    override val autoWatchReplied: StateFlow<Boolean> = _autoWatchReplied.asStateFlow()

    private val _createdWatchMode = modeFlow(KEY_CREATED_MODE, WatchMode.ALL_POSTS)
    override val createdWatchMode: StateFlow<WatchMode> = _createdWatchMode.asStateFlow()

    private val _repliedWatchMode = modeFlow(KEY_REPLIED_MODE, WatchMode.DIRECT_REPLIES)
    override val repliedWatchMode: StateFlow<WatchMode> = _repliedWatchMode.asStateFlow()

    private val _manualWatchMode = modeFlow(KEY_MANUAL_MODE, WatchMode.ALL_POSTS)
    override val manualWatchMode: StateFlow<WatchMode> = _manualWatchMode.asStateFlow()

    override fun setBackgroundChecksEnabled(enabled: Boolean) =
        updateBool(KEY_BACKGROUND, _backgroundChecksEnabled, enabled)

    override fun setCheckIntervalMinutes(minutes: Int) {
        val value = sanitizeWatchInterval(minutes)
        if (_checkIntervalMinutes.value == value) return
        _checkIntervalMinutes.value = value
        store.putInt(KEY_INTERVAL, value)
    }

    override fun setNotificationsEnabled(enabled: Boolean) =
        updateBool(KEY_NOTIFICATIONS, _notificationsEnabled, enabled)

    override fun setAutoWatchCreated(enabled: Boolean) =
        updateBool(KEY_AUTO_CREATED, _autoWatchCreated, enabled)

    override fun setAutoWatchReplied(enabled: Boolean) =
        updateBool(KEY_AUTO_REPLIED, _autoWatchReplied, enabled)

    override fun setCreatedWatchMode(mode: WatchMode) = updateMode(KEY_CREATED_MODE, _createdWatchMode, mode)

    override fun setRepliedWatchMode(mode: WatchMode) = updateMode(KEY_REPLIED_MODE, _repliedWatchMode, mode)

    override fun setManualWatchMode(mode: WatchMode) = updateMode(KEY_MANUAL_MODE, _manualWatchMode, mode)

    private fun updateBool(key: String, flow: MutableStateFlow<Boolean>, value: Boolean) {
        if (flow.value == value) return
        flow.value = value
        store.putBoolean(key, value)
    }

    private fun updateMode(key: String, flow: MutableStateFlow<WatchMode>, value: WatchMode) {
        if (flow.value == value) return
        flow.value = value
        store.putString(key, value.name)
    }

    companion object {
        const val PREFERENCES_NAME = "watch_preferences"
        private const val KEY_BACKGROUND = "background_checks"
        private const val KEY_INTERVAL = "check_interval_minutes"
        private const val KEY_NOTIFICATIONS = "notifications"
        private const val KEY_AUTO_CREATED = "auto_watch_created"
        private const val KEY_AUTO_REPLIED = "auto_watch_replied"
        private const val KEY_CREATED_MODE = "created_mode"
        private const val KEY_REPLIED_MODE = "replied_mode"
        private const val KEY_MANUAL_MODE = "manual_mode"
    }
}
