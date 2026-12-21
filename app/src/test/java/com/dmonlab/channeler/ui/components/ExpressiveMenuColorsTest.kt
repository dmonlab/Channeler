package com.dmonlab.channeler.ui.components

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.expressiveLightColorScheme
import androidx.compose.ui.graphics.Color
import com.dmonlab.channeler.ui.theme.contrastRatio
import com.dmonlab.channeler.ui.theme.relativeLuminance
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressiveMenuColorsTest {

    private fun assertCompliant(
        name: String,
        scheme: ColorScheme,
        expectDarkContainer: Boolean,
    ) {
        val colors = resolveExpressiveMenuColors(scheme)
        assertTrue(
            "$name: unselected item text must have >= 4.5:1 contrast",
            contrastRatio(colors.itemText, colors.groupContainer) >= 4.5f,
        )
        assertTrue(
            "$name: selected item content must have >= 4.5:1 contrast",
            contrastRatio(colors.selectedContent, colors.selectedContainer) >= 4.5f,
        )
        val luminance = colors.selectedContainer.relativeLuminance()
        if (expectDarkContainer) {
            assertTrue(
                "$name: selected container should stay dark, was $luminance",
                luminance <= 0.35f,
            )
        } else {
            assertTrue(
                "$name: selected container should stay light, was $luminance",
                luminance >= 0.55f,
            )
        }
    }

    @Test
    fun staticDarkMenuColorsMeetContrast() {
        assertCompliant("static dark", darkColorScheme(), expectDarkContainer = true)
    }

    @Test
    fun staticLightMenuColorsMeetContrast() {
        assertCompliant("static light", expressiveLightColorScheme(), expectDarkContainer = false)
    }

    @Test
    fun dynamicDarkRejectsLightSelectedContainerRole() {
        val scheme = darkColorScheme(
            secondaryContainer = Color(0xFF4A4458),
            onSecondaryContainer = Color(0xFFE8DEF8),
            tertiaryContainer = Color(0xFFEADDFF),
            onTertiaryContainer = Color(0xFF4A4458),
        )
        assertCompliant("dynamic dark", scheme, expectDarkContainer = true)
    }
}
