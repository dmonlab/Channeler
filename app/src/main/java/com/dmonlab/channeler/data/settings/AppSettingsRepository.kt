package com.dmonlab.channeler.data.settings

import kotlinx.coroutines.flow.StateFlow

/**
 * Persisted settings boundary used by the app shell, Settings screen, Boards screen and
 * media downloader. [settings] is a hot [StateFlow] so every screen reacts immediately.
 */
interface AppSettingsRepository {

    val settings: StateFlow<AppSettings>

    fun setThemeMode(mode: ThemeMode)

    fun setThemePalette(palette: ThemePalette)

    fun setUiScale(scale: Float)

    fun setCardLayout(layout: CardLayout)

    fun setReplyLayout(layout: ReplyLayout)

    fun setBoardCardLayout(boardCode: String, layout: CardLayout?)

    fun setBoardReplyLayout(boardCode: String, layout: ReplyLayout?)

    fun resetBoardLayoutOverride(boardCode: String)

    fun setThumbnailAspectMode(mode: ThumbnailAspectMode)

    fun setFontScale(scale: Float)

    fun setAnimationsEnabled(enabled: Boolean)

    fun setAnimationSpeed(speed: Float)

    fun setVideoMutedByDefault(muted: Boolean)

    fun setHighQualityImagePreviews(enabled: Boolean)

    fun setSyncThreadWithMediaViewer(enabled: Boolean)

    fun setShowNsfwToggleOnHome(show: Boolean)

    fun setShowNsfwBoards(show: Boolean)

    fun setNsfwStartupMode(mode: NsfwStartupMode)

    fun setBlurNsfwMediaPreviews(blur: Boolean)

    fun setBoardCategoriesEnabled(enabled: Boolean)

    /** Replaces custom category definitions; `null` restores the built-in defaults. */
    fun setCustomBoardCategories(categories: List<BoardCategory>?)

    fun resetBoardCategories() {
        setCustomBoardCategories(null)
    }

    /** Shows or hides a single board on the Boards / Home screen and throughout the app. */
    fun setBoardVisible(boardCode: String, visible: Boolean)

    /** Replaces the hidden-board set (for example "Show all boards"). */
    fun setHiddenBoardCodes(boardCodes: Set<String>)

    /** Persists the complete set of pinned/favorite board codes. */
    fun setPinnedBoardCodes(boardCodes: Set<String>)

    /** Pins or unpins a single board, preserving all other pins. */
    fun setBoardPinned(boardCode: String, pinned: Boolean)

    fun setDownloadSubfolder(subfolder: String)

    /** Sets or clears the SAF tree URI for custom download folders. */
    fun setDownloadTreeUri(treeUri: String?)

    fun setCatalogSort(sort: CatalogSortMode, descending: Boolean)

    fun setThreadPostSort(sort: ThreadPostSort, descending: Boolean)

    fun setThreadControlsPlacement(placement: ThreadControlsPlacement)

    fun setThreadAutoRefreshEnabled(enabled: Boolean)

    fun setThreadAutoRefreshInterval(seconds: Int)

    fun setDebugBoardEnabled(enabled: Boolean)

    fun setStartupScreen(screen: StartupScreen)

    /** Legacy bridge: true selects Last page, false selects Pinned. */
    fun setRememberLastScreen(enabled: Boolean) {
        setStartupScreen(if (enabled) StartupScreen.LAST_PAGE else StartupScreen.PINNED)
    }

    // Convenience bulk helpers used by the Settings screen.
    fun resetAppearance() {
        setThemeMode(ThemeMode.SYSTEM)
        setThemePalette(ThemePalette.DYNAMIC)
        setUiScale(AppSettings.DEFAULT_UI_SCALE)
        setCardLayout(CardLayout.CLASSIC)
        setReplyLayout(ReplyLayout.CARDS)
        setFontScale(AppSettings.DEFAULT_FONT_SCALE)
        setAnimationsEnabled(true)
        setAnimationSpeed(AppSettings.DEFAULT_ANIMATION_SPEED)
    }
}
