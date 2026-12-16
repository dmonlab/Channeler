package com.dmonlab.channeler.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dmonlab.channeler.ui.navigation.AppShell
import com.dmonlab.channeler.ui.theme.AppTheme
import com.dmonlab.channeler.ui.theme.LocalAppSettings

@Composable
fun ChannelerApp(appViewModel: AppViewModel = viewModel(factory = AppViewModel.factory())) {
    val settings by appViewModel.settings.collectAsStateWithLifecycle()

    CompositionLocalProvider(LocalAppSettings provides settings) {
        AppTheme(
            themeMode = settings.themeMode,
            palette = settings.themePalette,
            uiScale = settings.uiScale,
            fontSizeScale = settings.fontSizeScale,
            animationsEnabled = settings.animationsEnabled,
            animationSpeed = settings.animationSpeed,
            windowBlurEnabled = settings.windowBlurEnabled,
        ) {
            AppShell()
        }
    }
}
