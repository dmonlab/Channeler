package com.dmonlab.channeler.ui.settings

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.dmonlab.channeler.data.auth.PassAuthState
import com.dmonlab.channeler.data.model.Board
import com.dmonlab.channeler.data.settings.AppSettings
import com.dmonlab.channeler.data.settings.BoardVisibility

/** One-shot message shown as a snackbar on the Settings screen. */
data class SettingsMessage(
    @StringRes val messageRes: Int,
    val formatArgs: List<Any> = emptyList(),
)

/** Immutable UI state for the full Settings screen. */
@Immutable
data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val boards: List<Board> = emptyList(),
    val backgroundSyncEnabled: Boolean = true,
    val wifiOnly: Boolean = false,
    val syncIntervalMinutes: Int = 30,
    val maxArchivedThreads: Int = 100,
    val saveAttachmentMedia: Boolean = true,
    val passAuthState: PassAuthState = PassAuthState.SignedOut,
    val isPassBusy: Boolean = false,
    val passError: SettingsMessage? = null,
    val message: SettingsMessage? = null,
) {
    val visibleBoardCount: Int
        get() = BoardVisibility.apply(
            boards = boards,
            hiddenBoardCodes = settings.hiddenBoardCodes,
            showNsfwBoards = settings.showNsfwBoards,
        ).size
}
