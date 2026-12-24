package com.dmonlab.channeler.data.settings

import java.util.Locale

/** App-wide theme mode (independent of the selected palette). */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

/** Colour mode: dynamic wallpaper colours (default) or the standard M3E palette. */
enum class ThemePalette {
    /** Standard Material 3 Expressive light/dark scheme (no wallpaper colours). */
    MULTICOLOR,

    /** Direct OS/wallpaper color roles on Android 12+ (default; template fallback below 12). */
    DYNAMIC,
}

/** Remembered board-catalog sort key. */
enum class CatalogSortMode {
    BUMP,
    LAST_REPLY,
    CREATED,
    REPLIES,
    IMAGES,
}

/** Remembered sort key for posts inside a thread. */
enum class ThreadPostSort {
    POST_ID,
    TIME,
}

/** Screen/tab shown when the app opens. */
enum class StartupScreen {
    BOARDS,
    PINNED,
    LAST_PAGE,
}

/** Where thread actions (watch, archive, sort) are placed on the thread screen. */
enum class ThreadControlsPlacement {
    /** Watch, archive, refresh and sort live in the bottom overflow menu. */
    OVERFLOW,

    /** Watch, archive and sort sit above the first post; refresh is the bottom button. */
    TOP,
}

/** How the 18+ NSFW boards toggle is initialised each time the app launches. */
enum class NsfwStartupMode {
    /** Turns the NSFW toggle on at launch. */
    ON,

    /** Turns the NSFW toggle off at launch. */
    OFF,

    /** Restores the NSFW toggle to its last on/off state. */
    REMEMBER,
}

/** Card presentation style for browse surfaces (catalog, archives, watcher). */
enum class CardLayout {
    /** Balanced multi-column cards with artwork, subject and excerpt. */
    CLASSIC,

    /** Denser multi-column cards with smaller thumbnails and fewer text lines. */
    COMPACT,

    /** Artwork-forward single-column cards (two columns on wide windows). */
    GALLERY,

    /** Single-column horizontal rows with thumbnail or board monogram beside text. */
    LIST,
}

/** How attachment thumbnails in threads choose their aspect ratio. */
enum class ThumbnailAspectMode {
    /** Clamp to a compact card and crop overflow (legacy behavior). */
    CROPPED,

    /** Use the attachment's true aspect ratio when it is between 2:5 and 5:2. */
    FULL_ASPECT,
}

/** Presentation style for replies inside a thread. */
enum class ReplyLayout {
    /** Standard cards (default). */
    CARDS,

    /** Denser cards with tighter spacing and smaller media previews. */
    COMPACT,

    /** Divider-separated replies without individual card containers. */
    FLAT,

    /** Flat, dense, text-first replies with icon-sized media previews. */
    MINIMAL,
}

/** Per-board layout overrides; null fields fall back to the app-wide defaults. */
data class BoardLayoutOverride(
    val cardLayout: CardLayout? = null,
    val replyLayout: ReplyLayout? = null,
) {
    val isEmpty: Boolean get() = cardLayout == null && replyLayout == null
}

/**
 * Persisted user preferences for Channeler.
 *
 * Every value has a safe default and is passed through [sanitize] before it is used, so
 * a corrupted or hand-edited preference file can never put the UI into an unusable
 * state (for example a 0x font scale or an empty download subfolder).
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: ThemePalette = ThemePalette.DYNAMIC,
    val uiScale: Float = DEFAULT_UI_SCALE,
    val cardLayout: CardLayout = CardLayout.CLASSIC,
    val replyLayout: ReplyLayout = ReplyLayout.CARDS,
    val boardLayoutOverrides: Map<String, BoardLayoutOverride> = emptyMap(),
    val thumbnailAspectMode: ThumbnailAspectMode = ThumbnailAspectMode.CROPPED,
    val fontSizeScale: Float = DEFAULT_FONT_SCALE,
    val animationsEnabled: Boolean = true,
    val animationSpeed: Float = DEFAULT_ANIMATION_SPEED,
    val videoMutedByDefault: Boolean = true,
    val highQualityImagePreviews: Boolean = false,
    val syncThreadWithMediaViewer: Boolean = true,
    val showNsfwToggleOnHome: Boolean = true,
    val showNsfwBoards: Boolean = true,
    val nsfwStartupMode: NsfwStartupMode = NsfwStartupMode.REMEMBER,
    val blurNsfwMediaPreviews: Boolean = true,
    val boardCategoriesEnabled: Boolean = true,
    val customBoardCategories: List<BoardCategory>? = null,
    val hiddenBoardCodes: Set<String> = emptySet(),
    val pinnedBoardCodes: Set<String> = DEFAULT_PINNED_BOARD_CODES,
    val downloadSubfolder: String = DEFAULT_DOWNLOAD_SUBFOLDER,
    val downloadTreeUri: String? = null,
    val catalogSort: CatalogSortMode = CatalogSortMode.BUMP,
    val catalogSortDescending: Boolean = true,
    val threadPostSort: ThreadPostSort = ThreadPostSort.POST_ID,
    val threadPostSortDescending: Boolean = false,
    val threadControlsPlacement: ThreadControlsPlacement = ThreadControlsPlacement.OVERFLOW,
    val threadAutoRefreshEnabled: Boolean = false,
    val threadAutoRefreshIntervalSeconds: Int = DEFAULT_THREAD_AUTO_REFRESH_INTERVAL_SECONDS,
    val debugBoardEnabled: Boolean = false,
    val startupScreen: StartupScreen = StartupScreen.PINNED,
) {
    /** Legacy boolean view retained for older callers; true means Last page. */
    val rememberLastScreen: Boolean get() = startupScreen == StartupScreen.LAST_PAGE
    /** Subfolder that is actually used for downloads (falls back to `4Chan` when blank). */
    val effectiveDownloadSubfolder: String get() = sanitizeSubfolder(downloadSubfolder)

    /** True when the user has picked a custom SAF download folder. */
    val hasCustomDownloadFolder: Boolean get() = !downloadTreeUri.isNullOrBlank()

    /** Board-specific catalog card layout, falling back to the global default. */
    fun cardLayoutFor(boardCode: String?): CardLayout {
        val key = normalizeBoardCode(boardCode) ?: return cardLayout
        return boardLayoutOverrides[key]?.cardLayout ?: cardLayout
    }

    /** Board-specific reply layout, falling back to the global default. */
    fun replyLayoutFor(boardCode: String?): ReplyLayout {
        val key = normalizeBoardCode(boardCode) ?: return replyLayout
        return boardLayoutOverrides[key]?.replyLayout ?: replyLayout
    }

    fun hasBoardLayoutOverride(boardCode: String?): Boolean {
        val key = normalizeBoardCode(boardCode) ?: return false
        return boardLayoutOverrides[key]?.isEmpty == false
    }

    fun boardLayoutOverrideFor(boardCode: String?): BoardLayoutOverride {
        val key = normalizeBoardCode(boardCode) ?: return BoardLayoutOverride()
        return boardLayoutOverrides[key] ?: BoardLayoutOverride()
    }

    fun normalized(): AppSettings = sanitize()

    companion object {
        const val DEFAULT_UI_SCALE = 1f
        const val MIN_UI_SCALE = 0.8f
        const val MAX_UI_SCALE = 1.3f
        const val DEFAULT_FONT_SCALE = 1f
        const val MIN_FONT_SCALE = 0.85f
        const val MAX_FONT_SCALE = 1.5f
        const val DEFAULT_ANIMATION_SPEED = 1f
        const val MIN_ANIMATION_SPEED = 0.5f

        /** Curated first-launch pins; a persisted empty set must stay empty. */
        val DEFAULT_PINNED_BOARD_CODES: Set<String> = setOf("g", "vg", "a")
        const val MAX_ANIMATION_SPEED = 2f
        const val DEFAULT_THREAD_AUTO_REFRESH_INTERVAL_SECONDS = 60
        const val MIN_THREAD_AUTO_REFRESH_INTERVAL_SECONDS = 15
        const val MAX_THREAD_AUTO_REFRESH_INTERVAL_SECONDS = 300
        const val DEFAULT_DOWNLOAD_SUBFOLDER = "4Chan"
        const val MAX_SUBFOLDER_LENGTH = 40
        const val MAX_BOARD_CATEGORY_NAME_LENGTH = 32
        const val MAX_BOARD_CATEGORIES = 24
        const val DEFAULT_BOARD_CATEGORY = "Miscellaneous"

        fun sanitizeScale(value: Float, min: Float, max: Float, fallback: Float): Float =
            if (value.isNaN() || value.isInfinite()) fallback else value.coerceIn(min, max)

        /** Strips path separators and characters that are invalid in folder names. */
        fun sanitizeSubfolder(raw: String): String {
            val cleaned = raw.trim()
                .replace(Regex("""[\\/:*?"<>|\u0000-\u001F]"""), "")
                .replace(Regex("_+"), "_")
                .trim('.', ' ')
                .take(MAX_SUBFOLDER_LENGTH)
            return cleaned.ifBlank { DEFAULT_DOWNLOAD_SUBFOLDER }
        }

        /** Normalizes board codes (lowercase, trimmed, slash-free) and drops blanks. */
        fun sanitizeBoardCodes(codes: Set<String>): Set<String> =
            codes.mapNotNull { raw ->
                normalizeBoardCode(raw)
            }.toSet()

        fun normalizeBoardCode(raw: String?): String? =
            raw?.trim()?.trim('/')?.lowercase(Locale.US)?.takeIf { it.isNotEmpty() }
    }
}

/** Applies all range/format guards to persisted settings. */
fun AppSettings.sanitize(): AppSettings = copy(
    boardLayoutOverrides = sanitizeBoardLayoutOverrides(boardLayoutOverrides),
    uiScale = AppSettings.sanitizeScale(
        uiScale,
        AppSettings.MIN_UI_SCALE,
        AppSettings.MAX_UI_SCALE,
        AppSettings.DEFAULT_UI_SCALE,
    ),
    fontSizeScale = AppSettings.sanitizeScale(
        fontSizeScale,
        AppSettings.MIN_FONT_SCALE,
        AppSettings.MAX_FONT_SCALE,
        AppSettings.DEFAULT_FONT_SCALE,
    ),
    animationSpeed = AppSettings.sanitizeScale(
        animationSpeed,
        AppSettings.MIN_ANIMATION_SPEED,
        AppSettings.MAX_ANIMATION_SPEED,
        AppSettings.DEFAULT_ANIMATION_SPEED,
    ),
    hiddenBoardCodes = AppSettings.sanitizeBoardCodes(hiddenBoardCodes),
    pinnedBoardCodes = AppSettings.sanitizeBoardCodes(pinnedBoardCodes),
    customBoardCategories = customBoardCategories?.let {
        BoardCategoryResolver.sanitizeCategories(it)
    },
    downloadSubfolder = sanitizeStoredSubfolder(downloadSubfolder),
    downloadTreeUri = downloadTreeUri?.trim()?.takeIf { it.isNotEmpty() },
    threadAutoRefreshIntervalSeconds = threadAutoRefreshIntervalSeconds.coerceIn(
        AppSettings.MIN_THREAD_AUTO_REFRESH_INTERVAL_SECONDS,
        AppSettings.MAX_THREAD_AUTO_REFRESH_INTERVAL_SECONDS,
    ),
)

/** Normalizes board keys and drops empty override entries. */
internal fun sanitizeBoardLayoutOverrides(
    overrides: Map<String, BoardLayoutOverride>,
): Map<String, BoardLayoutOverride> = overrides.entries.mapNotNull { (rawBoard, override) ->
    val board = AppSettings.normalizeBoardCode(rawBoard) ?: return@mapNotNull null
    val normalized = BoardLayoutOverride(
        cardLayout = override.cardLayout,
        replyLayout = override.replyLayout,
    )
    normalized.takeUnless { it.isEmpty }?.let { board to it }
}.toMap()

/**
 * Keeps the stored subfolder value editable (including temporarily empty text while the
 * user types) while stripping unsafe characters; [AppSettings.effectiveDownloadSubfolder]
 * applies the `4Chan` fallback at use time.
 */
internal fun sanitizeStoredSubfolder(raw: String): String = raw.trim()
    .replace(Regex("""[\\/:*?"<>|\u0000-\u001F]"""), "")
    .take(AppSettings.MAX_SUBFOLDER_LENGTH)
