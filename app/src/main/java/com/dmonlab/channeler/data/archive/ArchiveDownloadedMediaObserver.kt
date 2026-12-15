package com.dmonlab.channeler.data.archive

import com.dmonlab.channeler.data.media.DownloadedMediaItem
import com.dmonlab.channeler.data.media.DownloadedMediaObserver
import com.dmonlab.channeler.data.repository.ArchiveRepository

/**
 * Milestone 5 replacement for [NoOpDownloadedMediaObserver].
 *
 * Every successful single or batch download is recorded in Room and linked to its
 * thread when watched, so archived thread views can open saved local files offline.
 */
class ArchiveDownloadedMediaObserver(
    private val archiveRepository: ArchiveRepository,
) : DownloadedMediaObserver {

    override suspend fun onMediaDownloaded(item: DownloadedMediaItem) {
        archiveRepository.recordDownloadedMedia(item)
    }
}
