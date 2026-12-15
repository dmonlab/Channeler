package com.dmonlab.channeler.data.media

/**
 * Downloads a single 4chan media attachment to device storage.
 *
 * Implementations are read-only network consumers: they only GET original files from
 * `i.4cdn.org` using the descriptive User-Agent and never hit the rate-limited JSON API.
 */
interface MediaDownloader {

    suspend fun download(
        request: MediaDownloadRequest,
        onProgress: (downloadedBytes: Long, totalBytes: Long?) -> Unit,
    ): DownloadResult

    suspend fun download(request: MediaDownloadRequest): DownloadResult =
        download(request) { _, _ -> }
}
