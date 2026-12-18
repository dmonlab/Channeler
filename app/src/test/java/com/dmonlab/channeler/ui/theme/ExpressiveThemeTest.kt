package com.dmonlab.channeler.ui.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.dmonlab.channeler.data.settings.ThemePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressiveThemeTest {

    @Test
    fun staticLightSurfaceContainersArePorcelainNeutrals() {
        val scheme = staticColorSchemeFor(ThemePalette.MULTICOLOR, darkTheme = false)
        assertEquals(ColorTokens.surfaceContainerLowestLight, scheme.surfaceContainerLowest)
        assertEquals(ColorTokens.surfaceContainerLowLight, scheme.surfaceContainerLow)
        assertEquals(ColorTokens.surfaceContainerHighlight, scheme.surfaceContainerHigh)
        assertEquals(ColorTokens.surfaceContainerHighestLight, scheme.surfaceContainerHighest)
        assertNotEquals(scheme.surface, scheme.surfaceContainerHigh)
        assertNotEquals(scheme.outline, scheme.outlineVariant)
    }

    @Test
    fun staticDarkSurfaceContainersAreObsidianWithPlumAnchor() {
        val scheme = staticColorSchemeFor(ThemePalette.MULTICOLOR, darkTheme = true)
        assertEquals(ColorTokens.surfaceContainerLowestDark, scheme.surfaceContainerLowest)
        assertEquals(ColorTokens.surfaceContainerHighestDark, scheme.surfaceContainerHighest)
        assertEquals(ColorTokens.accentContainer, scheme.surfaceContainerHighest)
        assertNotEquals(scheme.surface, scheme.surfaceContainerHigh)
    }

    @Test
    fun staticPaletteDefinesLockedTonalContainers() {
        for (dark in listOf(false, true)) {
            val scheme = staticColorSchemeFor(ThemePalette.MULTICOLOR, darkTheme = dark)
            val containers = listOf(
                scheme.surfaceContainerLowest,
                scheme.surfaceContainerLow,
                scheme.surfaceContainer,
                scheme.surfaceContainerHigh,
                scheme.surfaceContainerHighest,
            )
            // Light mode intentionally uses #FFFFFF for lowest and container.
            val expectedDistinct = if (dark) 5 else 4
            assertEquals("dark=$dark distinct containers", expectedDistinct, containers.toSet().size)
            assertNotEquals(scheme.surfaceContainerLow, scheme.surfaceContainerHighest)
        }
    }

    @Test
    fun shapeTokensUseLockedRadiusFamily() {
        assertEquals(ExpressiveShapes.pill, ExpressiveShapes.badge)
        assertEquals(ExpressiveShapes.hero, ExpressiveShapes.cardLarge)
        assertNotEquals(ExpressiveShapes.card, ExpressiveShapes.cardSmall)
        assertEquals(ExpressiveShapes.sheetTop, ExpressiveShapes.sheet)
        assertNotEquals(ExpressiveShapes.card, ExpressiveShapes.iconTile)
    }

    @Test
    fun typographyUsesSystemSansAndGuidelineRoles() {
        assertTrue(AppTypography.headlineLarge.fontSize.value == 30f)
        assertTrue(AppTypography.headlineLarge.fontWeight == FontWeight.Bold)
        assertTrue(AppTypography.headlineSmall.fontSize.value == 24f)
        assertTrue(AppTypography.titleLarge.fontWeight == FontWeight.SemiBold)
        assertTrue(AppTypography.bodyMedium.fontWeight == FontWeight.Normal)
        assertTrue(AppTypography.labelLarge.fontWeight == FontWeight.Medium)
        assertTrue(AppTypography.labelLarge.fontSize.value == 14f)
        assertTrue(AppTypography.bodyMedium.lineHeight.value > AppTypography.bodyMedium.fontSize.value)
        assertEquals(FontFamily.SansSerif, AppTypography.bodyLarge.fontFamily)
    }

    @Test
    fun metadataStylesUseTabularSansFigures() {
        val metadata = AppTextStyles.metadata
        assertEquals(FontFamily.SansSerif, metadata.fontFamily)
        assertTrue(metadata.fontFeatureSettings?.contains("tnum") == true)
        assertEquals(FontFamily.SansSerif, AppTextStyles.postNumber.fontFamily)
        assertTrue(AppTextStyles.metadataStrong.fontWeight == FontWeight.SemiBold)
        assertTrue(AppTextStyles.boardCode.fontFeatureSettings?.contains("tnum") == true)
    }

    @Test
    fun animationDisabledResolvesInstantMotion() {
        val disabled = MotionSpecs(enabled = false, speed = 2f)
        assertEquals(0, disabled.durationMillis(220))
        assertEquals(0L, disabled.durationMillis(220L))
        assertEquals(0, disabled.durationMillis(ExpressiveMotionTokens.MEDIUM_MILLIS))

        val enabled = MotionSpecs(enabled = true, speed = 2f)
        assertEquals(110, enabled.durationMillis(220))
    }
}
