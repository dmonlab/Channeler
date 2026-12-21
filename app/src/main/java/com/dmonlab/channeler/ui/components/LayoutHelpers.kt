package com.dmonlab.channeler.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared spacing helpers for screens with a floating refresh control.
 *
 * The floating button is anchored at the bottom-end of the screen content, so lazy list
 * content must reserve at least the button's full footprint plus its edge margins and a
 * comfortable extra gap. [contentBottomPadding] also accepts the system/gesture
 * navigation-bar inset (the shell has no bottom tab bar) so screens can explicitly reserve
 * space for system bars in addition to the button even if they are hosted outside a Scaffold.
 */
object FloatingRefreshLayout {
    val ButtonSize: Dp = 56.dp
    val EdgeMargin: Dp = 16.dp
    val ExtraGap: Dp = 24.dp

    /** Base clearance from the bottom of the list to the last item (strictly <1 alpha UI). */
    val Clearance: Dp = ButtonSize + EdgeMargin * 2 + ExtraGap

    /** Bottom content padding accounting for the FAB footprint plus optional inset. */
    fun contentBottomPadding(navigationBarInset: Dp = 0.dp): Dp {
        val safeInset = if (navigationBarInset.value.isNaN() || navigationBarInset < 0.dp) {
            0.dp
        } else {
            navigationBarInset
        }
        return Clearance + safeInset
    }

    /** Bottom padding for snackbars so they sit above the floating refresh button. */
    val SnackbarBottomPadding: Dp = EdgeMargin + ButtonSize + 16.dp
}

/**
 * Resolves the bottom content padding for catalog/thread lists, reserving both the
 * floating refresh button's footprint and the supplied shell system-bar inset.
 *
 * Pass the shell chrome bottom inset once; it already contains only the system/gesture
 * navigation inset (never a bottom-tab height). This helper does not add any further
 * system inset so lists hosted inside the app shell never double-count the navigation bar.
 */
fun refreshContentBottomPadding(shellBottomInset: Dp): Dp =
    FloatingRefreshLayout.contentBottomPadding(shellBottomInset)

/**
 * Legacy standalone helper that reads the navigation-bar inset directly. Prefer the
 * shell-aware overload above when hosted inside a shell that exposes chrome insets.
 */
@Composable
fun refreshContentBottomPadding(): Dp {
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return refreshContentBottomPadding(navInset)
}
