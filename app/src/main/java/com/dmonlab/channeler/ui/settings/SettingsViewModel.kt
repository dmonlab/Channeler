package com.dmonlab.channeler.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.archive.ArchiveSyncPreferences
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

/**
 * Owns the Settings screen: general app appearance/behaviour settings, board visibility,
 * download folder preferences and archival behaviour controls.
 */
class SettingsViewModel(
    private val settingsRepository: AppSettingsRepository,
    private val archiveSyncPreferences: ArchiveSyncPreferences,
    private val archiveRepository: ArchiveRepository,
    private val boardRepository: BoardRepository,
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
        ),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        observeSettings()
        observeBoards()
        observeArchivePreferences()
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
