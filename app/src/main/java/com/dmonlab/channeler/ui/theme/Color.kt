package com.dmonlab.channeler.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Static Material 3 palettes used when dynamic Material You colour is unavailable
 * (pre-Android 12) or when the user picks a fixed palette in Settings.
 *
 * Each palette derives a coherent tonal set from a single brand hue, keeping the same
 * contrast structure as the original Forest green theme.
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
    return lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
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
        outline = outline,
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
    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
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
        outline = outline,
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
