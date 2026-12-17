package com.dmonlab.channeler.ui.thread

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Small local icons used by the thread top-bar actions. */
object ThreadHeaderIcons {

    val Archive: ImageVector by lazy {
        ImageVector.Builder(
            name = "ThreadArchive",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 3f)
                lineTo(18f, 3f)
                lineTo(18f, 21f)
                lineTo(12f, 17f)
                lineTo(6f, 21f)
                close()
            }
        }.build()
    }

    val Sort: ImageVector by lazy {
        ImageVector.Builder(
            name = "ThreadSort",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 6f)
                lineTo(20f, 6f)
                lineTo(20f, 8f)
                lineTo(4f, 8f)
                close()
                moveTo(4f, 11f)
                lineTo(14f, 11f)
                lineTo(14f, 13f)
                lineTo(4f, 13f)
                close()
                moveTo(4f, 16f)
                lineTo(9f, 16f)
                lineTo(9f, 18f)
                lineTo(4f, 18f)
                close()
            }
        }.build()
    }

    val SortAscending: ImageVector by lazy {
        ImageVector.Builder(
            name = "ThreadSortAscending",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11f, 5f)
                lineTo(13f, 5f)
                lineTo(13f, 16f)
                lineTo(16f, 16f)
                lineTo(12f, 21f)
                lineTo(8f, 16f)
                lineTo(11f, 16f)
                close()
            }
        }.build()
    }

    val SortDescending: ImageVector by lazy {
        ImageVector.Builder(
            name = "ThreadSortDescending",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11f, 19f)
                lineTo(13f, 19f)
                lineTo(13f, 8f)
                lineTo(16f, 8f)
                lineTo(12f, 3f)
                lineTo(8f, 8f)
                lineTo(11f, 8f)
                close()
            }
        }.build()
    }
}
