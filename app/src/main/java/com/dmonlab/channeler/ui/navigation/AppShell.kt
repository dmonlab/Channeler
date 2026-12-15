package com.dmonlab.channeler.ui.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dmonlab.channeler.R
import com.dmonlab.channeler.ui.media.MediaDownloadViewModel
import com.dmonlab.channeler.ui.media.MediaViewerRequest
import com.dmonlab.channeler.ui.media.MediaViewerScreen

/** Width at which the shell switches from a bottom bar to a navigation rail. */
private val MediumWidthBreakpoint = 600.dp

@Composable
fun AppShell(
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val downloadViewModel: MediaDownloadViewModel = viewModel(
        factory = MediaDownloadViewModel.factory(),
    )
    var mediaViewerRequest by remember { mutableStateOf<MediaViewerRequest?>(null) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentTopLevel = TopLevelDestination.entries.firstOrNull { it.route == currentRoute }
    val isTopLevel = currentTopLevel != null
    val boardCode = backStackEntry?.arguments?.getString(AppRoutes.BOARD_CODE_ARG)

    val title = when {
        currentTopLevel != null -> stringResource(currentTopLevel.labelRes)
        currentRoute == AppRoutes.SETTINGS -> stringResource(R.string.settings_title)
        currentRoute == AppRoutes.THREAD_LIST ->
            stringResource(R.string.thread_list_title, boardCode.orEmpty())

        currentRoute == AppRoutes.THREAD_DETAIL -> {
            val threadId = backStackEntry?.arguments?.getLong(AppRoutes.THREAD_ID_ARG) ?: 0L
            stringResource(R.string.thread_detail_title, boardCode.orEmpty(), threadId)
        }

        currentRoute == AppRoutes.ARCHIVED_THREAD -> {
            val threadId = backStackEntry?.arguments?.getLong(AppRoutes.THREAD_ID_ARG) ?: 0L
            stringResource(R.string.archives_thread_title, boardCode.orEmpty(), threadId)
        }

        else -> stringResource(R.string.app_name)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= MediumWidthBreakpoint

        Row(Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                AppNavigationRail(
                    destinations = TopLevelDestination.entries,
                    selectedDestination = currentTopLevel,
                    onDestinationSelected = { destination ->
                        navController.navigateToTopLevel(destination)
                    },
                )
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                topBar = {
                    AppTopBar(
                        title = title,
                        canNavigateBack = currentRoute != null && !isTopLevel,
                        onNavigateBack = { navController.popBackStack() },
                        onOpenSettings = {
                            if (currentRoute != AppRoutes.SETTINGS) {
                                navController.navigate(AppRoutes.SETTINGS) {
                                    launchSingleTop = true
                                }
                            }
                        },
                    )
                },
                bottomBar = {
                    if (!useNavigationRail && isTopLevel) {
                        AppNavigationBar(
                            destinations = TopLevelDestination.entries,
                            selectedDestination = currentTopLevel,
                            onDestinationSelected = { destination ->
                                navController.navigateToTopLevel(destination)
                            },
                        )
                    }
                },
            ) { innerPadding ->
                AppNavHost(
                    navController = navController,
                    downloadViewModel = downloadViewModel,
                    onMediaClick = { request -> mediaViewerRequest = request },
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                )
            }
        }

        // Full-screen viewer overlays the whole window (including the app bars) so it can
        // draw edge-to-edge and drive immersive system bars cleanly. Leaving composition
        // (dismiss) discards the viewer session, resetting video mute to the Settings default.
        mediaViewerRequest?.let { request ->
            MediaViewerScreen(
                request = request,
                downloadViewModel = downloadViewModel,
                onDismiss = { mediaViewerRequest = null },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopBar(
    title: String,
    canNavigateBack: Boolean,
    onNavigateBack: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            if (canNavigateBack) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
            }
        },
        actions = {
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.settings_open),
                )
            }
        },
    )
}

@Composable
private fun AppNavigationBar(
    destinations: List<TopLevelDestination>,
    selectedDestination: TopLevelDestination?,
    onDestinationSelected: (TopLevelDestination) -> Unit,
) {
    NavigationBar {
        destinations.forEach { destination ->
            NavigationBarItem(
                selected = destination == selectedDestination,
                onClick = { onDestinationSelected(destination) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = null,
                    )
                },
                label = { Text(stringResource(destination.labelRes)) },
            )
        }
    }
}

@Composable
private fun AppNavigationRail(
    destinations: List<TopLevelDestination>,
    selectedDestination: TopLevelDestination?,
    onDestinationSelected: (TopLevelDestination) -> Unit,
) {
    NavigationRail(
        modifier = Modifier.fillMaxHeight(),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        destinations.forEach { destination ->
            NavigationRailItem(
                selected = destination == selectedDestination,
                onClick = { onDestinationSelected(destination) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = null,
                    )
                },
                label = { Text(stringResource(destination.labelRes)) },
                alwaysShowLabel = true,
            )
        }
    }
}

private fun NavController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
