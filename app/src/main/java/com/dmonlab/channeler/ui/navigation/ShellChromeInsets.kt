package com.dmonlab.channeler.ui.navigation

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Insets occupied by the app shell's opaque top/bottom chrome.
 *
 * Scroll containers and overlay controls use these values as content padding /
 * clearance so content never sits underneath the app bars, navigation bar or rail.
 */
@Immutable
data class ShellChromeInsets(
    val top: Dp = 0.dp,
    val bottom: Dp = 0.dp,
    val start: Dp = 0.dp,
    val end: Dp = 0.dp,
)

val LocalShellChromeInsets = staticCompositionLocalOf { ShellChromeInsets() }
