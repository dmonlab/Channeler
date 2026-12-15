package com.dmonlab.channeler.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.dmonlab.channeler.R

/** Top-level destinations shown in the navigation bar or navigation rail. */
enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    BOARDS(
        route = "boards",
        labelRes = R.string.nav_boards,
        icon = Icons.Filled.Home,
    ),
    ARCHIVES(
        route = "archives",
        labelRes = R.string.nav_archives,
        icon = Icons.Filled.DateRange,
    ),
    FILTERS(
        route = "filters",
        labelRes = R.string.nav_filters,
        icon = Icons.Filled.Settings,
    ),
}

/** Routes that live above the top-level shell (catalog and thread detail screens). */
object AppRoutes {

    const val BOARD_CODE_ARG = "boardCode"
    const val THREAD_ID_ARG = "threadId"
    const val THREAD_LIST = "threads/{$BOARD_CODE_ARG}"
    const val THREAD_DETAIL = "thread/{$BOARD_CODE_ARG}/{$THREAD_ID_ARG}"
    const val ARCHIVED_THREAD = "archive_thread/{$BOARD_CODE_ARG}/{$THREAD_ID_ARG}"
    const val SETTINGS = "settings"

    /** Builds the board catalog route (`/{board}/`). */
    fun threadList(boardCode: String): String = "threads/${android.net.Uri.encode(boardCode)}"

    /** Builds the thread detail route (`/{board}/thread/{threadId}`). */
    fun threadDetail(boardCode: String, threadId: Long): String =
        "thread/${android.net.Uri.encode(boardCode)}/$threadId"

    /** Builds the offline archived thread viewer route. */
    fun archivedThread(boardCode: String, threadId: Long): String =
        "archive_thread/${android.net.Uri.encode(boardCode)}/$threadId"

    // Milestone 4: add a composer route here (for example "composer?boardCode={boardCode}").
}
