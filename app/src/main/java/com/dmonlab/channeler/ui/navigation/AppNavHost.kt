package com.dmonlab.channeler.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.dmonlab.channeler.ui.archives.ArchivedThreadRoute
import com.dmonlab.channeler.ui.watch.ArchiveHubRoute
import com.dmonlab.channeler.ui.boards.BoardsRoute
import com.dmonlab.channeler.ui.catalog.CatalogRoute
import com.dmonlab.channeler.ui.components.ComponentGalleryScreen
import com.dmonlab.channeler.ui.filters.FiltersRoute
import com.dmonlab.channeler.ui.media.MediaDownloadViewModel
import com.dmonlab.channeler.ui.media.MediaViewerRequest
import com.dmonlab.channeler.ui.settings.SettingsRoute
import com.dmonlab.channeler.ui.settings.SettingsSection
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
    val layoutDirection = LocalLayoutDirection.current

    Box(modifier = modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = AppRoutes.BOARDS,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                NavigationTransitions.enter(
                    direction = NavigationTransitions.direction(
                        initialRoute = initialState.destination.route,
                        targetRoute = targetState.destination.route,
                        layoutDirection = layoutDirection,
                    ),
                    motionSpecs = motionSpecs,
                )
            },
            exitTransition = {
                NavigationTransitions.exit(
                    direction = NavigationTransitions.direction(
                        initialRoute = initialState.destination.route,
                        targetRoute = targetState.destination.route,
                        layoutDirection = layoutDirection,
                    ),
                    motionSpecs = motionSpecs,
                )
            },
            popEnterTransition = {
                NavigationTransitions.popEnter(
                    initialRoute = initialState.destination.route,
                    targetRoute = targetState.destination.route,
                    layoutDirection = layoutDirection,
                    motionSpecs = motionSpecs,
                )
            },
            popExitTransition = {
                NavigationTransitions.popExit(
                    initialRoute = initialState.destination.route,
                    targetRoute = targetState.destination.route,
                    layoutDirection = layoutDirection,
                    motionSpecs = motionSpecs,
                )
            },
            predictivePopEnterTransition = {
                NavigationTransitions.popEnter(
                    initialRoute = initialState.destination.route,
                    targetRoute = targetState.destination.route,
                    layoutDirection = layoutDirection,
                    motionSpecs = motionSpecs,
                )
            },
            predictivePopExitTransition = {
                NavigationTransitions.popExit(
                    initialRoute = initialState.destination.route,
                    targetRoute = targetState.destination.route,
                    layoutDirection = layoutDirection,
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
                    )
                }
            }
            composable(AppRoutes.ARCHIVES) {
                RouteSurface {
                    ArchiveHubRoute(
                        onThreadClick = { boardCode, threadId ->
                            navController.navigate(AppRoutes.threadDetail(boardCode, threadId))
                        },
                        onOpenArchivedThread = { boardCode, threadId ->
                            navController.navigate(AppRoutes.archivedThread(boardCode, threadId))
                        },
                        onOpenLivePost = { boardCode, threadId, postId ->
                            navController.navigate(
                                AppRoutes.threadDetailAtPost(boardCode, threadId, postId),
                            )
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
                        onOpenSection = { section ->
                            navController.navigate(AppRoutes.settingsSection(section.route)) {
                                launchSingleTop = true
                            }
                        },
                        onOpenFilters = {
                            navController.navigate(AppRoutes.FILTERS) {
                                launchSingleTop = true
                            }
                        },
                        onOpenGallery = {
                            navController.navigate(AppRoutes.GALLERY) {
                                launchSingleTop = true
                            }
                        },
                    )
                }
            }
            composable(
                route = AppRoutes.SETTINGS_SECTION,
                arguments = listOf(
                    navArgument(AppRoutes.SETTINGS_SECTION_ARG) { type = NavType.StringType },
                ),
            ) { backStackEntry ->
                RouteSurface {
                    val section = SettingsSection.fromRoute(
                        backStackEntry.arguments?.getString(AppRoutes.SETTINGS_SECTION_ARG),
                    )
                    SettingsRoute(
                        section = section,
                        onOpenFilters = {
                            navController.navigate(AppRoutes.FILTERS) {
                                launchSingleTop = true
                            }
                        },
                        onOpenGallery = {
                            navController.navigate(AppRoutes.GALLERY) {
                                launchSingleTop = true
                            }
                        },
                    )
                }
            }
            composable(AppRoutes.GALLERY) {
                RouteSurface {
                    ComponentGalleryScreen()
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
                        onOpenPost = { code, id, postId ->
                            navController.navigate(AppRoutes.threadDetailAtPost(code, id, postId))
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
                    navArgument(AppRoutes.POST_ID_ARG) {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                ),
            ) { backStackEntry ->
                RouteSurface {
                    val boardCode = backStackEntry.arguments
                        ?.getString(AppRoutes.BOARD_CODE_ARG)
                        .orEmpty()
                    val threadId = backStackEntry.arguments
                        ?.getLong(AppRoutes.THREAD_ID_ARG)
                        ?: 0L
                    val targetPostId = backStackEntry.arguments
                        ?.getLong(AppRoutes.POST_ID_ARG)
                        ?.takeIf { it > 0L }
                    ThreadDetailRoute(
                        boardCode = boardCode,
                        threadId = threadId,
                        initialTargetPostId = targetPostId,
                        onOpenPost = { code, id, postId ->
                            navController.navigate(AppRoutes.threadDetailAtPost(code, id, postId))
                        },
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
    // Opaque surface so shared-axis slides and predictive back previews never show through.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        content()
    }
}
