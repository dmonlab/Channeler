package com.dmonlab.channeler.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import kotlin.math.roundToInt

/**
 * Channeler app mark, coloured from the active Material scheme so it follows the static
 * Multicolor palette and wallpaper colours in dynamic mode. The bundled mask carries the
 * original knot's antialiased alpha and soft ribbon shading; the gradient supplies the
 * theme hue. Decorative: the wordmark beside it supplies the accessible label.
 */
@Composable
fun BrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
) {
    val scheme = MaterialTheme.colorScheme
    val mask = ImageBitmap.imageResource(R.drawable.brand_mark_mask)
    Canvas(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {},
    ) {
        val dstSize = IntSize(
            width = this.size.width.roundToInt(),
            height = this.size.height.roundToInt(),
        )
        val srcSize = IntSize(mask.width, mask.height)
        // Isolate blend operations in an offscreen layer so DstIn/Multiply affect only
        // this mark and leave the surrounding top-bar surface untouched.
        drawContext.canvas.saveLayer(
            Rect(0f, 0f, this.size.width, this.size.height),
            Paint(),
        )
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(scheme.primary, scheme.secondary),
                start = Offset.Zero,
                end = Offset(this.size.width, this.size.height),
            ),
        )
        drawImage(
            image = mask,
            srcOffset = IntOffset.Zero,
            srcSize = srcSize,
            dstOffset = IntOffset.Zero,
            dstSize = dstSize,
            blendMode = BlendMode.DstIn,
            filterQuality = FilterQuality.High,
        )
        drawImage(
            image = mask,
            srcOffset = IntOffset.Zero,
            srcSize = srcSize,
            dstOffset = IntOffset.Zero,
            dstSize = dstSize,
            blendMode = BlendMode.Multiply,
            filterQuality = FilterQuality.High,
        )
        drawContext.canvas.restore()
    }
}
