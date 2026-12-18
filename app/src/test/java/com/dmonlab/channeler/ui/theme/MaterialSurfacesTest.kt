package com.dmonlab.channeler.ui.theme

import androidx.compose.ui.graphics.Color
import com.dmonlab.channeler.data.settings.ThemePalette
import org.junit.Assert.assertEquals
import org.junit.Test

class MaterialSurfacesTest {

    @Test
    fun opaqueForcesFullAlphaWithoutChangingRgb() {
        val samples = listOf(
            Color(0xFF225533).copy(alpha = 0f),
            Color(0xFF225533).copy(alpha = 0.25f),
            Color(0xFF225533).copy(alpha = 0.9f),
            Color(0xFF225533),
        )
        for (sample in samples) {
            val resolved = MaterialSurfaces.opaque(sample)
            assertEquals(1f, resolved.alpha, 0.0001f)
            assertEquals(sample.red, resolved.red, 0.0001f)
            assertEquals(sample.green, resolved.green, 0.0001f)
            assertEquals(sample.blue, resolved.blue, 0.0001f)
        }
        assertEquals(1f, MaterialSurfaces.ContainerAlpha, 0f)
    }

    @Test
    fun staticPaletteSurfaceContainersAndOutlinesAreOpaque() {
        for (palette in ThemePalette.entries) {
            for (dark in listOf(false, true)) {
                val scheme = staticColorSchemeFor(palette, dark)
                listOf(
                    scheme.surface,
                    scheme.surfaceContainerLowest,
                    scheme.surfaceContainerLow,
                    scheme.surfaceContainer,
                    scheme.surfaceContainerHigh,
                    scheme.surfaceContainerHighest,
                    scheme.outline,
                    scheme.outlineVariant,
                ).forEach { color ->
                    assertEquals("$palette/$dark color must be opaque", 1f, color.alpha, 0.0001f)
                }
            }
        }
    }
}
