package com.dmonlab.channeler.ui.components

import androidx.compose.runtime.Immutable
import com.dmonlab.channeler.data.settings.CardLayout

/** Pure adaptive layout helpers shared by screens, previews and tests. */
object AdaptiveLayout {
    const val CATEGORY_TWO_COLUMN_FONT_SCALE = 1.3f
    const val CATEGORY_HORIZONTAL_FONT_SCALE = 1.8f
    const val CATEGORY_NARROW_WIDTH_DP = 340f
    const val CATEGORY_HORIZONTAL_WIDE_WIDTH_DP = 600f
    const val CONTENT_ONE_COLUMN_FONT_SCALE = 1.6f
    const val CONTENT_NARROW_WIDTH_DP = 320f
    const val GALLERY_TWO_COLUMN_WIDTH_DP = 600f
    const val NAV_LABEL_MAX_FONT_SCALE = 1.3f

    /** True when categories switch from squircle grid cards to horizontal tiles. */
    fun useHorizontalCategoryTiles(fontScale: Float): Boolean =
        sanitizeFontScale(fontScale) >= CATEGORY_HORIZONTAL_FONT_SCALE

    /** Column count for the category grid at the given font scale and width. */
    fun categoryColumns(fontScale: Float, widthDp: Float): Int {
        val scale = sanitizeFontScale(fontScale)
        val width = sanitizeWidth(widthDp)
        if (scale >= CATEGORY_HORIZONTAL_FONT_SCALE) {
            if (width >= CATEGORY_HORIZONTAL_WIDE_WIDTH_DP) return 2
            return 1
        }
        if (scale >= CATEGORY_TWO_COLUMN_FONT_SCALE || width < CATEGORY_NARROW_WIDTH_DP) return 2
        return 3
    }

    /** Column count for content/folder tile grids. */
    fun contentColumns(fontScale: Float, widthDp: Float): Int {
        val scale = sanitizeFontScale(fontScale)
        val width = sanitizeWidth(widthDp)
        if (scale >= CONTENT_ONE_COLUMN_FONT_SCALE || width < CONTENT_NARROW_WIDTH_DP) return 1
        return when {
            width >= 840f -> 4
            width >= 600f -> 3
            else -> 2
        }
    }

    /**
     * Column count for browse cards. List is always one column; Gallery is one large
     * artwork column on phones and adds a second column on wide windows; Classic and
     * Compact follow the adaptive content grid.
     */
    fun cardColumns(layout: CardLayout, fontScale: Float, widthDp: Float): Int {
        val scale = sanitizeFontScale(fontScale)
        val width = sanitizeWidth(widthDp)
        return when (layout) {
            CardLayout.LIST -> 1
            CardLayout.GALLERY -> {
                if (scale >= CONTENT_ONE_COLUMN_FONT_SCALE || width < GALLERY_TWO_COLUMN_WIDTH_DP) {
                    1
                } else {
                    2
                }
            }
            CardLayout.CLASSIC, CardLayout.COMPACT -> contentColumns(scale, width)
        }
    }

    /** Preview cards in the Card layout setting: 2 columns normally, 1 at large text. */
    fun cardLayoutPickerColumns(fontScale: Float): Int =
        if (sanitizeFontScale(fontScale) >= CONTENT_ONE_COLUMN_FONT_SCALE) 1 else 2

    /** Visual bottom-navigation labels cap at 1.3x; accessibility labels stay full names. */
    fun bottomBarLabelFontScale(fontScale: Float): Float =
        sanitizeFontScale(fontScale).coerceAtMost(NAV_LABEL_MAX_FONT_SCALE)

    /** Exact, clamped progress fraction for SummaryCard and tests. */
    fun progressFraction(used: Float, total: Float): Float {
        if (used.isNaN() || total.isNaN() || total <= 0f) return 0f
        return (used / total).coerceIn(0f, 1f)
    }

    /** Floating pill bottom offset above the bottom bar / system inset. */
    fun floatingPillBottomOffsetDp(bottomInsetDp: Float): Float {
        val inset = if (bottomInsetDp.isNaN() || bottomInsetDp < 0f) 0f else bottomInsetDp
        return inset + 16f
    }

    private fun sanitizeFontScale(value: Float): Float =
        if (value.isNaN() || value <= 0f) 1f else value

    private fun sanitizeWidth(value: Float): Float =
        if (value.isNaN() || value <= 0f) 360f else value
}

/** Resolved grid configuration for a category grid. */
@Immutable
data class CategoryGridLayout(
    val columns: Int,
    val horizontalTiles: Boolean,
)

fun categoryGridLayout(fontScale: Float, widthDp: Float): CategoryGridLayout =
    CategoryGridLayout(
        columns = AdaptiveLayout.categoryColumns(fontScale, widthDp),
        horizontalTiles = AdaptiveLayout.useHorizontalCategoryTiles(fontScale),
    )
