package com.dmonlab.channeler.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Semantic aliases mapped onto the stock Material 3 shape scale
 * (extraSmall=4, small=8, medium=12, large=16, extraLarge=28) plus full pills.
 */
object ExpressiveShapes {
    /** Fully rounded pill: signature pills, chips, search bar, floating actions, badges. */
    val pill: Shape = CircleShape
    val badge: Shape = CircleShape
    val badgeCircle: Shape = CircleShape

    /** Hero/banner and large summary cards (extraLarge). */
    val hero: Shape = RoundedCornerShape(28.dp)
    val cardLarge: Shape = RoundedCornerShape(28.dp)

    /** Standard content cards (large). */
    val card: Shape = RoundedCornerShape(16.dp)
    val cardAsymmetric: Shape = RoundedCornerShape(16.dp)

    /** Small tiles, compact cards, inner grouped panels (medium). */
    val cardSmall: Shape = RoundedCornerShape(12.dp)
    val container: Shape = RoundedCornerShape(12.dp)
    val mediaThumb: Shape = RoundedCornerShape(12.dp)
    val mediaThumbSmall: Shape = RoundedCornerShape(8.dp)
    val smallContainer: Shape = RoundedCornerShape(8.dp)

    /** Icon tiles inside cards/rows (small). */
    val iconTile: Shape = RoundedCornerShape(8.dp)

    /** Modal bottom sheets: extraLarge top corners. */
    val sheet: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val sheetTop: Shape = sheet

    /** Optional floating bottom navigation container. */
    val bottomBar: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    /** Dialogs / popover surfaces. */
    val dialog: Shape = RoundedCornerShape(28.dp)
    val floatingBar: Shape = RoundedCornerShape(16.dp)
    val rail: Shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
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

