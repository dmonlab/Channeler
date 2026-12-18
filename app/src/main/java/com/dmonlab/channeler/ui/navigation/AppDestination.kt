package com.dmonlab.channeler.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.dmonlab.channeler.R

/** Four primary bottom-navigation destinations. */
enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    BOARDS(
        route = AppRoutes.BOARDS,
        labelRes = R.string.nav_boards,
        icon = Icons.Filled.Home,
    ),
    ARCHIVES(
        route = AppRoutes.ARCHIVES,
        labelRes = R.string.nav_archives,
        icon = Icons.Filled.DateRange,
    ),
    FILTERS(
        route = AppRoutes.FILTERS,
        labelRes = R.string.nav_filters,
        icon = Icons.AutoMirrored.Filled.List,
    ),
    SETTINGS(
        route = AppRoutes.SETTINGS,
        labelRes = R.string.settings_title,
        icon = Icons.Filled.Settings,
    ),
}

/** Routes used by the shell and pushed detail screens. */
object AppRoutes {

    const val BOARDS = "boards"
    const val ARCHIVES = "archives"
    const val FILTERS = "filters"
    const val SETTINGS = "settings"
    const val GALLERY = "design_gallery"

    const val SETTINGS_SECTION_ARG = "section"
    const val SETTINGS_SECTION = "settings/{$SETTINGS_SECTION_ARG}"

    fun settingsSection(sectionRoute: String): String = "settings/$sectionRoute"

    const val BOARD_CODE_ARG = "boardCode"
    const val THREAD_ID_ARG = "threadId"
    const val POST_ID_ARG = "postId"
    const val THREAD_LIST = "threads/{$BOARD_CODE_ARG}"
    const val THREAD_DETAIL = "thread/{$BOARD_CODE_ARG}/{$THREAD_ID_ARG}?$POST_ID_ARG={$POST_ID_ARG}"
    const val ARCHIVED_THREAD = "archive_thread/{$BOARD_CODE_ARG}/{$THREAD_ID_ARG}"

    fun threadList(boardCode: String): String = "threads/${encodeBoardCode(boardCode)}"

    fun threadDetail(boardCode: String, threadId: Long): String =
        "thread/${encodeBoardCode(boardCode)}/$threadId"

    fun threadDetailAtPost(boardCode: String, threadId: Long, postId: Long): String =
        "${threadDetail(boardCode, threadId)}?$POST_ID_ARG=$postId"

    fun archivedThread(boardCode: String, threadId: Long): String =
        "archive_thread/${encodeBoardCode(boardCode)}/$threadId"

    private fun encodeBoardCode(boardCode: String): String =
        java.net.URLEncoder.encode(boardCode, "UTF-8").replace("+", "%20")

    fun isCompactFadeRoute(route: String?): Boolean = route == ARCHIVES || route == SETTINGS

    fun navigationFadeMillis(route: String?): Int = if (isCompactFadeRoute(route)) {
        com.dmonlab.channeler.ui.theme.ExpressiveMotionTokens.SHORT_MILLIS
    } else {
        com.dmonlab.channeler.ui.theme.ExpressiveMotionTokens.FADE_MILLIS
    }

    fun navigationTransitionMillis(initialRoute: String?, targetRoute: String?): Int =
        minOf(navigationFadeMillis(initialRoute), navigationFadeMillis(targetRoute))

    fun isTopLevel(route: String?): Boolean =
        TopLevelDestination.entries.any { it.route == route }
}
