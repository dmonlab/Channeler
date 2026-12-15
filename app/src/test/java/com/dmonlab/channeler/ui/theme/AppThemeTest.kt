package com.dmonlab.channeler.ui.theme

import com.dmonlab.channeler.data.settings.AppSettings
import com.dmonlab.channeler.data.settings.ThemePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AppThemeTest {

    @Test
    fun staticPalettesResolveDistinctLightAndDarkSchemes() {
        val forestLight = staticColorSchemeFor(ThemePalette.FOREST, false)
        val forestDark = staticColorSchemeFor(ThemePalette.FOREST, true)
        assertNotEquals(forestLight.primary, forestDark.primary)
        assertNotEquals(forestLight.background, forestDark.background)

        val blueLight = staticColorSchemeFor(ThemePalette.BLUE, false)
        val purpleLight = staticColorSchemeFor(ThemePalette.PURPLE, false)
        val orangeLight = staticColorSchemeFor(ThemePalette.ORANGE, false)
        assertNotEquals(forestLight.primary, blueLight.primary)
        assertNotEquals(blueLight.primary, purpleLight.primary)
        assertNotEquals(purpleLight.primary, orangeLight.primary)

        // Dynamic palette falls back to Forest on pre-Android 12 devices.
        assertEquals(forestLight, staticColorSchemeFor(ThemePalette.DYNAMIC, false))
        assertEquals(forestDark, staticColorSchemeFor(ThemePalette.DYNAMIC, true))

        // Monochrome keeps the same colour on every channel.
        val mono = staticColorSchemeFor(ThemePalette.MONOCHROME, false).primary
        assertEquals(mono.red, mono.green, 0.001f)
        assertEquals(mono.green, mono.blue, 0.001f)
    }

    @Test
    fun animationSettingsToggleSpeedAndSanitize() {
        val normal = AnimationSettings(enabled = true, speed = 1f)
        assertEquals(220, normal.durationMillis(220))
        assertEquals(220L, normal.durationMillis(220L))

        assertEquals(110, AnimationSettings(enabled = true, speed = 2f).durationMillis(220))
        assertEquals(440, AnimationSettings(enabled = true, speed = 0.5f).durationMillis(220))

        // Disabled animations collapse durations to zero.
        val off = AnimationSettings(enabled = false, speed = 2f)
        assertEquals(0, off.durationMillis(220))
        assertEquals(0L, off.durationMillis(220L))

        // Out-of-range speeds are clamped to the configured bounds.
        assertEquals(
            110,
            AnimationSettings(enabled = true, speed = 99f).durationMillis(220),
        )
        assertEquals(
            440,
            AnimationSettings(enabled = true, speed = 0.01f).durationMillis(220),
        )
        assertEquals(
            AppSettings.DEFAULT_ANIMATION_SPEED,
            AnimationSettings().speed,
            0f,
        )
    }
}
