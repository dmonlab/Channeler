package com.dmonlab.channeler.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Six semantic category slots shared by category cards, icon tiles and list rows. */
enum class CategorySlot {
    MINT,
    CORAL,
    IRIS,
    PLUM,
    GOLD,
    MOONSTONE,
}

/** One category container/on-container pair for the active mode. */
@Immutable
data class CategoryColors(
    val slot: CategorySlot,
    val container: Color,
    val onContainer: Color,
)

/**
 * The complete signature palette resolved from the active mode. Static mode uses the
 * locked Multicolor fallback tokens; dynamic mode uses only direct active-scheme roles or
 * roles selected by the documented worst-case contrast algorithm.
 */
@Immutable
data class SignaturePalette(
    val dynamic: Boolean,
    val badgeDisc: Color,
    val lobeTopLeft: Color,
    val lobeTopRight: Color,
    val lobeBottomRight: Color,
    val lobeBottomLeft: Color,
    val solidPillStops: List<Color>,
    val heroPillStops: List<Color>,
    val pillLabel: Color,
    val heroStops: List<Color>,
    val heroContent: Color,
    val topGloss: Color?,
    val categories: List<CategoryColors>,
) {
    fun category(slot: CategorySlot): CategoryColors =
        categories.first { it.slot == slot }
}

/** Locked static fallback tokens. Only this file and tests may reference these literals. */
private object StaticFallbackTokens {
    val accentContainer = Color(0xFF533B49)
    val accentGradientStart = Color(0xFF6B4B5D)
    val accentGradientEnd = Color(0xFF3F2A37)
    val onAccentDark = Color(0xFFF5EBF0)
    val onAccentLight = Color(0xFF3F2A37)
    val topGloss = Color(0xFFFFFFFF).copy(alpha = 0.14f)
    val badgeDisc = Color(0xFFFFFFFF)
    val motifCoral = Color(0xFFF28B82)
    val motifGold = Color(0xFFFDD663)
    val motifMint = Color(0xFF81C995)
    val motifIris = Color(0xFF8AB4F8)

    val solidDark = listOf(Color(0xFF3F2A37), Color(0xFF533B49), Color(0xFF765267))
    val heroPillDark = listOf(Color(0xFF533B49), Color(0xFF765267), Color(0xFF8A5C73))
    val pillLight = listOf(Color(0xFFEAD9F8), Color(0xFFF3E8FD), Color(0xFFC58AF9))
    val heroCardDark = listOf(Color(0xFF6B4B5D), Color(0xFF533B49), Color(0xFF3F2A37))
    val heroCardLight = listOf(Color(0xFFF3E8FD), Color(0xFFEAD9F8), Color(0xFFDDC6F3))

    // Static mineral-pastel category pairs: light container / on / dark container / on.
    val staticCategoriesLight = listOf(
        CategoryColors(CategorySlot.MINT, Color(0xFFE6F4EA), Color(0xFF072711)),
        CategoryColors(CategorySlot.CORAL, Color(0xFFFCE8E6), Color(0xFF410E0B)),
        CategoryColors(CategorySlot.IRIS, Color(0xFFE8F0FE), Color(0xFF041E49)),
        CategoryColors(CategorySlot.PLUM, Color(0xFFF3E8FD), Color(0xFF533B49)),
        CategoryColors(CategorySlot.GOLD, Color(0xFFFEF7E0), Color(0xFF261900)),
        CategoryColors(CategorySlot.MOONSTONE, Color(0xFFF1F3F4), Color(0xFF18181B)),
    )
    val staticCategoriesDark = listOf(
        CategoryColors(CategorySlot.MINT, Color(0xFF1D2F25), Color(0xFFCEEAD6)),
        CategoryColors(CategorySlot.CORAL, Color(0xFF382324), Color(0xFFFAD2CF)),
        CategoryColors(CategorySlot.IRIS, Color(0xFF1F293B), Color(0xFFD2E3FC)),
        CategoryColors(CategorySlot.PLUM, Color(0xFF533B49), Color(0xFFF3E8FD)),
        CategoryColors(CategorySlot.GOLD, Color(0xFF362F1B), Color(0xFFFEEFC3)),
        CategoryColors(CategorySlot.MOONSTONE, Color(0xFF25282E), Color(0xFFF2F2F7)),
    )
}

/** WCAG relative luminance for [Color]. */
fun Color.relativeLuminance(): Float {
    fun channel(value: Float): Float =
        if (value <= 0.03928f) value / 12.92f else ((value + 0.055f) / 1.055f).pow(2.4f)

    return 0.2126f * channel(red) + 0.7152f * channel(green) + 0.0722f * channel(blue)
}

/** WCAG contrast ratio between [a] and [b]. */
fun contrastRatio(a: Color, b: Color): Float {
    val la = a.relativeLuminance()
    val lb = b.relativeLuminance()
    val lighter = max(la, lb)
    val darker = min(la, lb)
    return (lighter + 0.05f) / (darker + 0.05f)
}

/** Samples the gradient stops plus lens-mapped mixes at t = 0.25, 0.5, 0.75. */
fun sampleGradientStops(stops: List<Color>): List<Color> {
    if (stops.isEmpty()) return emptyList()
    val samples = stops.toMutableList()
    stops.zipWithNext { a, b ->
        samples += Color(
            red = a.red + (b.red - a.red) * 0.25f,
            green = a.green + (b.green - a.green) * 0.25f,
            blue = a.blue + (b.blue - a.blue) * 0.25f,
            alpha = 1f,
        )
        samples += Color(
            red = a.red + (b.red - a.red) * 0.5f,
            green = a.green + (b.green - a.green) * 0.5f,
            blue = a.blue + (b.blue - a.blue) * 0.5f,
            alpha = 1f,
        )
        samples += Color(
            red = a.red + (b.red - a.red) * 0.75f,
            green = a.green + (b.green - a.green) * 0.75f,
            blue = a.blue + (b.blue - a.blue) * 0.75f,
            alpha = 1f,
        )
    }
    return samples
}

/** Picks the first candidate with worst-case contrast >= 4.5:1, else the best candidate. */
fun selectOnRole(candidates: List<Color>, stops: List<Color>): Color {
    val samples = sampleGradientStops(stops)
    if (samples.isEmpty()) return candidates.first()
    fun worst(candidate: Color): Float = samples.minOf { contrastRatio(candidate, it) }
    return candidates.firstOrNull { worst(it) >= 4.5f }
        ?: candidates.maxByOrNull { worst(it) }!!
}

/** Resolves the signature palette for the active mode. */
fun resolveSignaturePalette(
    scheme: ColorScheme,
    darkTheme: Boolean,
    dynamic: Boolean,
): SignaturePalette {
    if (!dynamic) {
        val isDark = darkTheme
        return SignaturePalette(
            dynamic = false,
            badgeDisc = StaticFallbackTokens.badgeDisc,
            lobeTopLeft = StaticFallbackTokens.motifCoral,
            lobeTopRight = StaticFallbackTokens.motifGold,
            lobeBottomRight = StaticFallbackTokens.motifMint,
            lobeBottomLeft = StaticFallbackTokens.motifIris,
            solidPillStops = if (isDark) StaticFallbackTokens.solidDark else StaticFallbackTokens.pillLight,
            heroPillStops = if (isDark) StaticFallbackTokens.heroPillDark else StaticFallbackTokens.pillLight,
            pillLabel = if (isDark) StaticFallbackTokens.onAccentDark else StaticFallbackTokens.onAccentLight,
            heroStops = if (isDark) StaticFallbackTokens.heroCardDark else StaticFallbackTokens.heroCardLight,
            heroContent = if (isDark) StaticFallbackTokens.onAccentDark else StaticFallbackTokens.onAccentLight,
            topGloss = StaticFallbackTokens.topGloss,
            categories = if (isDark) {
                StaticFallbackTokens.staticCategoriesDark
            } else {
                StaticFallbackTokens.staticCategoriesLight
            },
        )
    }

    // Dynamic mode: only direct active-scheme roles, no literal colours or custom blends.
    val pillStops = listOf(
        scheme.surfaceContainerHighest,
        scheme.primaryContainer,
        scheme.tertiaryContainer,
    )
    val pillLabel = selectOnRole(
        candidates = listOf(
            scheme.onPrimaryContainer,
            scheme.onSurface,
            scheme.onSecondaryContainer,
            scheme.onTertiaryContainer,
        ),
        stops = pillStops,
    )
    val heroStops = listOf(scheme.primaryContainer, scheme.secondaryContainer)
    val heroContent = selectOnRole(
        candidates = listOf(
            scheme.onPrimaryContainer,
            scheme.onSecondaryContainer,
            scheme.onSurface,
        ),
        stops = heroStops,
    )
    val categories = listOf(
        CategoryColors(CategorySlot.MINT, scheme.primaryContainer, scheme.onPrimaryContainer),
        CategoryColors(CategorySlot.CORAL, scheme.tertiaryContainer, scheme.onTertiaryContainer),
        CategoryColors(CategorySlot.IRIS, scheme.secondaryContainer, scheme.onSecondaryContainer),
        CategoryColors(CategorySlot.PLUM, scheme.surfaceContainerHigh, scheme.onSurface),
        CategoryColors(CategorySlot.GOLD, scheme.surfaceContainerHighest, scheme.onSurface),
        CategoryColors(CategorySlot.MOONSTONE, scheme.surfaceVariant, scheme.onSurfaceVariant),
    )
    return SignaturePalette(
        dynamic = true,
        badgeDisc = scheme.surfaceContainerLowest,
        lobeTopLeft = scheme.primary,
        lobeTopRight = scheme.tertiary,
        lobeBottomRight = scheme.secondary,
        lobeBottomLeft = scheme.onSurfaceVariant,
        solidPillStops = pillStops,
        heroPillStops = pillStops,
        pillLabel = pillLabel,
        heroStops = heroStops,
        heroContent = heroContent,
        topGloss = null,
        categories = categories,
    )
}

val LocalSignaturePalette = staticCompositionLocalOf {
    resolveSignaturePalette(LightColorScheme, darkTheme = false, dynamic = false)
}
