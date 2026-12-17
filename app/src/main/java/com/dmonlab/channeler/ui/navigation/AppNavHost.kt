package com.dmonlab.channeler.ui.navigation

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
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs

@Composable
fun AppNavHost(
    navController: NavHostController,
    downloadViewModel: MediaDownloadViewModel,
    onMediaClick: (MediaViewerRequest) -> Unit,
    modifier: Modifier = Modifier,
) {
    val motionSpecs = LocalMotionSpecs.current

    Box(modifier = modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = AppRoutes.BOARDS,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                NavigationTransitions.enter(
                    initialRoute = initialState.destination.route,
                    targetRoute = targetState.destination.route,
                    motionSpecs = motionSpecs,
                )
            },
            exitTransition = {
                NavigationTransitions.exit(
                    initialRoute = initialState.destination.route,
                    targetRoute = targetState.destination.route,
                    motionSpecs = motionSpecs,
                )
            },
            popEnterTransition = {
                NavigationTransitions.enter(
                    initialRoute = initialState.destination.route,
                    targetRoute = targetState.destination.route,
                    motionSpecs = motionSpecs,
                )
            },
            popExitTransition = {
                NavigationTransitions.exit(
                    initialRoute = initialState.destination.route,
                    targetRoute = targetState.destination.route,
                    motionSpecs = motionSpecs,
                )
            },
        ) {
            composable(AppRoutes.BOARDS) {
                RouteSurface {
                    BoardsRoute(
                        onBoardClick = { boardCode ->
                            navController.navigate(AppRoutes.threadList(boardCode))
                        },
                        onOpenArchives = {
                            navController.navigate(AppRoutes.ARCHIVES) {
                                launchSingleTop = true
                            }
                        },
                        onOpenSettings = {
                            navController.navigate(AppRoutes.SETTINGS) {
                                launchSingleTop = true
                            }
                        },
                    )
                }
            }
            composable(AppRoutes.ARCHIVES) {
                RouteSurface {
                    ArchivesRoute(
                        onThreadClick = { boardCode, threadId ->
                            navController.navigate(AppRoutes.archivedThread(boardCode, threadId))
                        },
                    )
                }
            }
            composable(AppRoutes.FILTERS) {
                RouteSurface {
                    FiltersRoute()
                }
            }
            composable(AppRoutes.SETTINGS) {
                RouteSurface {
                    SettingsRoute(
                        onBack = { navController.popBackStack() },
                        onOpenFilters = {
                            navController.navigate(AppRoutes.FILTERS) {
                                launchSingleTop = true
                            }
                        },
                    )
                }
            }
            composable(
                route = AppRoutes.THREAD_LIST,
                arguments = listOf(
                    navArgument(AppRoutes.BOARD_CODE_ARG) { type = NavType.StringType },
                ),
            ) { backStackEntry ->
                RouteSurface {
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
            }
            composable(
                route = AppRoutes.THREAD_DETAIL,
                arguments = listOf(
                    navArgument(AppRoutes.BOARD_CODE_ARG) { type = NavType.StringType },
                    navArgument(AppRoutes.THREAD_ID_ARG) { type = NavType.LongType },
                ),
            ) { backStackEntry ->
                RouteSurface {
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
            }
            composable(
                route = AppRoutes.ARCHIVED_THREAD,
                arguments = listOf(
                    navArgument(AppRoutes.BOARD_CODE_ARG) { type = NavType.StringType },
                    navArgument(AppRoutes.THREAD_ID_ARG) { type = NavType.LongType },
                ),
            ) { backStackEntry ->
                RouteSurface {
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
            }

            // Milestone 4: composable(AppRoutes.COMPOSER) { ComposerScreen(...) }
        }
    }
}

@Composable
private fun RouteSurface(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        content()
    }
}
