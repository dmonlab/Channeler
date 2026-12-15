package com.dmonlab.channeler.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.dmonlab.channeler.ui.archives.ArchivedThreadRoute
import com.dmonlab.channeler.ui.archives.ArchivesRoute
import com.dmonlab.channeler.ui.boards.BoardsRoute
import com.dmonlab.channeler.ui.catalog.CatalogRoute
import com.dmonlab.channeler.ui.filters.FiltersRoute
import com.dmonlab.channeler.ui.media.MediaDownloadViewModel
import com.dmonlab.channeler.ui.media.MediaViewerRequest
import com.dmonlab.channeler.ui.settings.SettingsRoute
import com.dmonlab.channeler.ui.thread.ThreadDetailRoute
import com.dmonlab.channeler.ui.theme.LocalAnimationSettings

@Composable
fun AppNavHost(
    navController: NavHostController,
    downloadViewModel: MediaDownloadViewModel,
    onMediaClick: (MediaViewerRequest) -> Unit,
    modifier: Modifier = Modifier,
) {
    val animationSettings = LocalAnimationSettings.current
    val transitionMillis = animationSettings.durationMillis(220)

    Box(modifier = modifier) {
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.BOARDS.route,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                if (animationSettings.enabled) {
                    fadeIn(animationSpec = tween(transitionMillis))
                } else {
                    EnterTransition.None
                }
            },
            exitTransition = {
                if (animationSettings.enabled) {
                    fadeOut(animationSpec = tween(transitionMillis))
                } else {
                    ExitTransition.None
                }
            },
            popEnterTransition = {
                if (animationSettings.enabled) {
                    fadeIn(animationSpec = tween(transitionMillis))
                } else {
                    EnterTransition.None
                }
            },
            popExitTransition = {
                if (animationSettings.enabled) {
                    fadeOut(animationSpec = tween(transitionMillis))
                } else {
                    ExitTransition.None
                }
            },
        ) {
            composable(TopLevelDestination.BOARDS.route) {
                BoardsRoute(
                    onBoardClick = { boardCode ->
                        navController.navigate(AppRoutes.threadList(boardCode))
                    },
                )
            }
            composable(TopLevelDestination.ARCHIVES.route) {
                ArchivesRoute(
                    onThreadClick = { boardCode, threadId ->
                        navController.navigate(AppRoutes.archivedThread(boardCode, threadId))
                    },
                )
            }
            composable(TopLevelDestination.FILTERS.route) {
                FiltersRoute()
            }
            composable(AppRoutes.SETTINGS) {
                SettingsRoute(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = AppRoutes.THREAD_LIST,
                arguments = listOf(
                    navArgument(AppRoutes.BOARD_CODE_ARG) { type = NavType.StringType },
                ),
            ) { backStackEntry ->
                val boardCode = backStackEntry.arguments
                    ?.getString(AppRoutes.BOARD_CODE_ARG)
                    .orEmpty()
                CatalogRoute(
                    boardCode = boardCode,
                    onThreadClick = { threadId ->
                        navController.navigate(AppRoutes.threadDetail(boardCode, threadId))
                    },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = AppRoutes.THREAD_DETAIL,
                arguments = listOf(
                    navArgument(AppRoutes.BOARD_CODE_ARG) { type = NavType.StringType },
                    navArgument(AppRoutes.THREAD_ID_ARG) { type = NavType.LongType },
                ),
            ) { backStackEntry ->
                val boardCode = backStackEntry.arguments
                    ?.getString(AppRoutes.BOARD_CODE_ARG)
                    .orEmpty()
                val threadId = backStackEntry.arguments
                    ?.getLong(AppRoutes.THREAD_ID_ARG)
                    ?: 0L
                ThreadDetailRoute(
                    boardCode = boardCode,
                    threadId = threadId,
                    downloadViewModel = downloadViewModel,
                    onBack = { navController.popBackStack() },
                    onMediaClick = onMediaClick,
                )
            }
            composable(
                route = AppRoutes.ARCHIVED_THREAD,
                arguments = listOf(
                    navArgument(AppRoutes.BOARD_CODE_ARG) { type = NavType.StringType },
                    navArgument(AppRoutes.THREAD_ID_ARG) { type = NavType.LongType },
                ),
            ) { backStackEntry ->
                val boardCode = backStackEntry.arguments
                    ?.getString(AppRoutes.BOARD_CODE_ARG)
                    .orEmpty()
                val threadId = backStackEntry.arguments
                    ?.getLong(AppRoutes.THREAD_ID_ARG)
                    ?: 0L
                ArchivedThreadRoute(
                    boardCode = boardCode,
                    threadId = threadId,
                    downloadViewModel = downloadViewModel,
                    onBack = { navController.popBackStack() },
                    onMediaClick = onMediaClick,
                )
            }

            // Milestone 4: composable(AppRoutes.COMPOSER) { ComposerScreen(...) }
        }
    }
}
