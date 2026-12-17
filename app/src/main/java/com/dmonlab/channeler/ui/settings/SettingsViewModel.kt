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
import com.dmonlab.channeler.data.settings.AppSettingsRepository
import com.dmonlab.channeler.data.settings.LayoutType
import com.dmonlab.channeler.data.settings.ThemeMode
import com.dmonlab.channeler.data.settings.ThemePalette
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
            passAuthState = passAccount.authState.value,
        ),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        observeSettings()
        observeBoards()
        observeArchivePreferences()
        observePassAuth()
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    // ----- Appearance -----

    fun setThemeMode(mode: ThemeMode) = settingsRepository.setThemeMode(mode)

    fun setThemePalette(palette: ThemePalette) = settingsRepository.setThemePalette(palette)

    fun setUiScale(scale: Float) = settingsRepository.setUiScale(scale)

    fun setLayoutType(layoutType: LayoutType) = settingsRepository.setLayoutType(layoutType)

    fun setFontScale(scale: Float) = settingsRepository.setFontScale(scale)

    fun setAnimationsEnabled(enabled: Boolean) = settingsRepository.setAnimationsEnabled(enabled)

    fun setAnimationSpeed(speed: Float) = settingsRepository.setAnimationSpeed(speed)

    // ----- Media -----

    fun setVideoMutedByDefault(muted: Boolean) = settingsRepository.setVideoMutedByDefault(muted)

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
                )
            }
        }
    }
}
