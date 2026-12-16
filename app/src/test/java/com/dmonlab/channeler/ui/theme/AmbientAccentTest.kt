package com.dmonlab.channeler.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmbientAccentTest {

    private val accentColors = listOf(
        Color(0xFF3366CC),
        Color(0xFF9933CC),
        Color(0xFFCC6633),
    )

    private fun assertSameRgb(expected: Color, actual: Color) {
        assertEquals(expected.red, actual.red, 0.0001f)
        assertEquals(expected.green, actual.green, 0.0001f)
        assertEquals(expected.blue, actual.blue, 0.0001f)
    }

    @Test
    fun accentAlwaysResolvesToSingleCrispTonalStop() {
        val stops = AmbientAccent.resolve(
            accentColors,
            SurfaceEffects(blurEnabled = true),
            intensity = 1f,
        )
        assertEquals(1, stops.size)
        assertSameRgb(accentColors.first(), stops.first())
        assertEquals(AmbientAccent.ActiveAlpha, stops.first().alpha, 0.01f)
        assertTrue(stops.first().alpha in 0.2f..0.70f)
    }

    @Test
    fun fallbackStrokeRemainsSingleSolidAndQuieter() {
        val active = AmbientAccent.resolve(
            accentColors,
            SurfaceEffects(blurEnabled = true),
            intensity = 1f,
        )
        val fallback = AmbientAccent.resolve(
            accentColors,
            SurfaceEffects(blurEnabled = false),
            intensity = 1f,
        )
        assertEquals(1, fallback.size)
        assertSameRgb(accentColors.first(), fallback.first())
        assertEquals(AmbientAccent.FallbackAlpha, fallback.first().alpha, 0.01f)
        assertTrue(active.first().alpha > fallback.first().alpha)
    }

    @Test
    fun intensityScalesAlphaAndClampsOutOfRangeValues() {
        val normal = AmbientAccent.resolve(
            accentColors,
            SurfaceEffects(blurEnabled = true),
            intensity = 1f,
        )
        val half = AmbientAccent.resolve(
            accentColors,
            SurfaceEffects(blurEnabled = true),
            intensity = 0.5f,
        )
        normal.zip(half).forEach { (full, reduced) ->
            // Compose Color quantizes alpha to 8 bits, so allow a small rounding tolerance.
            assertEquals(full.alpha * 0.5f, reduced.alpha, 0.01f)
        }
        val nan = AmbientAccent.resolve(
            accentColors,
            SurfaceEffects(blurEnabled = true),
            intensity = Float.NaN,
        )
        assertEquals(normal.map { it.alpha }, nan.map { it.alpha })
        val over = AmbientAccent.resolve(
            accentColors,
            SurfaceEffects(blurEnabled = true),
            intensity = 99f,
        )
        assertEquals(normal.map { it.alpha }, over.map { it.alpha })
        val disabled = AmbientAccent.resolve(
            accentColors,
            SurfaceEffects(blurEnabled = false),
            intensity = 0f,
        )
        assertEquals(0f, disabled.first().alpha, 0.0001f)
    }

    @Test
    fun singleColorAndEmptyInputsAreSafe() {
        val single = AmbientAccent.resolve(
            listOf(accentColors.first()),
            SurfaceEffects(blurEnabled = true),
            intensity = 1f,
        )
        assertEquals(1, single.size)
        assertEquals(AmbientAccent.ActiveAlpha, single.first().alpha, 0.01f)
        assertTrue(
            AmbientAccent.resolve(
                emptyList(),
                SurfaceEffects(blurEnabled = true),
            ).isEmpty(),
        )
    }
}
