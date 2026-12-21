package com.dmonlab.channeler.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.material3.expressiveLightColorScheme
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
 * Signature palette resolved from the active Material color scheme. Every colour comes
 * from stock scheme roles (or the worst-case contrast selection algorithm) so it follows
 * dynamic colour and the standard Material 3 Expressive fallback automatically.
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
    val pillStar: Color,
    val heroStops: List<Color>,
    val heroContent: Color,
    val topGloss: Color?,
    val categories: List<CategoryColors>,
) {
    fun category(slot: CategorySlot): CategoryColors =
        categories.first { it.slot == slot }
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

/** Resolves the signature palette from the active Material color scheme roles. */
fun resolveSignaturePalette(
    scheme: ColorScheme,
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean,
    dynamic: Boolean,
): SignaturePalette {
    val pillStops = listOf(scheme.primary, scheme.primary, scheme.primary)
    val pillLabel = selectOnRole(
        candidates = listOf(scheme.onPrimary, scheme.onSurface, scheme.onPrimaryContainer),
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
    val categories = CategorySlot.entries.map { slot ->
        CategoryColors(slot, scheme.surfaceContainerHigh, scheme.onSurfaceVariant)
    }
    return SignaturePalette(
        dynamic = dynamic,
        badgeDisc = scheme.surfaceContainerLowest,
        lobeTopLeft = scheme.primary,
        lobeTopRight = scheme.tertiary,
        lobeBottomRight = scheme.secondary,
        lobeBottomLeft = scheme.onSurfaceVariant,
        solidPillStops = pillStops,
        heroPillStops = pillStops,
        pillLabel = pillLabel,
        pillStar = scheme.tertiary,
        heroStops = heroStops,
        heroContent = heroContent,
        topGloss = null,
        categories = categories,
    )
}

val LocalSignaturePalette = staticCompositionLocalOf {
    resolveSignaturePalette(
        scheme = expressiveLightColorScheme(),
        darkTheme = false,
        dynamic = false,
    )
}
