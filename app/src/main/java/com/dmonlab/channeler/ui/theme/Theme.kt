package com.dmonlab.channeler.ui.theme

import android.animation.ValueAnimator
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

/**
 * Resolves the complete static Multicolor fallback scheme. Dynamic selection falls back
 * to the same static palette when the platform palette is unavailable.
 */
fun staticColorSchemeFor(
    @Suppress("UNUSED_PARAMETER") palette: ThemePalette,
    darkTheme: Boolean,
): ColorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

/**
 * App-wide theme. One active scheme is resolved: the locked static Multicolor palette by
 * default, or direct OS/dynamic roles when the explicit Wallpaper colours setting is on
 * and supported. One resolved signature palette drives pills, badges, glyphs, hero cards
 * and the six category slots.
 */
@Composable
fun AppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    palette: ThemePalette = ThemePalette.MULTICOLOR,
    uiScale: Float = AppSettings.DEFAULT_UI_SCALE,
    fontSizeScale: Float = AppSettings.DEFAULT_FONT_SCALE,
    animationsEnabled: Boolean = true,
    animationSpeed: Float = AppSettings.DEFAULT_ANIMATION_SPEED,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicActive = palette == ThemePalette.DYNAMIC && dynamicAvailable
    val colorScheme = if (dynamicActive) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        staticColorSchemeFor(palette, darkTheme)
    }
    val signaturePalette = remember(colorScheme, darkTheme, dynamicActive) {
        resolveSignaturePalette(
            scheme = colorScheme,
            darkTheme = darkTheme,
            dynamic = dynamicActive,
        )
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
    val systemReducedMotion = remember { !ValueAnimator.areAnimatorsEnabled() }
    val animationSettings = remember(animationsEnabled, animationSpeed) {
        AnimationSettings(enabled = animationsEnabled, speed = animationSpeed)
    }
    val motionSpecs = remember(animationsEnabled, animationSpeed) {
        MotionSpecs(enabled = animationsEnabled, speed = animationSpeed)
    }
    CompositionLocalProvider(
        LocalDensity provides density,
        LocalAnimationSettings provides animationSettings,
        LocalMotionSpecs provides motionSpecs,
        LocalAppTextStyles provides AppTextStyles,
        LocalSignaturePalette provides signaturePalette,
        LocalSystemReducedMotion provides systemReducedMotion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
