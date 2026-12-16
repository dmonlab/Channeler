package com.dmonlab.channeler.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Pure helpers behind the crisp solid tonal accent border used for active/focused
 * elements. The accent is a single high-contrast stroke; no gradient, glow or blur.
 */
object AmbientAccent {

    /** Alpha used for an active tonal accent stroke. Solid by design. */
    const val ActiveAlpha: Float = 1f

    /**
     * Resolves the border colour for the given base [colors].
     *
     * Always returns at most one crisp accent stop. Additional colors are accepted for
     * source compatibility but are intentionally not blended into a gradient.
     *
     * @param colors base accent hues; the first is used
     * @param intensity 0..1 gate for the accent stroke; any positive value renders the
     * stroke fully opaque, and 0 disables it (NaN falls back to 1)
     */
    fun resolve(
        colors: List<Color>,
        intensity: Float = 1f,
    ): List<Color> {
        if (colors.isEmpty()) return emptyList()
        val strength = if (intensity.isNaN()) 1f else intensity.coerceIn(0f, 1f)
        if (strength <= 0f) return emptyList()
        return listOf(colors.first().copy(alpha = ActiveAlpha))
    }

    /** Default accent hue derived from the active Material 3 colour scheme. */
    @Composable
    internal fun defaultColors(): List<Color> = listOf(MaterialTheme.colorScheme.primary)
}

/**
 * Draws a crisp solid tonal accent border around an element.
 *
 * Use this for active or focused elements (active search pill, OP post card, highlighted
 * filter match, active archive sync card, primary media action pills). When [active] is
 * false the modifier falls back to the normal crisp tonal outline so inactive surfaces
 * stay quiet.
 */
@Composable
fun Modifier.ambientAccentBorder(
    shape: Shape = ExpressiveShapes.card,
    active: Boolean = true,
    width: Dp = 1.25.dp,
    intensity: Float = 1f,
    inactiveColor: Color? = MaterialTheme.colorScheme.outlineVariant,
    accentColors: List<Color>? = null,
): Modifier {
    if (!active) {
        return if (inactiveColor != null) {
            border(1.dp, inactiveColor, shape)
        } else {
            this
        }
    }
    val colors = accentColors ?: AmbientAccent.defaultColors()
    val stops = AmbientAccent.resolve(colors, intensity)
    if (stops.isEmpty()) return this
    return border(BorderStroke(width, SolidColor(stops.first())), shape)
}
