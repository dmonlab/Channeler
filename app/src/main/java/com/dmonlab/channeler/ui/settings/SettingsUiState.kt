package com.dmonlab.channeler.ui.settings

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.dmonlab.channeler.data.auth.PassAuthState
import com.dmonlab.channeler.data.model.Board
import com.dmonlab.channeler.data.settings.AppSettings
import com.dmonlab.channeler.data.settings.BoardCategory
import com.dmonlab.channeler.data.settings.BoardCategoryResolver
import com.dmonlab.channeler.data.settings.BoardVisibility
import com.dmonlab.channeler.data.watch.WatchMode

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
    val watchBackgroundChecksEnabled: Boolean = true,
    val watchIntervalMinutes: Int = 30,
    val watchNotificationsEnabled: Boolean = true,
    val watchAutoCreated: Boolean = true,
    val watchAutoReplied: Boolean = true,
    val watchCreatedMode: WatchMode = WatchMode.ALL_POSTS,
    val watchRepliedMode: WatchMode = WatchMode.DIRECT_REPLIES,
    val watchManualMode: WatchMode = WatchMode.ALL_POSTS,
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

    val effectiveBoardCategories: List<BoardCategory>
        get() = BoardCategoryResolver.effectiveCategories(
            boards = boards,
            customCategories = settings.customBoardCategories,
        )

    val assignedBoardCategoryCount: Int
        get() {
            val assignedCodes = effectiveBoardCategories
                .flatMap { it.boardCodes }
                .toSet()
            return boards.count { board ->
                BoardVisibility.normalizeCode(board.code) in assignedCodes
            }
        }
}
