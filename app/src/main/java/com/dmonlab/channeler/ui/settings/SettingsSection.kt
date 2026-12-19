package com.dmonlab.channeler.ui.settings

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import com.dmonlab.channeler.R
import com.dmonlab.channeler.ui.theme.CategorySlot

/** Top-level Settings menu entries; each opens its own focused settings page. */
enum class SettingsSection(
    val route: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val icon: ImageVector,
    val slot: CategorySlot,
) {
    APPEARANCE(
        route = "appearance",
        titleRes = R.string.settings_page_appearance,
        subtitleRes = R.string.settings_page_appearance_subtitle,
        icon = Icons.Filled.Star,
        slot = CategorySlot.PLUM,
    ),
    DISPLAY_MOTION(
        route = "display",
        titleRes = R.string.settings_page_display,
        subtitleRes = R.string.settings_page_display_subtitle,
        icon = Icons.AutoMirrored.Filled.List,
        slot = CategorySlot.IRIS,
    ),
    BOARDS_CONTENT(
        route = "boards_content",
        titleRes = R.string.settings_page_boards,
        subtitleRes = R.string.settings_page_boards_subtitle,
        icon = Icons.Filled.Home,
        slot = CategorySlot.MINT,
    ),
    BOARD_TAGS(
        route = "board_tags",
        titleRes = R.string.settings_page_tags,
        subtitleRes = R.string.settings_page_tags_subtitle,
        icon = Icons.Filled.Edit,
        slot = CategorySlot.GOLD,
    ),
    MEDIA_POSTING(
        route = "media_posting",
        titleRes = R.string.settings_page_media,
        subtitleRes = R.string.settings_page_media_subtitle,
        icon = Icons.Filled.PlayArrow,
        slot = CategorySlot.CORAL,
    ),
    DOWNLOADS_ARCHIVES(
        route = "downloads",
        titleRes = R.string.settings_page_downloads,
        subtitleRes = R.string.settings_page_downloads_subtitle,
        icon = Icons.Filled.DateRange,
        slot = CategorySlot.GOLD,
    ),
    THREAD_WATCHER(
        route = "watcher",
        titleRes = R.string.settings_page_watcher,
        subtitleRes = R.string.settings_page_watcher_subtitle,
        icon = Icons.Filled.Email,
        slot = CategorySlot.MINT,
    ),
    DEVELOPER(
        route = "developer",
        titleRes = R.string.settings_page_developer,
        subtitleRes = R.string.settings_page_developer_subtitle,
        icon = Icons.Filled.Refresh,
        slot = CategorySlot.MOONSTONE,
    ),
    ABOUT(
        route = "about",
        titleRes = R.string.settings_page_about,
        subtitleRes = R.string.settings_page_about_subtitle,
        icon = Icons.Filled.Settings,
        slot = CategorySlot.MOONSTONE,
    ),
    ;

    companion object {
        fun fromRoute(route: String?): SettingsSection? =
            entries.firstOrNull { it.route == route }
    }
}
