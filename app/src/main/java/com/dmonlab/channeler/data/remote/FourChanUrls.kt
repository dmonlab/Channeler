package com.dmonlab.channeler.data.remote

import com.dmonlab.channeler.data.debug.DebugBoardAssets
import com.dmonlab.channeler.data.model.AttachmentMetadata

/** Central URL builders for 4chan JSON metadata and CDN media. */
object FourChanUrls {

    const val API_BASE_URL = "https://a.4cdn.org/"
    const val CDN_BASE_URL = "https://i.4cdn.org/"
    const val POST_BASE_URL = "https://sys.4chan.org/"

    /** 250px thumbnail (`{tim}s.jpg`) served by i.4cdn.org. */
    fun thumbnailUrl(boardCode: String, attachment: AttachmentMetadata): String =
        DebugBoardAssets.assetUrl(boardCode, attachment.tim)
            ?: "$CDN_BASE_URL${normalizeBoard(boardCode)}/${attachment.tim}s.jpg"

    /** Original file (`{tim}{ext}`) served by i.4cdn.org. */
    fun mediaUrl(boardCode: String, attachment: AttachmentMetadata): String =
        DebugBoardAssets.assetUrl(boardCode, attachment.tim)
            ?: "$CDN_BASE_URL${normalizeBoard(boardCode)}/${attachment.tim}${attachment.ext}"

    private fun normalizeBoard(boardCode: String): String =
        boardCode.trim().lowercase()
}
