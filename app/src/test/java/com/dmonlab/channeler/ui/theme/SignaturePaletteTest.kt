package com.dmonlab.channeler.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.expressiveLightColorScheme
import androidx.compose.ui.graphics.Color
import com.dmonlab.channeler.data.settings.ThemePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SignaturePaletteTest {

    private val light = staticColorSchemeFor(ThemePalette.MULTICOLOR, darkTheme = false)
    private val dark = staticColorSchemeFor(ThemePalette.MULTICOLOR, darkTheme = true)

    private fun assertWorstContrast(label: Color, stops: List<Color>) {
        val worst = sampleGradientStops(stops).minOf { contrastRatio(label, it) }
        assertTrue("contrast $worst < 4.5", worst >= 4.5f)
    }

    private fun roles(scheme: ColorScheme) = listOf(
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
    fun templateFallbackSchemesMatchStockMaterial3Expressive() {
        assertEquals(roles(expressiveLightColorScheme()), roles(light))
        assertEquals(roles(darkColorScheme()), roles(dark))
        assertEquals(roles(light), roles(staticColorSchemeFor(ThemePalette.DYNAMIC, false)))
        assertEquals(roles(dark), roles(staticColorSchemeFor(ThemePalette.DYNAMIC, true)))
    }

    @Test
    fun paletteUsesOnlyActiveSchemeRolesInEveryMode() {
        val schemes = listOf(light to false, dark to true)
        for ((scheme, isDark) in schemes) {
            for (dynamic in listOf(false, true)) {
                val palette = resolveSignaturePalette(scheme, isDark, dynamic)
                assertEquals(dynamic, palette.dynamic)
                assertNull(palette.topGloss)
                assertEquals(scheme.surfaceContainerLowest, palette.badgeDisc)
                assertEquals(scheme.primary, palette.lobeTopLeft)
                assertEquals(scheme.tertiary, palette.lobeTopRight)
                assertEquals(scheme.secondary, palette.lobeBottomRight)
                assertEquals(scheme.onSurfaceVariant, palette.lobeBottomLeft)
                assertEquals(listOf(scheme.primary, scheme.primary, scheme.primary), palette.solidPillStops)
                assertEquals(palette.solidPillStops, palette.heroPillStops)
                assertEquals(listOf(scheme.primaryContainer, scheme.secondaryContainer), palette.heroStops)
                assertEquals(scheme.tertiary, palette.pillStar)
                assertTrue(palette.pillLabel in listOf(
                    scheme.onPrimary,
                    scheme.onSurface,
                    scheme.onPrimaryContainer,
                ))
                assertTrue(palette.heroContent in listOf(
                    scheme.onPrimaryContainer,
                    scheme.onSecondaryContainer,
                    scheme.onSurface,
                ))
                assertWorstContrast(palette.pillLabel, palette.solidPillStops)
                assertWorstContrast(palette.heroContent, palette.heroStops)

                palette.categories.forEachIndexed { index, category ->
                    assertEquals(CategorySlot.entries[index], category.slot)
                    assertEquals(scheme.surfaceContainerHigh, category.container)
                    assertEquals(scheme.onSurfaceVariant, category.onContainer)
                }
            }
        }
    }

    @Test
    fun dynamicFlagReflectsPlatformDynamicAvailability() {
        val palette = resolveSignaturePalette(light, darkTheme = false, dynamic = false)
        assertFalse(palette.dynamic)
    }

    @Test
    fun dynamicBadgeLobesMeetNonTextContrastAgainstDisc() {
        for (scheme in listOf(light, dark)) {
            val palette = resolveSignaturePalette(scheme, scheme == dark, dynamic = true)
            val lobes = listOf(
                palette.lobeTopLeft,
                palette.lobeTopRight,
                palette.lobeBottomRight,
                palette.lobeBottomLeft,
            )
            lobes.forEach { lobe ->
                assertTrue(
                    "lobe contrast ${contrastRatio(lobe, palette.badgeDisc)} < 3",
                    contrastRatio(lobe, palette.badgeDisc) >= 3f,
                )
            }
        }
    }

    @Test
    fun onRoleSelectionFallsBackToHighestContrastCandidate() {
        val scheme: ColorScheme = darkColorScheme(
            primary = Color(0xFF336699),
            onPrimary = Color(0xFF101010),
            primaryContainer = Color(0xFF4488CC),
            onPrimaryContainer = Color(0xFF222222),
            secondaryContainer = Color(0xFF335577),
            onSecondaryContainer = Color(0xFF333333),
            tertiaryContainer = Color(0xFF8899AA),
            onTertiaryContainer = Color(0xFF444444),
            surface = Color(0xFF111111),
            onSurface = Color(0xFFEEEEEE),
        )
        val stops = listOf(scheme.primaryContainer, scheme.secondaryContainer)
        val selected = selectOnRole(
            listOf(scheme.onPrimaryContainer, scheme.onSurface, scheme.onSecondaryContainer),
            stops,
        )
        val worst = sampleGradientStops(stops).minOf { contrastRatio(selected, it) }
        val bestWorst = listOf(
            scheme.onPrimaryContainer,
            scheme.onSurface,
            scheme.onSecondaryContainer,
        ).maxOf { candidate -> sampleGradientStops(stops).minOf { contrastRatio(candidate, it) } }
        assertEquals(bestWorst, worst, 0.001f)
    }

    @Test
    fun contrastRatioMatchesKnownBlackWhiteExtremes() {
        assertEquals(21f, contrastRatio(Color.Black, Color.White), 0.01f)
        assertEquals(1f, contrastRatio(Color.White, Color.White), 0.001f)
        assertEquals(1f, contrastRatio(Color.Black, Color.Black), 0.001f)
    }
}
