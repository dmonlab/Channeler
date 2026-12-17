package com.dmonlab.channeler.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.ui.graphics.vector.ImageVector
import com.dmonlab.channeler.R

/**
 * Root destination shown by the app shell.
 *
 * Archives, Filters and Settings are pushed screens opened from the Boards header or the
 * Settings screen, so there are no bottom-navigation tabs or navigation-rail items.
 */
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
}

/** Routes used by the shell and pushed detail screens. */
object AppRoutes {

    const val BOARDS = "boards"
    const val ARCHIVES = "archives"
    const val FILTERS = "filters"
    const val SETTINGS = "settings"

    const val BOARD_CODE_ARG = "boardCode"
    const val THREAD_ID_ARG = "threadId"
    const val POST_ID_ARG = "postId"
    const val THREAD_LIST = "threads/{$BOARD_CODE_ARG}"
    const val THREAD_DETAIL = "thread/{$BOARD_CODE_ARG}/{$THREAD_ID_ARG}?$POST_ID_ARG={$POST_ID_ARG}"
    const val ARCHIVED_THREAD = "archive_thread/{$BOARD_CODE_ARG}/{$THREAD_ID_ARG}"

    /** Builds the board catalog route (`/{board}/`). */
    fun threadList(boardCode: String): String = "threads/${encodeBoardCode(boardCode)}"

    /** Builds the thread detail route (`/{board}/thread/{threadId}`). */
    fun threadDetail(boardCode: String, threadId: Long): String =
        "thread/${encodeBoardCode(boardCode)}/$threadId"

    /** Thread detail with an optional post target (notification, inbox, or post jump). */
    fun threadDetailAtPost(boardCode: String, threadId: Long, postId: Long): String =
        "${threadDetail(boardCode, threadId)}?$POST_ID_ARG=$postId"

    /** Builds the offline archived thread viewer route. */
    fun archivedThread(boardCode: String, threadId: Long): String =
        "archive_thread/${encodeBoardCode(boardCode)}/$threadId"

    private fun encodeBoardCode(boardCode: String): String =
        java.net.URLEncoder.encode(boardCode, "UTF-8").replace("+", "%20")

    fun isCompactFadeRoute(route: String?): Boolean = route == ARCHIVES || route == SETTINGS

    /**
     * Shorter navigation fade for dense pushed screens (Archives/Settings) to keep entry
     * transitions smooth while still scaling with the user's animation speed setting.
     */
    fun navigationFadeMillis(route: String?): Int = if (isCompactFadeRoute(route)) {
        com.dmonlab.channeler.ui.theme.ExpressiveMotionTokens.SHORT_MILLIS
    } else {
        com.dmonlab.channeler.ui.theme.ExpressiveMotionTokens.FADE_MILLIS
    }

    fun navigationTransitionMillis(initialRoute: String?, targetRoute: String?): Int =
        minOf(navigationFadeMillis(initialRoute), navigationFadeMillis(targetRoute))

    // Milestone 4: add a composer route here (for example "composer?boardCode={boardCode}").
}
