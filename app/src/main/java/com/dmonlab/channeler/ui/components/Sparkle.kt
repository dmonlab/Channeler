package com.dmonlab.channeler.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.ui.theme.LocalSignaturePalette

/** Builds the crisp four-point concave sparkle path inside [rect]. */
internal fun sparklePath(rect: Rect): Path {
    val cx = rect.center.x
    val cy = rect.center.y
    val r = minOf(rect.width, rect.height) / 2f
    val waist = r * 0.14f
    return Path().apply {
        moveTo(cx, cy - r)
        quadraticBezierTo(cx + waist, cy - waist, cx + r, cy)
        quadraticBezierTo(cx + waist, cy + waist, cx, cy + r)
        quadraticBezierTo(cx - waist, cy + waist, cx - r, cy)
        quadraticBezierTo(cx - waist, cy - waist, cx, cy - r)
        close()
    }
}

/**
 * Four-lobe sparkle vector coloured from the resolved signature palette. Static mode
 * uses Coral TL / Gold TR / Mint BR / Iris BL; dynamic uses direct scheme roles.
 * Decorative only: carries no semantics.
 */
@Composable
fun SparkleGlyph(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    val palette = LocalSignaturePalette.current
    Canvas(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {},
    ) {
        val rect = Rect(0f, 0f, this.size.width, this.size.height)
        val path = sparklePath(rect)
        clipPath(path) {
            val cx = rect.center.x
            val cy = rect.center.y
            val left = rect.left
            val top = rect.top
            val right = rect.right
            val bottom = rect.bottom
            drawRect(
                color = palette.lobeTopLeft,
                topLeft = Offset(left, top),
                size = androidx.compose.ui.geometry.Size(cx - left, cy - top),
            )
            drawRect(
                color = palette.lobeTopRight,
                topLeft = Offset(cx, top),
                size = androidx.compose.ui.geometry.Size(right - cx, cy - top),
            )
            drawRect(
                color = palette.lobeBottomRight,
                topLeft = Offset(cx, cy),
                size = androidx.compose.ui.geometry.Size(right - cx, bottom - cy),
            )
            drawRect(
                color = palette.lobeBottomLeft,
                topLeft = Offset(left, cy),
                size = androidx.compose.ui.geometry.Size(cx - left, bottom - cy),
            )
        }
    }
}

/**
 * Circular badge with the four-lobe sparkle. 32dp default / 24dp compact inside pills.
 * Decorative unless the caller adds a content description via semantics.
 */
@Composable
fun SparkleBadge(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    glyphFraction: Float = 0.62f,
) {
    val palette = LocalSignaturePalette.current
    Canvas(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {},
    ) {
        drawCircle(color = palette.badgeDisc)
        val glyphSize = this.size.minDimension * glyphFraction
        val left = (this.size.width - glyphSize) / 2f
        val top = (this.size.height - glyphSize) / 2f
        val rect = Rect(left, top, left + glyphSize, top + glyphSize)
        val path = sparklePath(rect)
        clipPath(path) {
            val cx = rect.center.x
            val cy = rect.center.y
            drawRect(
                color = palette.lobeTopLeft,
                topLeft = Offset(rect.left, rect.top),
                size = androidx.compose.ui.geometry.Size(cx - rect.left, cy - rect.top),
            )
            drawRect(
                color = palette.lobeTopRight,
                topLeft = Offset(cx, rect.top),
                size = androidx.compose.ui.geometry.Size(rect.right - cx, cy - rect.top),
            )
            drawRect(
                color = palette.lobeBottomRight,
                topLeft = Offset(cx, cy),
                size = androidx.compose.ui.geometry.Size(rect.right - cx, rect.bottom - cy),
            )
            drawRect(
                color = palette.lobeBottomLeft,
                topLeft = Offset(rect.left, cy),
                size = androidx.compose.ui.geometry.Size(cx - rect.left, rect.bottom - cy),
            )
        }
    }
}

/** Monochrome four-point sparkle used as a leading glyph inside intelligence pills. */
@Composable
fun MonochromeSparkleGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    Canvas(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {},
    ) {
        val rect = Rect(0f, 0f, this.size.width, this.size.height)
        drawPath(
            path = sparklePath(rect),
            color = tint,
        )
    }
}
