package com.dmonlab.channeler.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.dmonlab.channeler.data.settings.ThemePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressiveThemeTest {

    private fun Color.luminanceApprox(): Float =
        0.2126f * red + 0.7152f * green + 0.0722f * blue

    @Test
    fun lightSurfaceContainersFormMonotonicLayeredDepth() {
        val scheme = staticColorSchemeFor(ThemePalette.FOREST, darkTheme = false)
        val levels = listOf(
            scheme.surfaceContainerLowest,
            scheme.surfaceContainerLow,
            scheme.surfaceContainer,
            scheme.surfaceContainerHigh,
            scheme.surfaceContainerHighest,
        )
        // Light containers get progressively deeper as elevation rises.
        levels.zipWithNext { lighter, deeper ->
            assertTrue(
                "Expected ${lighter.luminanceApprox()} > ${deeper.luminanceApprox()}",
                lighter.luminanceApprox() > deeper.luminanceApprox(),
            )
        }
        assertNotEquals(scheme.surface, scheme.surfaceContainerHigh)
        assertNotEquals(scheme.outline, scheme.outlineVariant)
    }

    @Test
    fun darkSurfaceContainersFormMonotonicLayeredDepth() {
        val scheme = staticColorSchemeFor(ThemePalette.FOREST, darkTheme = true)
        val levels = listOf(
            scheme.surfaceContainerLowest,
            scheme.surfaceContainerLow,
            scheme.surfaceContainer,
            scheme.surfaceContainerHigh,
            scheme.surfaceContainerHighest,
        )
        // Dark containers get progressively lighter as elevation rises.
        levels.zipWithNext { deeper, lighter ->
            assertTrue(
                "Expected ${deeper.luminanceApprox()} < ${lighter.luminanceApprox()}",
                deeper.luminanceApprox() < lighter.luminanceApprox(),
            )
        }
        assertNotEquals(scheme.surface, scheme.surfaceContainerHigh)
    }

    @Test
    fun staticPalettesAllDefineTonalContainers() {
        for (palette in ThemePalette.entries) {
            for (dark in listOf(false, true)) {
                val scheme = staticColorSchemeFor(palette, darkTheme = dark)
                val containers = listOf(
                    scheme.surfaceContainerLowest,
                    scheme.surfaceContainerLow,
                    scheme.surfaceContainer,
                    scheme.surfaceContainerHigh,
                    scheme.surfaceContainerHighest,
                )
                assertEquals("$palette/$dark distinct containers", 5, containers.toSet().size)
                assertNotEquals(scheme.surfaceContainerLow, scheme.surfaceContainerHighest)
            }
        }
    }

    @Test
    fun monochromeSurfaceContainersStayGreyscale() {
        val scheme = staticColorSchemeFor(ThemePalette.MONOCHROME, darkTheme = false)
        listOf(
            scheme.surfaceContainerLowest,
            scheme.surfaceContainerLow,
            scheme.surfaceContainer,
            scheme.surfaceContainerHigh,
            scheme.surfaceContainerHighest,
        ).forEach { color ->
            assertEquals(color.red, color.green, 0.001f)
            assertEquals(color.green, color.blue, 0.001f)
        }
    }

    @Test
    fun monochromeDarkSurfaceContainersStayGreyscale() {
        val scheme = staticColorSchemeFor(ThemePalette.MONOCHROME, darkTheme = true)
        listOf(
            scheme.surfaceContainerLowest,
            scheme.surfaceContainerLow,
            scheme.surfaceContainer,
            scheme.surfaceContainerHigh,
            scheme.surfaceContainerHighest,
        ).forEach { color ->
            assertEquals(color.red, color.green, 0.001f)
            assertEquals(color.green, color.blue, 0.001f)
        }
    }

    @Test
    fun expressiveShapeScaleUsesRoundedSlotsAndPill() {
        assertNotEquals(AppShapes.extraSmall, AppShapes.small)
        assertNotEquals(AppShapes.small, AppShapes.medium)
        assertNotEquals(AppShapes.large, AppShapes.extraLarge)
        assertEquals(ExpressiveShapes.badge, ExpressiveShapes.pill)
        assertNotEquals(ExpressiveShapes.card, ExpressiveShapes.container)
        assertNotEquals(ExpressiveShapes.sheet, ExpressiveShapes.dialog)
    }

    @Test
    fun expressiveTypographyIsBoldTightAndLegible() {
        assertTrue(AppTypography.displayLarge.fontSize.value > AppTypography.headlineSmall.fontSize.value)
        assertTrue(AppTypography.titleLarge.fontWeight == FontWeight.Bold)
        assertTrue(AppTypography.headlineMedium.fontWeight == FontWeight.Bold)
        assertTrue(AppTypography.titleLarge.letterSpacing.value < 0f)
        assertTrue(AppTypography.bodyMedium.fontWeight == FontWeight.Normal)
        assertTrue(AppTypography.labelLarge.fontWeight == FontWeight.SemiBold)
        // Line heights should stay proportional to font sizes for scaling.
        assertTrue(AppTypography.bodyMedium.lineHeight.value > AppTypography.bodyMedium.fontSize.value)
    }

    @Test
    fun metadataStylesUseTabularMonospaceFigures() {
        val metadata = AppTextStyles.metadata
        assertEquals(FontFamily.Monospace, metadata.fontFamily)
        assertTrue(metadata.fontFeatureSettings?.contains("tnum") == true)
        assertEquals(FontFamily.Monospace, AppTextStyles.postNumber.fontFamily)
        assertTrue(AppTextStyles.metadataStrong.fontWeight == FontWeight.SemiBold)
        assertTrue(AppTextStyles.boardCode.fontFeatureSettings?.contains("tnum") == true)
    }

    @Test
    fun blurIsGatedOnAndroid12PlusAndAnimationToggle() {
        assertFalse(SurfaceEffects.resolveBlurEnabled(animationsEnabled = true, sdkInt = 30))
        assertFalse(SurfaceEffects.resolveBlurEnabled(animationsEnabled = true, sdkInt = 28))
        assertTrue(SurfaceEffects.resolveBlurEnabled(animationsEnabled = true, sdkInt = 31))
        assertTrue(SurfaceEffects.resolveBlurEnabled(animationsEnabled = true, sdkInt = 36))
        assertFalse(SurfaceEffects.resolveBlurEnabled(animationsEnabled = false, sdkInt = 33))
        assertFalse(SurfaceEffects(blurEnabled = false).blurEnabled)
        assertTrue(SurfaceEffects(blurEnabled = true).blurEnabled)
    }
}
