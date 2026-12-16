package com.dmonlab.channeler.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.dmonlab.channeler.data.settings.AppSettings
import com.dmonlab.channeler.data.settings.ThemeMode
import com.dmonlab.channeler.data.settings.ThemePalette

/** Resolves the static fallback colour scheme for [palette] and [darkTheme]. */
fun staticColorSchemeFor(palette: ThemePalette, darkTheme: Boolean): ColorScheme =
    when (palette) {
        ThemePalette.DYNAMIC, ThemePalette.FOREST ->
            if (darkTheme) DarkColorScheme else LightColorScheme

        ThemePalette.BLUE -> if (darkTheme) BlueDarkColorScheme else BlueLightColorScheme
        ThemePalette.PURPLE -> if (darkTheme) PurpleDarkColorScheme else PurpleLightColorScheme
        ThemePalette.ORANGE -> if (darkTheme) OrangeDarkColorScheme else OrangeLightColorScheme
        ThemePalette.MONOCHROME ->
            if (darkTheme) MonochromeDarkColorScheme else MonochromeLightColorScheme
    }

/**
 * App-wide Material 3 theme.
 *
 * Supports System/Light/Dark mode, Dynamic Material You colours on Android 12+ with fixed
 * fallback palettes, UI element scaling (density), separate font-size scaling, and
 * animation settings exposed through [LocalAnimationSettings].
 */
@Composable
fun AppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    palette: ThemePalette = ThemePalette.DYNAMIC,
    uiScale: Float = AppSettings.DEFAULT_UI_SCALE,
    fontSizeScale: Float = AppSettings.DEFAULT_FONT_SCALE,
    animationsEnabled: Boolean = true,
    animationSpeed: Float = AppSettings.DEFAULT_ANIMATION_SPEED,
    windowBlurEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = when {
        palette == ThemePalette.DYNAMIC && dynamicAvailable -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        else -> staticColorSchemeFor(palette, darkTheme)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    // Scale dp-based UI elements and text independently while keeping the platform
    // density/fontScale baseline intact.
    val baseDensity = LocalDensity.current
    val density = remember(baseDensity, uiScale, fontSizeScale) {
        Density(
            density = baseDensity.density * uiScale,
            fontScale = baseDensity.fontScale * fontSizeScale,
        )
    }
    val animationSettings = remember(animationsEnabled, animationSpeed) {
        AnimationSettings(enabled = animationsEnabled, speed = animationSpeed)
    }
    val motionSpecs = remember(animationsEnabled, animationSpeed) {
        MotionSpecs(enabled = animationsEnabled, speed = animationSpeed)
    }
    // Real blur is opt-in and requires Android 12+. Content-layer blur (RenderEffect,
    // used by the media viewer) only needs the SDK gate; window backdrop blur (dialogs)
    // additionally needs a compositor that reports cross-window blur as enabled. When any
    // gate fails every translucent surface falls back to its crisp tonal layer.
    val crossWindowBlurEnabled = rememberCrossWindowBlurEnabled()
    val surfaceEffects = remember(animationsEnabled, windowBlurEnabled, crossWindowBlurEnabled) {
        val blurEnabled = windowBlurEnabled &&
            SurfaceEffects.resolveBlurEnabled(
                animationsEnabled = animationsEnabled,
                sdkInt = Build.VERSION.SDK_INT,
            )
        val windowBackdropBlurEnabled = SurfaceEffects.resolveBlurEnabled(
            animationsEnabled = animationsEnabled,
            sdkInt = Build.VERSION.SDK_INT,
            crossWindowBlurEnabled = crossWindowBlurEnabled,
            windowBlurEnabled = windowBlurEnabled,
        )
        SurfaceEffects(
            blurEnabled = blurEnabled,
            windowBackdropBlurEnabled = windowBackdropBlurEnabled,
        )
    }

    CompositionLocalProvider(
        LocalDensity provides density,
        LocalAnimationSettings provides animationSettings,
        LocalMotionSpecs provides motionSpecs,
        LocalSurfaceEffects provides surfaceEffects,
        LocalAppTextStyles provides AppTextStyles,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
