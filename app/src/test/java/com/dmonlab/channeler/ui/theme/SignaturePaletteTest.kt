package com.dmonlab.channeler.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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

    @Test
    fun staticMulticolorMatchesLockedReferenceValues() {
        assertEquals(Color(0xFF1A73E8), light.primary)
        assertEquals(Color(0xFFFFFFFF), light.onPrimary)
        assertEquals(Color(0xFFD2E3FC), light.primaryContainer)
        assertEquals(Color(0xFF041E49), light.onPrimaryContainer)
        assertEquals(Color(0xFFF8F8FA), light.surface)
        assertEquals(Color(0xFF18181B), light.onSurface)
        assertEquals(Color(0xFFEFEFF4), light.surfaceVariant)
        assertEquals(Color(0xFF686873), light.onSurfaceVariant)
        assertEquals(Color(0xFFFFFFFF), light.surfaceContainerLowest)
        assertEquals(Color(0xFFF3F3F7), light.surfaceContainerLow)
        assertEquals(Color(0xFFEFEFF4), light.surfaceContainerHigh)
        assertEquals(Color(0xFFE5E5EC), light.surfaceContainerHighest)

        assertEquals(Color(0xFF8AB4F8), dark.primary)
        assertEquals(Color(0xFF0E2447), dark.onPrimary)
        assertEquals(Color(0xFF1F293B), dark.primaryContainer)
        assertEquals(Color(0xFFD2E3FC), dark.onPrimaryContainer)
        assertEquals(Color(0xFF121214), dark.surface)
        assertEquals(Color(0xFFF2F2F7), dark.onSurface)
        assertEquals(Color(0xFF27272D), dark.surfaceVariant)
        assertEquals(Color(0xFFA0A0AB), dark.onSurfaceVariant)
        assertEquals(Color(0xFF0E0E10), dark.surfaceContainerLowest)
        assertEquals(Color(0xFF533B49), dark.surfaceContainerHighest)
        assertEquals(Color(0xFF382324), dark.errorContainer)
    }

    @Test
    fun staticSignaturePaletteUsesLockedPlumAndSparkleTokens() {
        val lightPalette = resolveSignaturePalette(light, darkTheme = false, dynamic = false)
        val darkPalette = resolveSignaturePalette(dark, darkTheme = true, dynamic = false)

        assertFalse(lightPalette.dynamic)
        assertEquals(Color(0xFFFFFFFF), lightPalette.badgeDisc)
        assertEquals(Color(0xFFF28B82), lightPalette.lobeTopLeft)
        assertEquals(Color(0xFFFDD663), lightPalette.lobeTopRight)
        assertEquals(Color(0xFF81C995), lightPalette.lobeBottomRight)
        assertEquals(Color(0xFF8AB4F8), lightPalette.lobeBottomLeft)

        assertEquals(listOf(Color(0xFF3F2A37), Color(0xFF533B49), Color(0xFF765267)), darkPalette.solidPillStops)
        assertEquals(
            listOf(Color(0xFF533B49), Color(0xFF765267), Color(0xFF8A5C73)),
            darkPalette.heroPillStops,
        )
        assertEquals(Color(0xFFF5EBF0), darkPalette.pillLabel)
        assertEquals(
            listOf(Color(0xFF6B4B5D), Color(0xFF533B49), Color(0xFF3F2A37)),
            darkPalette.heroStops,
        )
        assertEquals(
            listOf(Color(0xFFEAD9F8), Color(0xFFF3E8FD), Color(0xFFC58AF9)),
            lightPalette.solidPillStops,
        )
        assertEquals(Color(0xFF3F2A37), lightPalette.pillLabel)
        assertEquals(
            listOf(Color(0xFFF3E8FD), Color(0xFFEAD9F8), Color(0xFFDDC6F3)),
            lightPalette.heroStops,
        )
        assertEquals(Color(0xFF3F2A37), lightPalette.heroContent)
        assertTrue(darkPalette.topGloss != null)
        assertTrue(lightPalette.topGloss != null)
    }

    @Test
    fun staticLabelsAndHeroContentMeetWorstCaseContrast() {
        for (isDark in listOf(false, true)) {
            val scheme = if (isDark) dark else light
            val palette = resolveSignaturePalette(scheme, isDark, dynamic = false)
            assertWorstContrast(palette.pillLabel, palette.solidPillStops)
            assertWorstContrast(palette.pillLabel, palette.heroPillStops)
            assertWorstContrast(palette.heroContent, palette.heroStops)
        }
    }

    @Test
    fun staticCategoriesMapSixMineralPastelSlots() {
        val lightPalette = resolveSignaturePalette(light, darkTheme = false, dynamic = false)
        val darkPalette = resolveSignaturePalette(dark, darkTheme = true, dynamic = false)
        assertEquals(CategorySlot.entries.toList(), lightPalette.categories.map { it.slot })
        assertEquals(CategorySlot.entries.toList(), darkPalette.categories.map { it.slot })
        assertEquals(Color(0xFFE6F4EA), lightPalette.category(CategorySlot.MINT).container)
        assertEquals(Color(0xFF072711), lightPalette.category(CategorySlot.MINT).onContainer)
        assertEquals(Color(0xFFFCE8E6), lightPalette.category(CategorySlot.CORAL).container)
        assertEquals(Color(0xFFE8F0FE), lightPalette.category(CategorySlot.IRIS).container)
        assertEquals(Color(0xFFF3E8FD), lightPalette.category(CategorySlot.PLUM).container)
        assertEquals(Color(0xFFFEF7E0), lightPalette.category(CategorySlot.GOLD).container)
        assertEquals(Color(0xFFF1F3F4), lightPalette.category(CategorySlot.MOONSTONE).container)
        assertEquals(Color(0xFF1D2F25), darkPalette.category(CategorySlot.MINT).container)
        assertEquals(Color(0xFFCEEAD6), darkPalette.category(CategorySlot.MINT).onContainer)
        // No slot keeps its static colors in dynamic mode.
        val dynamicPalette = resolveSignaturePalette(light, darkTheme = false, dynamic = true)
        assertEquals(Color(0xFFD2E3FC), dynamicPalette.category(CategorySlot.MINT).container)
    }

    @Test
    fun dynamicPaletteUsesOnlyDirectSchemeRoles() {
        val schemes = listOf(light to false, dark to true)
        for ((scheme, isDark) in schemes) {
            val palette = resolveSignaturePalette(scheme, isDark, dynamic = true)
            assertTrue(palette.dynamic)
            assertNull(palette.topGloss)
            assertEquals(scheme.surfaceContainerLowest, palette.badgeDisc)
            assertEquals(scheme.primary, palette.lobeTopLeft)
            assertEquals(scheme.tertiary, palette.lobeTopRight)
            assertEquals(scheme.secondary, palette.lobeBottomRight)
            assertEquals(scheme.onSurfaceVariant, palette.lobeBottomLeft)
            assertEquals(
                listOf(scheme.surfaceContainerHighest, scheme.primaryContainer, scheme.tertiaryContainer),
                palette.solidPillStops,
            )
            assertEquals(palette.solidPillStops, palette.heroPillStops)
            assertEquals(listOf(scheme.primaryContainer, scheme.secondaryContainer), palette.heroStops)
            assertEquals(
                listOf(
                    scheme.onPrimaryContainer,
                    scheme.onSurface,
                    scheme.onSecondaryContainer,
                    scheme.onTertiaryContainer,
                ),
                listOf(
                    scheme.onPrimaryContainer,
                    scheme.onSurface,
                    scheme.onSecondaryContainer,
                    scheme.onTertiaryContainer,
                ),
            )
            assertTrue(palette.pillLabel in listOf(
                scheme.onPrimaryContainer,
                scheme.onSurface,
                scheme.onSecondaryContainer,
                scheme.onTertiaryContainer,
            ))
            assertTrue(palette.heroContent in listOf(
                scheme.onPrimaryContainer,
                scheme.onSecondaryContainer,
                scheme.onSurface,
            ))
            assertWorstContrast(palette.pillLabel, palette.solidPillStops)
            assertWorstContrast(palette.heroContent, palette.heroStops)

            val expectedPairs = listOf(
                scheme.primaryContainer to scheme.onPrimaryContainer,
                scheme.tertiaryContainer to scheme.onTertiaryContainer,
                scheme.secondaryContainer to scheme.onSecondaryContainer,
                scheme.surfaceContainerHigh to scheme.onSurface,
                scheme.surfaceContainerHighest to scheme.onSurface,
                scheme.surfaceVariant to scheme.onSurfaceVariant,
            )
            palette.categories.forEachIndexed { index, category ->
                assertEquals(expectedPairs[index].first, category.container)
                assertEquals(expectedPairs[index].second, category.onContainer)
            }
        }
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
