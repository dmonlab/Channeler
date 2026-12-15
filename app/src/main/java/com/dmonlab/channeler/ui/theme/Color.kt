package com.dmonlab.channeler.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Static Material 3 Expressive palettes used when dynamic Material You colour is
 * unavailable (pre-Android 12) or when the user picks a fixed palette in Settings.
 *
 * Each palette derives a coherent tonal set from a single brand hue, including the full
 * Material 3 surface-container hierarchy (lowest → highest) so screen backgrounds, cards,
 * docked bars and modal sheets establish crisp layered depth in both light and dark mode.
 */
private fun lightPalette(hue: Float, saturation: Float): ColorScheme {
    val primary = Color.hsl(hue, saturation, 0.36f)
    val onPrimary = Color.White
    val primaryContainer = Color.hsl(hue, saturation * 0.9f, 0.88f)
    val onPrimaryContainer = Color.hsl(hue, saturation, 0.12f)
    val secondary = Color.hsl(hue, saturation * 0.45f, 0.40f)
    val onSecondary = Color.White
    val secondaryContainer = Color.hsl(hue, saturation * 0.55f, 0.88f)
    val onSecondaryContainer = Color.hsl(hue, saturation * 0.5f, 0.14f)
    val tertiary = Color.hsl((hue + 55f) % 360f, saturation * 0.7f, 0.38f)
    val onTertiary = Color.White
    val tertiaryContainer = Color.hsl((hue + 55f) % 360f, saturation * 0.6f, 0.88f)
    val onTertiaryContainer = Color.hsl((hue + 55f) % 360f, saturation * 0.7f, 0.14f)
    val background = Color.hsl(hue, saturation * 0.25f, 0.985f)
    val onBackground = Color.hsl(hue, saturation * 0.25f, 0.11f)
    val surfaceVariant = Color.hsl(hue, saturation * 0.35f, 0.90f)
    val onSurfaceVariant = Color.hsl(hue, saturation * 0.3f, 0.28f)
    val outline = Color.hsl(hue, saturation * 0.25f, 0.48f)
    val outlineVariant = Color.hsl(hue, saturation * 0.22f, 0.76f)

    // Light surface container hierarchy: lowest is the brightest layer (white-ish) and
    // each step gets progressively deeper as elevation increases.
    val surfaceContainerLowest = Color.hsl(hue, saturation * 0.20f, 0.992f)
    val surfaceContainerLow = Color.hsl(hue, saturation * 0.25f, 0.968f)
    val surfaceContainer = Color.hsl(hue, saturation * 0.27f, 0.945f)
    val surfaceContainerHigh = Color.hsl(hue, saturation * 0.29f, 0.922f)
    val surfaceContainerHighest = Color.hsl(hue, saturation * 0.31f, 0.895f)
    val surfaceDim = Color.hsl(hue, saturation * 0.28f, 0.945f)
    val surfaceBright = Color.hsl(hue, saturation * 0.20f, 0.998f)
    val inverseSurface = Color.hsl(hue, saturation * 0.18f, 0.20f)
    val inverseOnSurface = Color.hsl(hue, saturation * 0.15f, 0.95f)
    val inversePrimary = Color.hsl(hue, saturation * 0.70f, 0.78f)

    return lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = inversePrimary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = background,
        onSurface = onBackground,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = primary,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
        outline = outline,
        outlineVariant = outlineVariant,
        scrim = Color.Black,
        surfaceBright = surfaceBright,
        surfaceDim = surfaceDim,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
    )
}

private fun darkPalette(hue: Float, saturation: Float): ColorScheme {
    val primary = Color.hsl(hue, saturation * 0.75f, 0.72f)
    val onPrimary = Color.hsl(hue, saturation, 0.16f)
    val primaryContainer = Color.hsl(hue, saturation * 0.8f, 0.28f)
    val onPrimaryContainer = Color.hsl(hue, saturation * 0.7f, 0.88f)
    val secondary = Color.hsl(hue, saturation * 0.45f, 0.76f)
    val onSecondary = Color.hsl(hue, saturation * 0.5f, 0.18f)
    val secondaryContainer = Color.hsl(hue, saturation * 0.5f, 0.28f)
    val onSecondaryContainer = Color.hsl(hue, saturation * 0.5f, 0.88f)
    val tertiary = Color.hsl((hue + 55f) % 360f, saturation * 0.6f, 0.76f)
    val onTertiary = Color.hsl((hue + 55f) % 360f, saturation * 0.6f, 0.18f)
    val tertiaryContainer = Color.hsl((hue + 55f) % 360f, saturation * 0.5f, 0.28f)
    val onTertiaryContainer = Color.hsl((hue + 55f) % 360f, saturation * 0.6f, 0.88f)
    val background = Color.hsl(hue, saturation * 0.2f, 0.075f)
    val onBackground = Color.hsl(hue, saturation * 0.15f, 0.90f)
    val surfaceVariant = Color.hsl(hue, saturation * 0.25f, 0.22f)
    val onSurfaceVariant = Color.hsl(hue, saturation * 0.2f, 0.78f)
    val outline = Color.hsl(hue, saturation * 0.2f, 0.55f)
    val outlineVariant = Color.hsl(hue, saturation * 0.18f, 0.32f)

    // Dark surface container hierarchy: lowest is the deepest layer and each step gets
    // lighter as elevation increases, mirroring Material 3 dark tonal roles.
    val surfaceContainerLowest = Color.hsl(hue, saturation * 0.16f, 0.045f)
    val surfaceContainerLow = Color.hsl(hue, saturation * 0.19f, 0.095f)
    val surfaceContainer = Color.hsl(hue, saturation * 0.21f, 0.125f)
    val surfaceContainerHigh = Color.hsl(hue, saturation * 0.23f, 0.16f)
    val surfaceContainerHighest = Color.hsl(hue, saturation * 0.25f, 0.20f)
    val surfaceDim = Color.hsl(hue, saturation * 0.18f, 0.055f)
    val surfaceBright = Color.hsl(hue, saturation * 0.24f, 0.23f)
    val inverseSurface = Color.hsl(hue, saturation * 0.15f, 0.90f)
    val inverseOnSurface = Color.hsl(hue, saturation * 0.15f, 0.13f)
    val inversePrimary = Color.hsl(hue, saturation * 0.80f, 0.32f)

    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = inversePrimary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = background,
        onSurface = onBackground,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = primary,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
        outline = outline,
        outlineVariant = outlineVariant,
        scrim = Color.Black,
        surfaceBright = surfaceBright,
        surfaceDim = surfaceDim,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
    )
}

/** Forest green fallback palette (also the pre-Android 12 dynamic fallback). */
val LightColorScheme: ColorScheme = lightPalette(hue = 152f, saturation = 0.42f)
val DarkColorScheme: ColorScheme = darkPalette(hue = 152f, saturation = 0.42f)

val BlueLightColorScheme: ColorScheme = lightPalette(hue = 212f, saturation = 0.50f)
val BlueDarkColorScheme: ColorScheme = darkPalette(hue = 212f, saturation = 0.50f)

val PurpleLightColorScheme: ColorScheme = lightPalette(hue = 272f, saturation = 0.46f)
val PurpleDarkColorScheme: ColorScheme = darkPalette(hue = 272f, saturation = 0.46f)

val OrangeLightColorScheme: ColorScheme = lightPalette(hue = 28f, saturation = 0.58f)
val OrangeDarkColorScheme: ColorScheme = darkPalette(hue = 28f, saturation = 0.58f)

/** Monochrome palette: zero saturation keeps the same structure in greyscale. */
val MonochromeLightColorScheme: ColorScheme = lightPalette(hue = 0f, saturation = 0f)
val MonochromeDarkColorScheme: ColorScheme = darkPalette(hue = 0f, saturation = 0f)
