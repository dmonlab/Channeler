package com.dmonlab.channeler.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.expressiveLightColorScheme
import com.dmonlab.channeler.data.settings.AppSettings
import com.dmonlab.channeler.data.settings.ThemePalette
import org.junit.Assert.assertEquals
import org.junit.Test

class AppThemeTest {

    private fun roles(scheme: androidx.compose.material3.ColorScheme) = listOf(
        scheme.primary,
        scheme.onPrimary,
        scheme.primaryContainer,
        scheme.onPrimaryContainer,
        scheme.secondaryContainer,
        scheme.background,
        scheme.surface,
        scheme.surfaceContainerLowest,
        scheme.surfaceContainerHighest,
    )

    @Test
    fun templateFallbackResolvesExpressiveLightAndDarkSchemes() {
        val light = staticColorSchemeFor(ThemePalette.MULTICOLOR, darkTheme = false)
        val dark = staticColorSchemeFor(ThemePalette.MULTICOLOR, darkTheme = true)
        assertEquals(roles(expressiveLightColorScheme()), roles(light))
        assertEquals(roles(darkColorScheme()), roles(dark))

        // Dynamic selection uses the same template fallback when unavailable.
        assertEquals(roles(light), roles(staticColorSchemeFor(ThemePalette.DYNAMIC, false)))
        assertEquals(roles(dark), roles(staticColorSchemeFor(ThemePalette.DYNAMIC, true)))
    }

    @Test
    fun animationSettingsToggleSpeedAndSanitize() {
        val normal = AnimationSettings(enabled = true, speed = 1f)
        assertEquals(220, normal.durationMillis(220))
        assertEquals(220L, normal.durationMillis(220L))

        assertEquals(110, AnimationSettings(enabled = true, speed = 2f).durationMillis(220))
        assertEquals(440, AnimationSettings(enabled = true, speed = 0.5f).durationMillis(220))

        val off = AnimationSettings(enabled = false, speed = 2f)
        assertEquals(0, off.durationMillis(220))
        assertEquals(0L, off.durationMillis(220L))

        assertEquals(110, AnimationSettings(enabled = true, speed = 99f).durationMillis(220))
        assertEquals(440, AnimationSettings(enabled = true, speed = 0.01f).durationMillis(220))
        assertEquals(
            AppSettings.DEFAULT_ANIMATION_SPEED,
            AnimationSettings().speed,
            0f,
        )
    }
}
