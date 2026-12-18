package com.dmonlab.channeler.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutTest {

    @Test
    fun categoryGridReflowsAtDocumentedBreakpoints() {
        // 3 columns normal on phones.
        assertEquals(3, AdaptiveLayout.categoryColumns(1.0f, 360f))
        assertEquals(3, AdaptiveLayout.categoryColumns(1.0f, 340f))
        // 2 columns at fontScale >= 1.3 or width < 340dp.
        assertEquals(3, AdaptiveLayout.categoryColumns(1.29f, 360f))
        assertEquals(2, AdaptiveLayout.categoryColumns(1.3f, 360f))
        assertEquals(2, AdaptiveLayout.categoryColumns(1.0f, 339f))
        assertEquals(2, AdaptiveLayout.categoryColumns(1.0f, 319f))
        // 1 column of horizontal tiles at fontScale >= 1.8; 2 at >= 600dp width.
        assertFalse(AdaptiveLayout.useHorizontalCategoryTiles(1.79f))
        assertTrue(AdaptiveLayout.useHorizontalCategoryTiles(1.8f))
        assertTrue(AdaptiveLayout.useHorizontalCategoryTiles(2.0f))
        assertEquals(1, AdaptiveLayout.categoryColumns(1.8f, 599f))
        assertEquals(1, AdaptiveLayout.categoryColumns(1.8f, 480f))
        assertEquals(2, AdaptiveLayout.categoryColumns(1.8f, 600f))
        assertEquals(2, AdaptiveLayout.categoryColumns(2.0f, 720f))
    }

    @Test
    fun contentGridCollapsesToOneColumnAtHighScaleOrNarrowWidth() {
        assertEquals(2, AdaptiveLayout.contentColumns(1.0f, 360f))
        assertEquals(2, AdaptiveLayout.contentColumns(1.0f, 320f))
        assertEquals(1, AdaptiveLayout.contentColumns(1.0f, 319f))
        assertEquals(2, AdaptiveLayout.contentColumns(1.59f, 360f))
        assertEquals(1, AdaptiveLayout.contentColumns(1.6f, 360f))
        assertEquals(1, AdaptiveLayout.contentColumns(2.0f, 720f))
        // Wide windows add columns by width.
        assertEquals(3, AdaptiveLayout.contentColumns(1.0f, 600f))
        assertEquals(4, AdaptiveLayout.contentColumns(1.0f, 840f))
    }

    @Test
    fun categoryGridLayoutCarriesHorizontalVariant() {
        val normal = categoryGridLayout(1.0f, 360f)
        assertEquals(CategoryGridLayout(columns = 3, horizontalTiles = false), normal)
        val high = categoryGridLayout(2.0f, 360f)
        assertEquals(CategoryGridLayout(columns = 1, horizontalTiles = true), high)
        val tablet = categoryGridLayout(2.0f, 600f)
        assertEquals(CategoryGridLayout(columns = 2, horizontalTiles = true), tablet)
    }

    @Test
    fun progressFractionIsClampedAndMatchesPercentage() {
        assertEquals(0.68f, AdaptiveLayout.progressFraction(68f, 100f), 0.0001f)
        assertEquals(0f, AdaptiveLayout.progressFraction(0f, 100f), 0.0001f)
        assertEquals(1f, AdaptiveLayout.progressFraction(150f, 100f), 0.0001f)
        assertEquals(0f, AdaptiveLayout.progressFraction(5f, 0f), 0.0001f)
        assertEquals(0f, AdaptiveLayout.progressFraction(Float.NaN, 100f), 0.0001f)
        assertEquals(0f, AdaptiveLayout.progressFraction(5f, -10f), 0.0001f)
    }

    @Test
    fun navLabelsCapAt130PercentAndKeepFullSemanticsElsewhere() {
        assertEquals(1.0f, AdaptiveLayout.bottomBarLabelFontScale(1.0f), 0.0001f)
        assertEquals(1.3f, AdaptiveLayout.bottomBarLabelFontScale(1.3f), 0.0001f)
        assertEquals(1.3f, AdaptiveLayout.bottomBarLabelFontScale(1.5f), 0.0001f)
        assertEquals(1.3f, AdaptiveLayout.bottomBarLabelFontScale(2.0f), 0.0001f)
    }

    @Test
    fun floatingPillClearsSystemInsetAndEdgeMargin() {
        assertEquals(16f, AdaptiveLayout.floatingPillBottomOffsetDp(0f), 0.001f)
        assertEquals(40f, AdaptiveLayout.floatingPillBottomOffsetDp(24f), 0.001f)
        assertEquals(16f, AdaptiveLayout.floatingPillBottomOffsetDp(-8f), 0.001f)
        assertEquals(16f, AdaptiveLayout.floatingPillBottomOffsetDp(Float.NaN), 0.001f)
    }
}
