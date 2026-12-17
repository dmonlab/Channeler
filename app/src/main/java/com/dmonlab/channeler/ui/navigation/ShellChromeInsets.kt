package com.dmonlab.channeler.ui.navigation

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Insets occupied by the app shell's opaque top/bottom chrome.
 *
 * Scroll containers and overlay controls use these values as content padding / clearance
 * so content never sits underneath the app bars or system bars. The shell has no bottom
 * tab bar: [bottom] is only the system/gesture navigation inset (or the system inset left
 * over by a pushed screen's scaffold), never a reserved bottom-navigation height.
 */
@Immutable
data class ShellChromeInsets(
    val top: Dp = 0.dp,
    val bottom: Dp = 0.dp,
    val start: Dp = 0.dp,
    val end: Dp = 0.dp,
) {
    /** Bottom content padding for scroll containers: system inset plus the caller's gap. */
    fun scrollContentBottomPadding(extra: Dp = 0.dp): Dp =
        sanitize(bottom) + sanitize(extra)

    private fun sanitize(value: Dp): Dp =
        if (value.value.isNaN() || value.value.isInfinite() || value < 0.dp) 0.dp else value
}

val LocalShellChromeInsets = staticCompositionLocalOf { ShellChromeInsets() }
