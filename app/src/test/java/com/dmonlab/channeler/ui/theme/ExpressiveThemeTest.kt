package com.dmonlab.channeler.ui.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressiveThemeTest {

    @Test
    fun shapeTokensUseStockMaterial3Scale() {
        assertEquals(ExpressiveShapes.pill, ExpressiveShapes.badge)
        assertEquals(ExpressiveShapes.hero, ExpressiveShapes.cardLarge)
        assertNotEquals(ExpressiveShapes.card, ExpressiveShapes.cardSmall)
        assertEquals(ExpressiveShapes.sheetTop, ExpressiveShapes.sheet)
        assertNotEquals(ExpressiveShapes.card, ExpressiveShapes.iconTile)
    }

    @Test
    fun metadataStylesUseTabularSansFigures() {
        val metadata = AppTextStyles.metadata
        assertEquals(FontFamily.SansSerif, metadata.fontFamily)
        assertTrue(metadata.fontFeatureSettings?.contains("tnum") == true)
        assertEquals(FontFamily.SansSerif, AppTextStyles.postNumber.fontFamily)
        assertTrue(AppTextStyles.metadataStrong.fontWeight == FontWeight.SemiBold)
        assertTrue(AppTextStyles.boardCode.fontFeatureSettings?.contains("tnum") == true)
    }

    @Test
    fun animationDisabledResolvesInstantMotion() {
        val disabled = MotionSpecs(enabled = false, speed = 2f)
        assertEquals(0, disabled.durationMillis(220))
        assertEquals(0L, disabled.durationMillis(220L))
        assertEquals(0, disabled.durationMillis(ExpressiveMotionTokens.MEDIUM_MILLIS))

        val enabled = MotionSpecs(enabled = true, speed = 2f)
        assertEquals(110, enabled.durationMillis(220))
    }
}
