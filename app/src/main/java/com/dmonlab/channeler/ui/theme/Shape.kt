package com.dmonlab.channeler.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Material 3 Expressive shape scale. The M3 slots are deliberately rounder than the
 * baseline (20–28 dp for cards and sheets) so surfaces read as friendly, tactile layers.
 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Reusable expressive shapes for containers, cards, pills and sheets. Prefer these over
 * hard-coded radii so every surface stays consistent across the app (and Part 2 screens).
 */
object ExpressiveShapes {
    /** Full pill shape for badges, filter chips, segmented selectors and FAB-like controls. */
    val pill = RoundedCornerShape(percent = 50)

    /** Alias for badge pills. */
    val badge = pill

    /** Standard expressive card (image/text cards, settings groups). */
    val card = RoundedCornerShape(24.dp)

    /** Expressive card with a tighter bottom-start corner for a subtle asymmetric feel. */
    val cardAsymmetric = RoundedCornerShape(
        topStart = 24.dp,
        topEnd = 24.dp,
        bottomEnd = 24.dp,
        bottomStart = 16.dp,
    )

    /** Dense inner container / group inside a card. */
    val container = RoundedCornerShape(16.dp)

    /** Crisp rounded media/card thumbnails (16–20 dp). */
    val mediaThumb = RoundedCornerShape(18.dp)

    /** Compact rounded media thumbnail for dense thread previews. */
    val mediaThumbSmall = RoundedCornerShape(16.dp)

    /** Compact container for inline controls and input fields. */
    val smallContainer = RoundedCornerShape(12.dp)

    /** Bottom-sheet style sheet with expressive top corners (28 dp). */
    val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    /** Modal dialog / popover surface. */
    val dialog = RoundedCornerShape(28.dp)

    /** Floating toolbar / docked overlay surface. */
    val floatingBar = RoundedCornerShape(24.dp)

    /** Dock attached to the end edge of the window (for example a navigation rail). */
    val rail = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)

    /** Search field / expressive large input. */
    val input = RoundedCornerShape(24.dp)
}
