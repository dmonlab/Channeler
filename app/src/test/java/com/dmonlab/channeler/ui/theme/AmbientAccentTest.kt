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
    fun accentAlwaysResolvesToSingleCrispOpaqueStop() {
        val stops = AmbientAccent.resolve(accentColors, intensity = 1f)
        assertEquals(1, stops.size)
        assertSameRgb(accentColors.first(), stops.first())
        assertEquals(1f, stops.first().alpha, 0.01f)
        assertEquals(AmbientAccent.ActiveAlpha, stops.first().alpha, 0.01f)
    }

    @Test
    fun multipleColorsNeverProduceAGradient() {
        val stops = AmbientAccent.resolve(accentColors, intensity = 0.8f)
        assertEquals(1, stops.size)
        assertSameRgb(accentColors.first(), stops.first())
        assertTrue(stops.first().alpha > 0f && stops.first().alpha <= 1f)
    }

    @Test
    fun positiveIntensityKeepsStrokeOpaqueAndZeroDisablesIt() {
        val normal = AmbientAccent.resolve(accentColors, intensity = 1f)
        val reduced = AmbientAccent.resolve(accentColors, intensity = 0.25f)
        assertEquals(normal.map { it.alpha }, reduced.map { it.alpha })
        assertEquals(1f, reduced.first().alpha, 0f)
        val nan = AmbientAccent.resolve(accentColors, intensity = Float.NaN)
        assertEquals(normal.map { it.alpha }, nan.map { it.alpha })
        val over = AmbientAccent.resolve(accentColors, intensity = 99f)
        assertEquals(normal.map { it.alpha }, over.map { it.alpha })
        assertTrue(AmbientAccent.resolve(accentColors, intensity = 0f).isEmpty())
    }

    @Test
    fun singleColorAndEmptyInputsAreSafe() {
        val single = AmbientAccent.resolve(
            listOf(accentColors.first()),
            intensity = 1f,
        )
        assertEquals(1, single.size)
        assertEquals(AmbientAccent.ActiveAlpha, single.first().alpha, 0.01f)
        assertTrue(AmbientAccent.resolve(emptyList()).isEmpty())
    }
}
