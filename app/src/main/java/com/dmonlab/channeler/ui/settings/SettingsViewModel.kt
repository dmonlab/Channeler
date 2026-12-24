package com.dmonlab.channeler.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.archive.ArchiveSyncPreferences
import com.dmonlab.channeler.data.auth.PassAuthRepository
import com.dmonlab.channeler.data.auth.PassAuthState
import com.dmonlab.channeler.data.auth.PassLoginResult
import com.dmonlab.channeler.data.model.Board
import com.dmonlab.channeler.data.repository.ArchiveRepository
import com.dmonlab.channeler.data.repository.BoardRepository
import com.dmonlab.channeler.data.settings.AppSettings
import com.dmonlab.channeler.data.settings.AppSettingsRepository
import com.dmonlab.channeler.data.settings.BoardCategory
import com.dmonlab.channeler.data.settings.BoardVisibility
import com.dmonlab.channeler.data.settings.CardLayout
import com.dmonlab.channeler.data.settings.NsfwStartupMode
import com.dmonlab.channeler.data.settings.ReplyLayout
import com.dmonlab.channeler.data.settings.StartupScreen
import com.dmonlab.channeler.data.settings.ThemeMode
import com.dmonlab.channeler.data.settings.ThemePalette
import com.dmonlab.channeler.data.settings.ThreadControlsPlacement
import com.dmonlab.channeler.data.settings.ThumbnailAspectMode
import com.dmonlab.channeler.data.watch.WatchMode
import com.dmonlab.channeler.data.watch.WatchPreferences
import com.dmonlab.channeler.data.watch.WatchRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Login/logout and observable session state for 4chan Pass in Settings. */
interface PassAccountController {
    val authState: StateFlow<PassAuthState>
    suspend fun login(token: String, pin: String): PassLoginResult
    suspend fun logout()
}

private class PassAuthRepositoryController(
    private val repository: PassAuthRepository,
) : PassAccountController {
    override val authState: StateFlow<PassAuthState> get() = repository.authState
    override suspend fun login(token: String, pin: String): PassLoginResult =
        repository.login(token, pin)

    override suspend fun logout() = repository.logout()
}

/**
 * Owns the Settings screen: general app appearance/behaviour settings, board visibility,
 * download folder preferences, archival behaviour controls and 4chan Pass sign-in.
 */
class SettingsViewModel(
    private val settingsRepository: AppSettingsRepository,
    private val archiveSyncPreferences: ArchiveSyncPreferences,
    private val archiveRepository: ArchiveRepository,
    private val boardRepository: BoardRepository,
    private val passAccount: PassAccountController,
    private val onArchivePreferencesChanged: () -> Unit = {},
    private val watchPreferences: WatchPreferences? = null,
    private val watchRepository: WatchRepository? = null,
    private val onWatchPreferencesChanged: () -> Unit = {},
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            settings = settingsRepository.settings.value,
            boards = (boardRepository.boards as? StateFlow<List<Board>>)?.value.orEmpty(),
            backgroundSyncEnabled = archiveSyncPreferences.backgroundSyncEnabled.value,
            wifiOnly = archiveSyncPreferences.wifiOnly.value,
            syncIntervalMinutes = archiveSyncPreferences.syncIntervalMinutes.value,
            maxArchivedThreads = archiveSyncPreferences.maxArchivedThreads.value,
            saveAttachmentMedia = archiveSyncPreferences.saveAttachmentMedia.value,
            watchBackgroundChecksEnabled = watchPreferences?.backgroundChecksEnabled?.value ?: true,
            watchIntervalMinutes = watchPreferences?.checkIntervalMinutes?.value ?: 30,
            watchNotificationsEnabled = watchPreferences?.notificationsEnabled?.value ?: true,
            watchAutoCreated = watchPreferences?.autoWatchCreated?.value ?: true,
            watchAutoReplied = watchPreferences?.autoWatchReplied?.value ?: true,
            watchCreatedMode = watchPreferences?.createdWatchMode?.value ?: WatchMode.ALL_POSTS,
            watchRepliedMode = watchPreferences?.repliedWatchMode?.value ?: WatchMode.DIRECT_REPLIES,
            watchManualMode = watchPreferences?.manualWatchMode?.value ?: WatchMode.ALL_POSTS,
            passAuthState = passAccount.authState.value,
        ),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        observeSettings()
        observeBoards()
        observeArchivePreferences()
        observeWatchPreferences()
        observePassAuth()
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    // ----- Appearance -----

    fun setThemeMode(mode: ThemeMode) = settingsRepository.setThemeMode(mode)

    fun setThemePalette(palette: ThemePalette) = settingsRepository.setThemePalette(palette)

    fun setUiScale(scale: Float) = settingsRepository.setUiScale(scale)

    fun setCardLayout(layout: CardLayout) = settingsRepository.setCardLayout(layout)

    fun setReplyLayout(layout: ReplyLayout) = settingsRepository.setReplyLayout(layout)

    fun setBoardCardLayout(boardCode: String, layout: CardLayout?) =
        settingsRepository.setBoardCardLayout(boardCode, layout)

    fun setBoardReplyLayout(boardCode: String, layout: ReplyLayout?) =
        settingsRepository.setBoardReplyLayout(boardCode, layout)

    fun resetBoardLayoutOverride(boardCode: String) =
        settingsRepository.resetBoardLayoutOverride(boardCode)

    fun setFontScale(scale: Float) = settingsRepository.setFontScale(scale)

    fun setAnimationsEnabled(enabled: Boolean) = settingsRepository.setAnimationsEnabled(enabled)

    fun setAnimationSpeed(speed: Float) = settingsRepository.setAnimationSpeed(speed)

    // ----- Media -----

    fun setVideoMutedByDefault(muted: Boolean) = settingsRepository.setVideoMutedByDefault(muted)

    fun setThumbnailAspectMode(mode: ThumbnailAspectMode) =
        settingsRepository.setThumbnailAspectMode(mode)

    fun setHighQualityImagePreviews(enabled: Boolean) =
        settingsRepository.setHighQualityImagePreviews(enabled)

    fun setSyncThreadWithMediaViewer(enabled: Boolean) =
        settingsRepository.setSyncThreadWithMediaViewer(enabled)

    fun setThreadControlsPlacement(placement: ThreadControlsPlacement) =
        settingsRepository.setThreadControlsPlacement(placement)

    fun setThreadAutoRefreshEnabled(enabled: Boolean) =
        settingsRepository.setThreadAutoRefreshEnabled(enabled)

    fun setThreadAutoRefreshInterval(seconds: Int) =
        settingsRepository.setThreadAutoRefreshInterval(seconds)

    // ----- Developer -----

    fun setDebugBoardEnabled(enabled: Boolean) = settingsRepository.setDebugBoardEnabled(enabled)

    fun setStartupScreen(screen: StartupScreen) = settingsRepository.setStartupScreen(screen)

    // ----- 4chan Pass -----

    /** Signs in with the supplied token/PIN. Credentials are never stored or logged. */
    fun signInPass(token: String, pin: String) {
        val trimmedToken = token.trim()
        val trimmedPin = pin.trim()
        if (trimmedToken.isEmpty() || trimmedPin.isEmpty()) {
            _uiState.update {
                it.copy(passError = SettingsMessage(R.string.settings_pass_error_missing))
            }
            return
        }
        if (_uiState.value.isPassBusy) return
        _uiState.update { it.copy(isPassBusy = true, passError = null) }
        viewModelScope.launch {
            val result = try {
                passAccount.login(trimmedToken, trimmedPin)
            } catch (cancellation: CancellationException) {
                _uiState.update { it.copy(isPassBusy = false) }
                throw cancellation
            } catch (error: Exception) {
                PassLoginResult.NetworkError(error.message ?: "Sign in failed.")
            }
            val error = when (result) {
                is PassLoginResult.Success -> null
                PassLoginResult.InvalidCredentials -> SettingsMessage(
                    R.string.settings_pass_error_invalid,
                )

                is PassLoginResult.RateLimited -> {
                    val seconds = result.retryAfterSeconds
                    if (seconds != null && seconds > 0L) {
                        SettingsMessage(
                            R.string.settings_pass_error_rate_limited_seconds,
                            listOf(seconds),
                        )
                    } else {
                        SettingsMessage(R.string.settings_pass_error_rate_limited)
                    }
                }

                is PassLoginResult.NetworkError -> SettingsMessage(
                    R.string.settings_pass_error_network,
                    listOf(result.message),
                )
            }
            _uiState.update { it.copy(isPassBusy = false, passError = error) }
        }
    }

    fun signOutPass() {
        if (_uiState.value.isPassBusy) return
        _uiState.update { it.copy(isPassBusy = true, passError = null) }
        viewModelScope.launch {
            try {
                passAccount.logout()
                _uiState.update { it.copy(isPassBusy = false) }
            } catch (cancellation: CancellationException) {
                _uiState.update { it.copy(isPassBusy = false) }
                throw cancellation
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isPassBusy = false,
                        passError = SettingsMessage(
                            R.string.settings_pass_error_sign_out,
                            listOf(error.message ?: "Sign out failed."),
                        ),
                    )
                }
            }
        }
    }

    // ----- Boards -----

    fun setShowNsfwToggleOnHome(show: Boolean) = settingsRepository.setShowNsfwToggleOnHome(show)

    fun setShowNsfwBoards(show: Boolean) = settingsRepository.setShowNsfwBoards(show)

    fun setNsfwStartupMode(mode: NsfwStartupMode) =
        settingsRepository.setNsfwStartupMode(mode)

    fun setBlurNsfwMediaPreviews(blur: Boolean) =
        settingsRepository.setBlurNsfwMediaPreviews(blur)

    fun setBoardCategoriesEnabled(enabled: Boolean) =
        settingsRepository.setBoardCategoriesEnabled(enabled)

    fun addBoardCategory(name: String) {
        val normalized = name.trim().take(AppSettings.MAX_BOARD_CATEGORY_NAME_LENGTH)
        if (normalized.isEmpty()) return
        val current = _uiState.value.effectiveBoardCategories
        if (current.size >= AppSettings.MAX_BOARD_CATEGORIES) return
        if (current.any { it.name.equals(normalized, ignoreCase = true) }) return
        settingsRepository.setCustomBoardCategories(current + BoardCategory(normalized))
    }

    fun removeBoardCategory(name: String) {
        val current = _uiState.value.effectiveBoardCategories
        if (current.none { it.name == name }) return
        settingsRepository.setCustomBoardCategories(current.filterNot { it.name == name })
    }

    fun toggleBoardInCategory(categoryName: String, boardCode: String) {
        val current = _uiState.value.effectiveBoardCategories
        val target = current.firstOrNull { it.name == categoryName } ?: return
        val code = BoardVisibility.normalizeCode(boardCode)
        if (code.isEmpty()) return
        val included = code in target.boardCodes
        val next = current.map { category ->
            if (category.name == categoryName && !included) {
                category.copy(boardCodes = category.boardCodes + code)
            } else {
                category.copy(boardCodes = category.boardCodes - code)
            }
        }
        settingsRepository.setCustomBoardCategories(next)
    }

    fun resetBoardCategories() = settingsRepository.resetBoardCategories()

    fun setBoardVisible(boardCode: String, visible: Boolean) =
        settingsRepository.setBoardVisible(boardCode, visible)

    fun showAllBoards() = settingsRepository.setHiddenBoardCodes(emptySet())

    // ----- Downloads -----

    fun setDownloadSubfolder(subfolder: String) =
        settingsRepository.setDownloadSubfolder(subfolder)

    /** Persists a user-picked SAF tree URI (or clears it when null). */
    fun setDownloadTreeUri(treeUri: String?) = settingsRepository.setDownloadTreeUri(treeUri)

    // ----- Archival -----

    fun setBackgroundSyncEnabled(enabled: Boolean) {
        archiveSyncPreferences.setBackgroundSyncEnabled(enabled)
        onArchivePreferencesChanged()
    }

    fun setWifiOnly(enabled: Boolean) {
        archiveSyncPreferences.setWifiOnly(enabled)
        onArchivePreferencesChanged()
    }

    fun setSyncInterval(minutes: Int) {
        archiveSyncPreferences.setSyncIntervalMinutes(minutes)
        onArchivePreferencesChanged()
    }

    fun setMaxArchivedThreads(maxThreads: Int) {
        archiveSyncPreferences.setMaxArchivedThreads(maxThreads)
        onArchivePreferencesChanged()
        viewModelScope.launch {
            val limit = archiveSyncPreferences.maxArchivedThreads.value
            if (limit > 0) {
                try {
                    val removed = archiveRepository.pruneToLimit(limit)
                    showPruneMessage(removed)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    // Keep the preference change even if pruning transiently fails.
                }
            }
        }
    }

    fun setSaveAttachmentMedia(enabled: Boolean) {
        archiveSyncPreferences.setSaveAttachmentMedia(enabled)
    }

    fun setWatchBackgroundChecksEnabled(enabled: Boolean) {
        watchPreferences?.setBackgroundChecksEnabled(enabled)
        onWatchPreferencesChanged()
    }

    fun setWatchInterval(minutes: Int) {
        watchPreferences?.setCheckIntervalMinutes(minutes)
        onWatchPreferencesChanged()
    }

    fun setWatchNotificationsEnabled(enabled: Boolean) = watchPreferences?.setNotificationsEnabled(enabled)

    fun setWatchAutoCreated(enabled: Boolean) = watchPreferences?.setAutoWatchCreated(enabled)

    fun setWatchAutoReplied(enabled: Boolean) = watchPreferences?.setAutoWatchReplied(enabled)

    fun setWatchCreatedMode(mode: WatchMode) = watchPreferences?.setCreatedWatchMode(mode)

    fun setWatchRepliedMode(mode: WatchMode) = watchPreferences?.setRepliedWatchMode(mode)

    fun setWatchManualMode(mode: WatchMode) = watchPreferences?.setManualWatchMode(mode)

    fun clearWatchData() {
        viewModelScope.launch {
            try {
                watchRepository?.clearAll()
                _uiState.update {
                    it.copy(message = SettingsMessage(R.string.settings_watcher_cleared))
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                _uiState.update { it.copy(message = SettingsMessage(R.string.settings_watcher_clear_help)) }
            }
        }
    }

    fun pruneArchivedThreads() {
        viewModelScope.launch {
            try {
                val limit = archiveSyncPreferences.maxArchivedThreads.value
                val removed = if (limit > 0) {
                    archiveRepository.pruneToLimit(limit)
                } else {
                    0
                }
                showPruneMessage(removed)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(message = SettingsMessage(R.string.settings_archive_prune_failed))
                }
            }
        }
    }

    private fun showPruneMessage(removed: Int) {
        _uiState.update {
            it.copy(
                message = if (removed > 0) {
                    SettingsMessage(R.string.settings_archive_pruned, listOf(removed))
                } else {
                    SettingsMessage(R.string.settings_archive_no_prune)
                },
            )
        }
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
    }

    private fun observeBoards() {
        viewModelScope.launch {
            boardRepository.boards.collect { boards ->
                _uiState.update { it.copy(boards = boards) }
            }
        }
    }

    private fun observeWatchPreferences() {
        val prefs = watchPreferences ?: return
        viewModelScope.launch {
            combine(
                prefs.backgroundChecksEnabled,
                prefs.checkIntervalMinutes,
                prefs.notificationsEnabled,
                prefs.autoWatchCreated,
            ) { background, interval, notifications, autoCreated ->
                WatchPrefsA(background, interval, notifications, autoCreated)
            }.combine(prefs.autoWatchReplied) { a, autoReplied ->
                a.copy(autoReplied = autoReplied)
            }.combine(prefs.createdWatchMode) { a, mode -> a.copy(createdMode = mode) }
                .combine(prefs.repliedWatchMode) { a, mode -> a.copy(repliedMode = mode) }
                .combine(prefs.manualWatchMode) { a, mode -> a.copy(manualMode = mode) }
                .collect { a ->
                    _uiState.update {
                        it.copy(
                            watchBackgroundChecksEnabled = a.background,
                            watchIntervalMinutes = a.interval,
                            watchNotificationsEnabled = a.notifications,
                            watchAutoCreated = a.autoCreated,
                            watchAutoReplied = a.autoReplied,
                            watchCreatedMode = a.createdMode,
                            watchRepliedMode = a.repliedMode,
                            watchManualMode = a.manualMode,
                        )
                    }
                }
        }
    }

    private data class WatchPrefsA(
        val background: Boolean,
        val interval: Int,
        val notifications: Boolean,
        val autoCreated: Boolean,
        val autoReplied: Boolean = true,
        val createdMode: WatchMode = WatchMode.ALL_POSTS,
        val repliedMode: WatchMode = WatchMode.DIRECT_REPLIES,
        val manualMode: WatchMode = WatchMode.ALL_POSTS,
    )

    private fun observePassAuth() {
        viewModelScope.launch {
            passAccount.authState.collect { authState ->
                _uiState.update { it.copy(passAuthState = authState) }
            }
        }
    }

    private fun observeArchivePreferences() {
        viewModelScope.launch {
            combine(
                archiveSyncPreferences.backgroundSyncEnabled,
                archiveSyncPreferences.wifiOnly,
                archiveSyncPreferences.syncIntervalMinutes,
                archiveSyncPreferences.maxArchivedThreads,
                archiveSyncPreferences.saveAttachmentMedia,
            ) { backgroundSync, wifiOnly, interval, maxThreads, saveMedia ->
                ArchivePreferencesSnapshot(
                    backgroundSyncEnabled = backgroundSync,
                    wifiOnly = wifiOnly,
                    syncIntervalMinutes = interval,
                    maxArchivedThreads = maxThreads,
                    saveAttachmentMedia = saveMedia,
                )
            }.collect { snapshot ->
                _uiState.update {
                    it.copy(
                        backgroundSyncEnabled = snapshot.backgroundSyncEnabled,
                        wifiOnly = snapshot.wifiOnly,
                        syncIntervalMinutes = snapshot.syncIntervalMinutes,
                        maxArchivedThreads = snapshot.maxArchivedThreads,
                        saveAttachmentMedia = snapshot.saveAttachmentMedia,
                    )
                }
            }
        }
    }

    private data class ArchivePreferencesSnapshot(
        val backgroundSyncEnabled: Boolean,
        val wifiOnly: Boolean,
        val syncIntervalMinutes: Int,
        val maxArchivedThreads: Int,
        val saveAttachmentMedia: Boolean,
    )

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ChannelerApplication
                val container = application.container
                SettingsViewModel(
                    settingsRepository = container.settingsRepository,
                    archiveSyncPreferences = container.archiveSyncPreferences,
                    archiveRepository = container.archiveRepository,
                    boardRepository = container.boardRepository,
                    passAccount = PassAuthRepositoryController(container.passAuthRepository),
                    onArchivePreferencesChanged = {
                        com.dmonlab.channeler.data.work.ArchiveSyncScheduler.schedulePeriodic(
                            application,
                            container.archiveSyncPreferences,
                        )
                    },
                    watchPreferences = container.watchPreferences,
                    watchRepository = container.watchRepository,
                    onWatchPreferencesChanged = {
                        com.dmonlab.channeler.data.work.WatchSyncScheduler.schedulePeriodic(application)
                    },
                )
            }
        }
    }
}
