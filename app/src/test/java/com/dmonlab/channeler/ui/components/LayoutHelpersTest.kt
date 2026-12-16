package com.dmonlab.channeler.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutHelpersTest {

    @Test
    fun refreshClearanceIncludesButtonSizeBothMarginsAndGap() {
        val expected = FloatingRefreshLayout.ButtonSize +
            FloatingRefreshLayout.EdgeMargin * 2 +
            FloatingRefreshLayout.ExtraGap
        assertEquals(expected, FloatingRefreshLayout.Clearance)
        assertTrue(FloatingRefreshLayout.Clearance > FloatingRefreshLayout.ButtonSize)
    }

    @Test
    fun contentBottomPaddingAddsNavigationInsetAndRejectsInvalidValues() {
        assertEquals(
            FloatingRefreshLayout.Clearance,
            FloatingRefreshLayout.contentBottomPadding(),
        )
        assertEquals(
            FloatingRefreshLayout.Clearance + 24.dp,
            FloatingRefreshLayout.contentBottomPadding(24.dp),
        )
        assertEquals(
            FloatingRefreshLayout.Clearance,
            FloatingRefreshLayout.contentBottomPadding((-8).dp),
        )
        assertEquals(
            FloatingRefreshLayout.Clearance,
            FloatingRefreshLayout.contentBottomPadding(Float.NaN.dp),
        )
    }

    @Test
    fun snackbarSitsAboveFloatingRefreshButton() {
        assertTrue(
            FloatingRefreshLayout.SnackbarBottomPadding > FloatingRefreshLayout.ButtonSize,
        )
    }
}
