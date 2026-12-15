package com.dmonlab.channeler.data.media

import com.dmonlab.channeler.data.settings.AppSettings

/**
 * Resolved destination for downloaded media.
 *
 * [treeUri] is an optional SAF tree document URI picked by the user in Settings. When it
 * is null files are written through MediaStore under the per-collection default folder
 * (`Pictures/<subfolder>`, `Movies/<subfolder>`, `Downloads/<subfolder>`), or the
 * app-specific external directory on API 28.
 */
data class DownloadFolderConfig(
    val treeUri: String? = null,
    val subfolder: String = AppSettings.DEFAULT_DOWNLOAD_SUBFOLDER,
) {
    val hasCustomTree: Boolean get() = !treeUri.isNullOrBlank()

    val effectiveSubfolder: String get() = AppSettings.sanitizeSubfolder(subfolder)

    companion object {
        fun from(settings: AppSettings): DownloadFolderConfig = DownloadFolderConfig(
            treeUri = settings.downloadTreeUri?.takeIf { it.isNotBlank() },
            subfolder = settings.effectiveDownloadSubfolder,
        )
    }
}

/** Supplies the current download folder configuration at download time. */
fun interface DownloadFolderProvider {
    fun current(): DownloadFolderConfig

    companion object {
        val Default = DownloadFolderProvider { DownloadFolderConfig() }
    }
}
