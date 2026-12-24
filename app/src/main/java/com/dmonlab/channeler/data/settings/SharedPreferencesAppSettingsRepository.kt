package com.dmonlab.channeler.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * [AppSettingsRepository] backed by a [SettingsKeyValueStore] (SharedPreferences in
 * production, in-memory fake in JVM tests).
 *
 * Writes update the in-memory StateFlow immediately and persist through the store, so
 * the UI never waits for disk and settings survive app restarts.
 */
class SharedPreferencesAppSettingsRepository(
    private val store: SettingsKeyValueStore,
) : AppSettingsRepository {

    private val _settings = MutableStateFlow(load())
    override val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings {
        val defaults = AppSettings()
        val nsfwStartupMode = enumOrDefault(
            store.getString(KEY_NSFW_STARTUP_MODE),
            defaults.nsfwStartupMode,
        )
        val rememberedShowNsfwBoards = store.getBoolean(
            KEY_SHOW_NSFW_BOARDS,
            defaults.showNsfwBoards,
        )
        val showNsfwBoards = when (nsfwStartupMode) {
            NsfwStartupMode.ON -> true
            NsfwStartupMode.OFF -> false
            NsfwStartupMode.REMEMBER -> rememberedShowNsfwBoards
        }
        return AppSettings(
            themeMode = enumOrDefault(store.getString(KEY_THEME_MODE), defaults.themeMode),
            themePalette = enumOrDefault(store.getString(KEY_THEME_PALETTE), defaults.themePalette),
            uiScale = store.getFloat(KEY_UI_SCALE, defaults.uiScale),
            cardLayout = loadCardLayout(defaults.cardLayout),
            replyLayout = enumOrDefault(
                store.getString(KEY_REPLY_LAYOUT),
                defaults.replyLayout,
            ),
            boardLayoutOverrides = BoardLayoutOverridesCodec.decode(
                store.getString(KEY_BOARD_LAYOUT_OVERRIDES),
            ),
            thumbnailAspectMode = enumOrDefault(
                store.getString(KEY_THUMBNAIL_ASPECT_MODE),
                defaults.thumbnailAspectMode,
            ),
            fontSizeScale = store.getFloat(KEY_FONT_SCALE, defaults.fontSizeScale),
            animationsEnabled = store.getBoolean(KEY_ANIMATIONS_ENABLED, defaults.animationsEnabled),
            animationSpeed = store.getFloat(KEY_ANIMATION_SPEED, defaults.animationSpeed),
            videoMutedByDefault = store.getBoolean(KEY_VIDEO_MUTED, defaults.videoMutedByDefault),
            highQualityImagePreviews = store.getBoolean(
                KEY_HIGH_QUALITY_IMAGE_PREVIEWS,
                defaults.highQualityImagePreviews,
            ),
            syncThreadWithMediaViewer = store.getBoolean(
                KEY_SYNC_THREAD_WITH_MEDIA_VIEWER,
                defaults.syncThreadWithMediaViewer,
            ),
            showNsfwToggleOnHome = store.getBoolean(KEY_SHOW_NSFW_TOGGLE, defaults.showNsfwToggleOnHome),
            showNsfwBoards = showNsfwBoards,
            nsfwStartupMode = nsfwStartupMode,
            blurNsfwMediaPreviews = store.getBoolean(
                KEY_BLUR_NSFW_MEDIA_PREVIEWS,
                defaults.blurNsfwMediaPreviews,
            ),
            boardCategoriesEnabled = store.getBoolean(
                KEY_BOARD_CATEGORIES_ENABLED,
                defaults.boardCategoriesEnabled,
            ),
            customBoardCategories = store.getString(KEY_CUSTOM_BOARD_CATEGORIES)
                ?.let { BoardCategoryCodec.decode(it) },
            hiddenBoardCodes = store.getStringSet(KEY_HIDDEN_BOARDS)
                ?.let { AppSettings.sanitizeBoardCodes(it) }
                ?: defaults.hiddenBoardCodes,
            pinnedBoardCodes = store.getStringSet(KEY_PINNED_BOARDS)
                ?.let { AppSettings.sanitizeBoardCodes(it) }
                ?: defaults.pinnedBoardCodes,
            downloadSubfolder = store.getString(KEY_DOWNLOAD_SUBFOLDER)
                ?: defaults.downloadSubfolder,
            downloadTreeUri = store.getString(KEY_DOWNLOAD_TREE_URI),
            catalogSort = enumOrDefault(store.getString(KEY_CATALOG_SORT), defaults.catalogSort),
            catalogSortDescending = store.getBoolean(
                KEY_CATALOG_SORT_DESC,
                defaults.catalogSortDescending,
            ),
            threadPostSort = enumOrDefault(
                store.getString(KEY_THREAD_POST_SORT),
                defaults.threadPostSort,
            ),
            threadPostSortDescending = store.getBoolean(
                KEY_THREAD_POST_SORT_DESC,
                defaults.threadPostSortDescending,
            ),
            threadControlsPlacement = enumOrDefault(
                store.getString(KEY_THREAD_CONTROLS_PLACEMENT),
                defaults.threadControlsPlacement,
            ),
            threadAutoRefreshEnabled = store.getBoolean(
                KEY_THREAD_AUTO_REFRESH_ENABLED,
                defaults.threadAutoRefreshEnabled,
            ),
            threadAutoRefreshIntervalSeconds = store.getInt(
                KEY_THREAD_AUTO_REFRESH_INTERVAL,
                defaults.threadAutoRefreshIntervalSeconds,
            ),
            debugBoardEnabled = store.getBoolean(
                KEY_DEBUG_BOARD,
                defaults.debugBoardEnabled,
            ),
            startupScreen = loadStartupScreen(defaults.startupScreen),
        ).sanitize()
    }

    override fun setThemeMode(mode: ThemeMode) {
        if (_settings.value.themeMode == mode) return
        store.putString(KEY_THEME_MODE, mode.name)
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    override fun setThemePalette(palette: ThemePalette) {
        if (_settings.value.themePalette == palette) return
        store.putString(KEY_THEME_PALETTE, palette.name)
        _settings.value = _settings.value.copy(themePalette = palette)
    }

    override fun setUiScale(scale: Float) {
        val sanitized = AppSettings.sanitizeScale(
            scale,
            AppSettings.MIN_UI_SCALE,
            AppSettings.MAX_UI_SCALE,
            AppSettings.DEFAULT_UI_SCALE,
        )
        if (_settings.value.uiScale == sanitized) return
        store.putFloat(KEY_UI_SCALE, sanitized)
        _settings.value = _settings.value.copy(uiScale = sanitized)
    }

    override fun setCardLayout(layout: CardLayout) {
        if (_settings.value.cardLayout == layout) return
        store.putString(KEY_CARD_LAYOUT, layout.name)
        _settings.value = _settings.value.copy(cardLayout = layout)
    }

    override fun setReplyLayout(layout: ReplyLayout) {
        if (_settings.value.replyLayout == layout) return
        store.putString(KEY_REPLY_LAYOUT, layout.name)
        _settings.value = _settings.value.copy(replyLayout = layout)
    }

    override fun setBoardCardLayout(boardCode: String, layout: CardLayout?) {
        updateBoardLayoutOverride(boardCode) { current -> current.copy(cardLayout = layout) }
    }

    override fun setBoardReplyLayout(boardCode: String, layout: ReplyLayout?) {
        updateBoardLayoutOverride(boardCode) { current -> current.copy(replyLayout = layout) }
    }

    override fun resetBoardLayoutOverride(boardCode: String) {
        updateBoardLayoutOverride(boardCode) { null }
    }

    private fun updateBoardLayoutOverride(
        boardCode: String,
        transform: (BoardLayoutOverride) -> BoardLayoutOverride?,
    ) {
        val key = AppSettings.normalizeBoardCode(boardCode) ?: return
        val current = _settings.value.boardLayoutOverrides[key] ?: BoardLayoutOverride()
        val updated = transform(current)?.takeUnless { it.isEmpty }
        val next = _settings.value.boardLayoutOverrides.toMutableMap().apply {
            if (updated == null) remove(key) else put(key, updated)
        }.toMap()
        if (next == _settings.value.boardLayoutOverrides) return
        if (next.isEmpty()) {
            store.remove(KEY_BOARD_LAYOUT_OVERRIDES)
        } else {
            store.putString(KEY_BOARD_LAYOUT_OVERRIDES, BoardLayoutOverridesCodec.encode(next))
        }
        _settings.value = _settings.value.copy(boardLayoutOverrides = next)
    }

    override fun setThumbnailAspectMode(mode: ThumbnailAspectMode) {
        if (_settings.value.thumbnailAspectMode == mode) return
        store.putString(KEY_THUMBNAIL_ASPECT_MODE, mode.name)
        _settings.value = _settings.value.copy(thumbnailAspectMode = mode)
    }

    /** Reads the current card-layout key, migrating legacy Grid/List values once. */
    private fun loadCardLayout(default: CardLayout): CardLayout {
        store.getString(KEY_CARD_LAYOUT)?.let { stored ->
            return enumOrDefault(stored, default)
        }
        return when (store.getString(KEY_LAYOUT_TYPE)?.uppercase(Locale.US)) {
            "GRID" -> CardLayout.CLASSIC
            "LIST" -> CardLayout.LIST
            else -> default
        }
    }

    override fun setFontScale(scale: Float) {
        val sanitized = AppSettings.sanitizeScale(
            scale,
            AppSettings.MIN_FONT_SCALE,
            AppSettings.MAX_FONT_SCALE,
            AppSettings.DEFAULT_FONT_SCALE,
        )
        if (_settings.value.fontSizeScale == sanitized) return
        store.putFloat(KEY_FONT_SCALE, sanitized)
        _settings.value = _settings.value.copy(fontSizeScale = sanitized)
    }

    override fun setAnimationsEnabled(enabled: Boolean) {
        if (_settings.value.animationsEnabled == enabled) return
        store.putBoolean(KEY_ANIMATIONS_ENABLED, enabled)
        _settings.value = _settings.value.copy(animationsEnabled = enabled)
    }

    override fun setAnimationSpeed(speed: Float) {
        val sanitized = AppSettings.sanitizeScale(
            speed,
            AppSettings.MIN_ANIMATION_SPEED,
            AppSettings.MAX_ANIMATION_SPEED,
            AppSettings.DEFAULT_ANIMATION_SPEED,
        )
        if (_settings.value.animationSpeed == sanitized) return
        store.putFloat(KEY_ANIMATION_SPEED, sanitized)
        _settings.value = _settings.value.copy(animationSpeed = sanitized)
    }

    override fun setVideoMutedByDefault(muted: Boolean) {
        if (_settings.value.videoMutedByDefault == muted) return
        store.putBoolean(KEY_VIDEO_MUTED, muted)
        _settings.value = _settings.value.copy(videoMutedByDefault = muted)
    }

    override fun setHighQualityImagePreviews(enabled: Boolean) {
        if (_settings.value.highQualityImagePreviews == enabled) return
        store.putBoolean(KEY_HIGH_QUALITY_IMAGE_PREVIEWS, enabled)
        _settings.value = _settings.value.copy(highQualityImagePreviews = enabled)
    }

    override fun setSyncThreadWithMediaViewer(enabled: Boolean) {
        if (_settings.value.syncThreadWithMediaViewer == enabled) return
        store.putBoolean(KEY_SYNC_THREAD_WITH_MEDIA_VIEWER, enabled)
        _settings.value = _settings.value.copy(syncThreadWithMediaViewer = enabled)
    }

    override fun setShowNsfwToggleOnHome(show: Boolean) {
        if (_settings.value.showNsfwToggleOnHome == show) return
        store.putBoolean(KEY_SHOW_NSFW_TOGGLE, show)
        _settings.value = _settings.value.copy(showNsfwToggleOnHome = show)
    }

    override fun setShowNsfwBoards(show: Boolean) {
        // Always persist the latest toggle state so Remember state restores it on launch,
        // even while an On/Off startup policy is active for this session.
        store.putBoolean(KEY_SHOW_NSFW_BOARDS, show)
        if (_settings.value.showNsfwBoards == show) return
        _settings.value = _settings.value.copy(showNsfwBoards = show)
    }

    override fun setNsfwStartupMode(mode: NsfwStartupMode) {
        if (_settings.value.nsfwStartupMode == mode) return
        store.putString(KEY_NSFW_STARTUP_MODE, mode.name)
        _settings.value = _settings.value.copy(nsfwStartupMode = mode)
    }

    override fun setBlurNsfwMediaPreviews(blur: Boolean) {
        if (_settings.value.blurNsfwMediaPreviews == blur) return
        store.putBoolean(KEY_BLUR_NSFW_MEDIA_PREVIEWS, blur)
        _settings.value = _settings.value.copy(blurNsfwMediaPreviews = blur)
    }

    override fun setBoardCategoriesEnabled(enabled: Boolean) {
        if (_settings.value.boardCategoriesEnabled == enabled) return
        store.putBoolean(KEY_BOARD_CATEGORIES_ENABLED, enabled)
        _settings.value = _settings.value.copy(boardCategoriesEnabled = enabled)
    }

    override fun setCustomBoardCategories(categories: List<BoardCategory>?) {
        val sanitized = categories?.let { BoardCategoryResolver.sanitizeCategories(it) }
        if (_settings.value.customBoardCategories == sanitized) return
        if (sanitized == null) {
            store.remove(KEY_CUSTOM_BOARD_CATEGORIES)
        } else {
            store.putString(KEY_CUSTOM_BOARD_CATEGORIES, BoardCategoryCodec.encode(sanitized))
        }
        _settings.value = _settings.value.copy(customBoardCategories = sanitized)
    }

    override fun setBoardVisible(boardCode: String, visible: Boolean) {
        val code = boardCode.trim().trim('/').lowercase(Locale.US)
        if (code.isEmpty()) return
        val current = _settings.value.hiddenBoardCodes
        val next = if (visible) current - code else current + code
        setHiddenBoardCodes(next)
    }

    override fun setHiddenBoardCodes(boardCodes: Set<String>) {
        val sanitized = AppSettings.sanitizeBoardCodes(boardCodes)
        if (_settings.value.hiddenBoardCodes == sanitized) return
        store.putStringSet(KEY_HIDDEN_BOARDS, sanitized)
        _settings.value = _settings.value.copy(hiddenBoardCodes = sanitized)
    }

    override fun setPinnedBoardCodes(boardCodes: Set<String>) {
        val sanitized = AppSettings.sanitizeBoardCodes(boardCodes)
        if (_settings.value.pinnedBoardCodes == sanitized) return
        store.putStringSet(KEY_PINNED_BOARDS, sanitized)
        _settings.value = _settings.value.copy(pinnedBoardCodes = sanitized)
    }

    override fun setBoardPinned(boardCode: String, pinned: Boolean) {
        val code = boardCode.trim().trim('/').lowercase(Locale.US)
        if (code.isEmpty()) return
        val current = _settings.value.pinnedBoardCodes
        val next = if (pinned) current + code else current - code
        setPinnedBoardCodes(next)
    }

    override fun setDownloadSubfolder(subfolder: String) {
        val sanitized = sanitizeStoredSubfolder(subfolder)
        if (_settings.value.downloadSubfolder == sanitized) return
        store.putString(KEY_DOWNLOAD_SUBFOLDER, sanitized)
        _settings.value = _settings.value.copy(downloadSubfolder = sanitized)
    }

    override fun setDownloadTreeUri(treeUri: String?) {
        val sanitized = treeUri?.trim()?.takeIf { it.isNotEmpty() }
        if (_settings.value.downloadTreeUri == sanitized) return
        if (sanitized == null) {
            store.remove(KEY_DOWNLOAD_TREE_URI)
        } else {
            store.putString(KEY_DOWNLOAD_TREE_URI, sanitized)
        }
        _settings.value = _settings.value.copy(downloadTreeUri = sanitized)
    }

    override fun setCatalogSort(sort: CatalogSortMode, descending: Boolean) {
        val current = _settings.value
        if (current.catalogSort == sort && current.catalogSortDescending == descending) return
        store.putString(KEY_CATALOG_SORT, sort.name)
        store.putBoolean(KEY_CATALOG_SORT_DESC, descending)
        _settings.value = current.copy(
            catalogSort = sort,
            catalogSortDescending = descending,
        )
    }

    override fun setThreadPostSort(sort: ThreadPostSort, descending: Boolean) {
        val current = _settings.value
        if (current.threadPostSort == sort && current.threadPostSortDescending == descending) return
        store.putString(KEY_THREAD_POST_SORT, sort.name)
        store.putBoolean(KEY_THREAD_POST_SORT_DESC, descending)
        _settings.value = current.copy(
            threadPostSort = sort,
            threadPostSortDescending = descending,
        )
    }

    override fun setThreadControlsPlacement(placement: ThreadControlsPlacement) {
        if (_settings.value.threadControlsPlacement == placement) return
        store.putString(KEY_THREAD_CONTROLS_PLACEMENT, placement.name)
        _settings.value = _settings.value.copy(threadControlsPlacement = placement)
    }

    override fun setThreadAutoRefreshEnabled(enabled: Boolean) {
        if (_settings.value.threadAutoRefreshEnabled == enabled) return
        store.putBoolean(KEY_THREAD_AUTO_REFRESH_ENABLED, enabled)
        _settings.value = _settings.value.copy(threadAutoRefreshEnabled = enabled)
    }

    override fun setThreadAutoRefreshInterval(seconds: Int) {
        val sanitized = seconds.coerceIn(
            AppSettings.MIN_THREAD_AUTO_REFRESH_INTERVAL_SECONDS,
            AppSettings.MAX_THREAD_AUTO_REFRESH_INTERVAL_SECONDS,
        )
        if (_settings.value.threadAutoRefreshIntervalSeconds == sanitized) return
        store.putInt(KEY_THREAD_AUTO_REFRESH_INTERVAL, sanitized)
        _settings.value = _settings.value.copy(threadAutoRefreshIntervalSeconds = sanitized)
    }

    override fun setDebugBoardEnabled(enabled: Boolean) {
        if (_settings.value.debugBoardEnabled == enabled) return
        store.putBoolean(KEY_DEBUG_BOARD, enabled)
        _settings.value = _settings.value.copy(debugBoardEnabled = enabled)
    }

    override fun setStartupScreen(screen: StartupScreen) {
        if (_settings.value.startupScreen == screen) return
        store.putString(KEY_STARTUP_SCREEN, screen.name)
        store.remove(KEY_REMEMBER_LAST_SCREEN)
        _settings.value = _settings.value.copy(startupScreen = screen)
    }

    private fun loadStartupScreen(default: StartupScreen): StartupScreen {
        val stored = store.getString(KEY_STARTUP_SCREEN)
        if (!stored.isNullOrBlank()) {
            return when (stored) {
                "ALL_BOARDS" -> StartupScreen.BOARDS
                "FAVORITES" -> StartupScreen.PINNED
                else -> StartupScreen.entries.firstOrNull { it.name == stored } ?: default
            }
        }
        return if (store.getBoolean(KEY_REMEMBER_LAST_SCREEN, false)) {
            StartupScreen.LAST_PAGE
        } else {
            default
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T {
        if (name.isNullOrBlank()) return default
        return enumValues<T>().firstOrNull { it.name == name } ?: default
    }

    companion object {
        const val PREFERENCES_NAME = "channeler_settings"

        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_THEME_PALETTE = "theme_palette"
        private const val KEY_UI_SCALE = "ui_scale"
        private const val KEY_CARD_LAYOUT = "card_layout"
        private const val KEY_REPLY_LAYOUT = "reply_layout"
        private const val KEY_BOARD_LAYOUT_OVERRIDES = "board_layout_overrides"
        private const val KEY_THUMBNAIL_ASPECT_MODE = "thumbnail_aspect_mode"

        /** Legacy key retained so existing Grid/List preferences migrate to CardLayout. */
        private const val KEY_LAYOUT_TYPE = "layout_type"
        private const val KEY_FONT_SCALE = "font_scale"
        private const val KEY_ANIMATIONS_ENABLED = "animations_enabled"
        private const val KEY_ANIMATION_SPEED = "animation_speed"
        private const val KEY_VIDEO_MUTED = "video_muted_by_default"
        private const val KEY_HIGH_QUALITY_IMAGE_PREVIEWS = "high_quality_image_previews"
        private const val KEY_SYNC_THREAD_WITH_MEDIA_VIEWER = "sync_thread_with_media_viewer"
        private const val KEY_SHOW_NSFW_TOGGLE = "show_nsfw_toggle_on_home"
        private const val KEY_SHOW_NSFW_BOARDS = "show_nsfw_boards"
        private const val KEY_NSFW_STARTUP_MODE = "nsfw_startup_mode"
        private const val KEY_BLUR_NSFW_MEDIA_PREVIEWS = "blur_nsfw_media_previews"
        private const val KEY_BOARD_CATEGORIES_ENABLED = "board_categories_enabled"
        private const val KEY_CUSTOM_BOARD_CATEGORIES = "custom_board_categories"
        private const val KEY_HIDDEN_BOARDS = "hidden_board_codes"
        private const val KEY_PINNED_BOARDS = "pinned_board_codes"
        private const val KEY_DOWNLOAD_SUBFOLDER = "download_subfolder"
        private const val KEY_DOWNLOAD_TREE_URI = "download_tree_uri"
        private const val KEY_CATALOG_SORT = "catalog_sort"
        private const val KEY_CATALOG_SORT_DESC = "catalog_sort_descending"
        private const val KEY_THREAD_POST_SORT = "thread_post_sort"
        private const val KEY_THREAD_POST_SORT_DESC = "thread_post_sort_descending"
        private const val KEY_THREAD_CONTROLS_PLACEMENT = "thread_controls_placement"
        private const val KEY_THREAD_AUTO_REFRESH_ENABLED = "thread_auto_refresh_enabled"
        private const val KEY_THREAD_AUTO_REFRESH_INTERVAL = "thread_auto_refresh_interval_seconds"
        private const val KEY_DEBUG_BOARD = "debug_board_enabled"
        private const val KEY_REMEMBER_LAST_SCREEN = "remember_last_screen"
        private const val KEY_STARTUP_SCREEN = "home_startup_screen"

        /** Production factory reading/writing the app's SharedPreferences file. */
        fun create(context: Context): SharedPreferencesAppSettingsRepository =
            SharedPreferencesAppSettingsRepository(
                SharedPreferencesKeyValueStore(
                    context.applicationContext.getSharedPreferences(
                        PREFERENCES_NAME,
                        Context.MODE_PRIVATE,
                    ),
                ),
            )
    }
}
