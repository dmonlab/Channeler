package com.dmonlab.channeler.ui.media

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Small set of media-control icons that are not in `material-icons-core`
 * (pause, download, volume on/off). Defined locally so Milestone 3 does not need the
 * large `material-icons-extended` artifact.
 */
object MediaIcons {

    val Pause: ImageVector by lazy {
        ImageVector.Builder(
            name = "MediaPause",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 5f)
                lineTo(10f, 5f)
                lineTo(10f, 19f)
                lineTo(6f, 19f)
                close()
                moveTo(14f, 5f)
                lineTo(18f, 5f)
                lineTo(18f, 19f)
                lineTo(14f, 19f)
                close()
            }
        }.build()
    }

    val Download: ImageVector by lazy {
        ImageVector.Builder(
            name = "MediaDownload",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11f, 3f)
                lineTo(13f, 3f)
                lineTo(13f, 12f)
                lineTo(17f, 12f)
                lineTo(12f, 17f)
                lineTo(7f, 12f)
                lineTo(11f, 12f)
                close()
                moveTo(5f, 19f)
                lineTo(19f, 19f)
                lineTo(19f, 21f)
                lineTo(5f, 21f)
                close()
            }
        }.build()
    }

    val VolumeUp: ImageVector by lazy {
        ImageVector.Builder(
            name = "MediaVolumeUp",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 9f)
                lineTo(7f, 9f)
                lineTo(12f, 4f)
                lineTo(12f, 20f)
                lineTo(7f, 15f)
                lineTo(3f, 15f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(15.5f, 9f)
                curveTo(16.6f, 10f, 16.6f, 14f, 15.5f, 15f)
                moveTo(18f, 6.5f)
                curveTo(20.5f, 9f, 20.5f, 15f, 18f, 17.5f)
            }
        }.build()
    }

    val VolumeOff: ImageVector by lazy {
        ImageVector.Builder(
            name = "MediaVolumeOff",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 9f)
                lineTo(7f, 9f)
                lineTo(12f, 4f)
                lineTo(12f, 20f)
                lineTo(7f, 15f)
                lineTo(3f, 15f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(15.5f, 9.5f)
                lineTo(20.5f, 14.5f)
                moveTo(20.5f, 9.5f)
                lineTo(15.5f, 14.5f)
            }
        }.build()
    }
}
