package com.dmonlab.channeler.ui.archives

import androidx.annotation.StringRes

/** One-shot snackbar message for archive actions, resolved against string resources. */
data class ArchivesMessage(
    @StringRes val messageRes: Int,
    val formatArgs: List<Any> = emptyList(),
)
