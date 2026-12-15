package com.dmonlab.channeler.ui.components

/** One-shot user-facing notices surfaced by read-only refresh flows. */
sealed interface UiNotice {
    data object UpToDate : UiNotice
    data object ShowingCached : UiNotice
    data class RefreshFailed(val message: String) : UiNotice
}
