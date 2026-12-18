package com.dmonlab.channeler.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Static Multicolor fallback palette from docs/design/02-color-system.md.
 *
 * Literal colour values live in the token layer only. Screens and components read the
 * active [ColorScheme] roles or the resolved [SignaturePalette].
 */
val LightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF1A73E8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD2E3FC),
    onPrimaryContainer = Color(0xFF041E49),
    inversePrimary = Color(0xFF8AB4F8),
    secondary = Color(0xFF188038),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCEEAD6),
    onSecondaryContainer = Color(0xFF072711),
    tertiary = Color(0xFFB06000),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFEEFC3),
    onTertiaryContainer = Color(0xFF261900),
    error = Color(0xFFD93025),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFAD2CF),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFF8F8FA),
    onBackground = Color(0xFF18181B),
    surface = Color(0xFFF8F8FA),
    onSurface = Color(0xFF18181B),
    surfaceVariant = Color(0xFFEFEFF4),
    onSurfaceVariant = Color(0xFF686873),
    surfaceTint = Color(0xFF1A73E8),
    inverseSurface = Color(0xFF18181B),
    inverseOnSurface = Color(0xFFF8F8FA),
    outline = Color(0xFFC6C6D0),
    outlineVariant = Color(0xFFE0E0E7),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE5E5EC),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3F7),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEFEFF4),
    surfaceContainerHighest = Color(0xFFE5E5EC),
)

val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF0E2447),
    primaryContainer = Color(0xFF1F293B),
    onPrimaryContainer = Color(0xFFD2E3FC),
    inversePrimary = Color(0xFF1A73E8),
    secondary = Color(0xFF81C995),
    onSecondary = Color(0xFF0F331A),
    secondaryContainer = Color(0xFF1D2F25),
    onSecondaryContainer = Color(0xFFCEEAD6),
    tertiary = Color(0xFFFDD663),
    onTertiary = Color(0xFF3B2E00),
    tertiaryContainer = Color(0xFF362F1B),
    onTertiaryContainer = Color(0xFFFEEFC3),
    error = Color(0xFFF28B82),
    onError = Color(0xFF410E0B),
    errorContainer = Color(0xFF382324),
    onErrorContainer = Color(0xFFFAD2CF),
    background = Color(0xFF121214),
    onBackground = Color(0xFFF2F2F7),
    surface = Color(0xFF121214),
    onSurface = Color(0xFFF2F2F7),
    surfaceVariant = Color(0xFF27272D),
    onSurfaceVariant = Color(0xFFA0A0AB),
    surfaceTint = Color(0xFF8AB4F8),
    inverseSurface = Color(0xFFF2F2F7),
    inverseOnSurface = Color(0xFF121214),
    outline = Color(0xFF4A4A55),
    outlineVariant = Color(0xFF2E2E35),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF27272D),
    surfaceDim = Color(0xFF121214),
    surfaceContainerLowest = Color(0xFF0E0E10),
    surfaceContainerLow = Color(0xFF18181C),
    surfaceContainer = Color(0xFF1E1E22),
    surfaceContainerHigh = Color(0xFF27272D),
    // Muted dark plum anchor from the locked static palette.
    surfaceContainerHighest = Color(0xFF533B49),
)

/** Named locked token references (no ad-hoc values in screens). */
object ColorTokens {
    val primaryLight = Color(0xFF1A73E8)
    val surfaceDark = Color(0xFF121214)
    val accentContainer = Color(0xFF533B49)
    val surfaceContainerLowestLight = Color(0xFFFFFFFF)
    val surfaceContainerLowLight = Color(0xFFF3F3F7)
    val surfaceContainerHighlight = Color(0xFFEFEFF4)
    val surfaceContainerHighestLight = Color(0xFFE5E5EC)
    val surfaceContainerLowestDark = Color(0xFF0E0E10)
    val surfaceContainerHighestDark = Color(0xFF533B49)
}
