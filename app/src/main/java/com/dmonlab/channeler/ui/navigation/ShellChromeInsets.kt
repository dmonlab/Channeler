package com.dmonlab.channeler.ui.navigation

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Insets occupied by the app shell's translucent top/bottom chrome.
 *
 * Content is hosted edge-to-edge behind the bars so live scrolling content shows through
 * the translucent surfaces; scroll containers and overlay controls use these values as
 * content padding / clearance rather than padding the whole navigation host.
 */
@Immutable
data class ShellChromeInsets(
    val top: Dp = 0.dp,
    val bottom: Dp = 0.dp,
    val start: Dp = 0.dp,
    val end: Dp = 0.dp,
)

val LocalShellChromeInsets = staticCompositionLocalOf { ShellChromeInsets() }
