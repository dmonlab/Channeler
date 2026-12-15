package com.dmonlab.channeler.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.data.settings.AppSettings
import com.dmonlab.channeler.data.settings.AppSettingsRepository
import kotlinx.coroutines.flow.StateFlow

/**
 * App-wide UI state holder exposing the persisted [AppSettings] StateFlow so the root
 * composable can apply theme, scaling and animation preferences without recreating the
 * Activity.
 */
class AppViewModel(
    settingsRepository: AppSettingsRepository,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ChannelerApplication
                AppViewModel(application.container.settingsRepository)
            }
        }
    }
}
