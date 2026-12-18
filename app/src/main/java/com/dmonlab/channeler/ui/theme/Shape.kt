package com.dmonlab.channeler.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Shape token family from docs/design/04-shape-spacing-layout.md.
 * pill = full; sheetTop = 32dp top; hero/cardLarge = 28; card = 24; cardSmall = 20;
 * iconTile = 14. No ad-hoc radii in screens.
 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object ExpressiveShapes {
    /** Fully rounded pill: signature pills, chips, search bar, floating actions, badges. */
    val pill: Shape = CircleShape
    val badge: Shape = CircleShape
    val badgeCircle: Shape = CircleShape

    /** Hero/banner and large summary cards. */
    val hero: Shape = RoundedCornerShape(28.dp)
    val cardLarge: Shape = RoundedCornerShape(28.dp)

    /** Standard category/content cards. */
    val card: Shape = RoundedCornerShape(24.dp)
    val cardAsymmetric: Shape = RoundedCornerShape(24.dp)

    /** Small tiles, compact cards, inner grouped panels. */
    val cardSmall: Shape = RoundedCornerShape(20.dp)
    val container: Shape = RoundedCornerShape(20.dp)
    val mediaThumb: Shape = RoundedCornerShape(20.dp)
    val mediaThumbSmall: Shape = RoundedCornerShape(14.dp)
    val smallContainer: Shape = RoundedCornerShape(12.dp)

    /** Icon tiles inside cards/rows. */
    val iconTile: Shape = RoundedCornerShape(14.dp)

    /** Modal bottom sheets: 32dp top corners. */
    val sheet: Shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    val sheetTop: Shape = sheet

    /** Optional floating bottom navigation container. */
    val bottomBar: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    /** Dialogs / popover surfaces. */
    val dialog: Shape = RoundedCornerShape(28.dp)
    val floatingBar: Shape = RoundedCornerShape(24.dp)
    val rail: Shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
    val input: Shape = CircleShape
}

/** 4dp spacing grid plus screen/touch constants. */
object ChannelerSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp

    val screenPadding = 16.dp
    val sectionGap = 20.dp
    val intraSection = 12.dp
    val minTouchTarget = 48.dp
    val topBarHeight = 56.dp
    val bottomBarHeight = 80.dp
    val searchBarHeight = 56.dp
    val heroMinHeight = 120.dp
    val summaryMinHeight = 76.dp
    val listRowMinHeight = 64.dp
    val tileMinHeight = 132.dp
    val chipVisualHeight = 32.dp

    val categoryGap = 10.dp
    val contentGap = 12.dp
}

