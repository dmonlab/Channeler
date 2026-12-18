package com.dmonlab.channeler.ui.theme

import com.dmonlab.channeler.data.settings.AppSettings
import com.dmonlab.channeler.data.settings.ThemePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AppThemeTest {

    @Test
    fun staticMulticolorResolvesLockedLightAndDarkSchemes() {
        val light = staticColorSchemeFor(ThemePalette.MULTICOLOR, darkTheme = false)
        val dark = staticColorSchemeFor(ThemePalette.MULTICOLOR, darkTheme = true)
        assertNotEquals(light.primary, dark.primary)
        assertNotEquals(light.background, dark.background)

        // Dynamic falls back to the complete static palette when unavailable.
        assertEquals(light, staticColorSchemeFor(ThemePalette.DYNAMIC, false))
        assertEquals(dark, staticColorSchemeFor(ThemePalette.DYNAMIC, true))

        assertEquals(ColorTokens.primaryLight, light.primary)
        assertEquals(ColorTokens.surfaceDark, dark.surface)
        assertEquals(ColorTokens.accentContainer, dark.surfaceContainerHighest)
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
