package com.dmonlab.channeler.data.debug

import com.dmonlab.channeler.data.model.AttachmentMetadata

/**
 * Bundled test images for the local Debug Board. Posts attach these by synthetic tim
 * and resolve to `file:///android_asset/...` URLs so aspect-ratio testing works offline.
 */
object DebugBoardAssets {

    private data class Asset(
        val path: String,
        val width: Int,
        val height: Int,
        val label: String,
    )

    private val assets: Map<Long, Asset> = mapOf(
        9_100_001L to Asset("debug/ratio_4x3.png", 800, 600, "4x3"),
        9_100_002L to Asset("debug/ratio_16x9.png", 960, 540, "16x9"),
        9_100_003L to Asset("debug/ratio_1x1.png", 600, 600, "1x1"),
        9_100_004L to Asset("debug/ratio_3x4.png", 600, 800, "3x4"),
        9_100_005L to Asset("debug/ratio_9x16.png", 540, 960, "9x16"),
        9_100_006L to Asset("debug/ratio_5x2.png", 1000, 400, "5x2"),
        9_100_007L to Asset("debug/ratio_2x5.png", 400, 1000, "2x5"),
        9_100_011L to Asset("debug/ratio_3x1.png", 900, 300, "3x1"),
        9_100_012L to Asset("debug/ratio_1x3.png", 300, 900, "1x3"),
        9_100_013L to Asset("debug/ratio_4x1.png", 1200, 300, "4x1"),
        9_100_014L to Asset("debug/ratio_1x4.png", 300, 1200, "1x4"),
        9_100_015L to Asset("debug/ratio_399x1000.png", 399, 1000, "399x1000"),
        9_100_016L to Asset("debug/ratio_2501x1000.png", 2501, 1000, "2501x1000"),
    )

    val withinLimitTims = listOf(
        9_100_001L,
        9_100_002L,
        9_100_003L,
        9_100_004L,
        9_100_005L,
        9_100_006L,
        9_100_007L,
    )

    val outsideLimitTims = listOf(
        9_100_011L,
        9_100_012L,
        9_100_013L,
        9_100_014L,
        9_100_015L,
        9_100_016L,
    )

    val allTims: Set<Long> get() = assets.keys

    fun assetUrl(boardCode: String, tim: Long): String? {
        if (!boardCode.trim().trim('/').equals(DebugBoard.CODE, ignoreCase = true)) return null
        val asset = assets[tim] ?: return null
        return "file:///android_asset/${asset.path}"
    }

    fun attachment(tim: Long): AttachmentMetadata? {
        val asset = assets[tim] ?: return null
        return AttachmentMetadata(
            tim = tim,
            ext = ".png",
            width = asset.width,
            height = asset.height,
            thumbnailWidth = asset.width,
            thumbnailHeight = asset.height,
            fileSizeBytes = 18_000L,
            originalFilename = "debug-ratio-${asset.label}",
        )
    }
}
