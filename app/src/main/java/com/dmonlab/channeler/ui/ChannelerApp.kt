package com.dmonlab.channeler.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.ui.navigation.AppShell
import com.dmonlab.channeler.ui.theme.AppTheme
import com.dmonlab.channeler.ui.theme.LocalAppSettings
import com.dmonlab.channeler.ui.theme.LocalReadingHistory

@Composable
fun ChannelerApp(appViewModel: AppViewModel = viewModel(factory = AppViewModel.factory())) {
    val settings by appViewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val readingHistory = remember(context) {
        (context.applicationContext as? ChannelerApplication)?.container?.readingHistoryRepository
    }

    CompositionLocalProvider(
        LocalAppSettings provides settings,
        LocalReadingHistory provides readingHistory,
    ) {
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
