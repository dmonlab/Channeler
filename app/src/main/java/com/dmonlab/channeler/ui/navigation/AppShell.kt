package com.dmonlab.channeler.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.FrostedSurface
import com.dmonlab.channeler.ui.theme.LocalHazeState
import com.dmonlab.channeler.ui.theme.LocalReadingHistory
import com.dmonlab.channeler.ui.theme.platformBlur
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze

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
    // Shared backdrop-blur source: the shell bars sample the scrolling content captured
    // here so the translucent top/bottom chrome reads as frosted glass (Android 12+).
    val hazeState = remember { HazeState() }
    val readingHistory = LocalReadingHistory.current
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
        // The rail handles the start-side inset itself, so only the end-side and vertical
        // insets need to flow into the content area when it is visible.
        val contentWindowInsets = if (useNavigationRail) {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
        } else {
            WindowInsets.safeDrawing
        }

        val topBarWindowInsets = if (useNavigationRail) {
            WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.End,
            )
        } else {
            WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
            )
        }

        // While the full-screen media viewer is open, blur the entire shell content
        // behind it so its translucent backdrop reads as genuine frosted glass rather
        // than a plain dark scrim. Below Android 12 this is a no-op (crisp fallback).
        val shellBlurModifier = if (mediaViewerRequest != null) {
            Modifier.platformBlur()
        } else {
            Modifier
        }

        Box(modifier = shellBlurModifier.fillMaxSize()) {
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
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentWindowInsets = contentWindowInsets,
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
                            windowInsets = topBarWindowInsets,
                            hazeState = hazeState,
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
                                hazeState = hazeState,
                            )
                        }
                    },
                ) { innerPadding ->
                    val layoutDirection = LocalLayoutDirection.current
                    val chromeInsets = ShellChromeInsets(
                        top = innerPadding.calculateTopPadding(),
                        bottom = innerPadding.calculateBottomPadding(),
                        start = innerPadding.calculateStartPadding(layoutDirection),
                        end = innerPadding.calculateEndPadding(layoutDirection),
                    )
                    CompositionLocalProvider(
                        LocalShellChromeInsets provides chromeInsets,
                        LocalHazeState provides hazeState,
                    ) {
                        AppNavHost(
                            navController = navController,
                            downloadViewModel = downloadViewModel,
                            onMediaClick = { request -> mediaViewerRequest = request },
                            modifier = Modifier
                                .fillMaxSize()
                                .haze(
                                    state = hazeState,
                                    style = HazeDefaults.style(
                                        backgroundColor = MaterialTheme.colorScheme.surface,
                                    ),
                                )
                                .padding(start = chromeInsets.start, end = chromeInsets.end),
                        )
                    }
                }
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
                onMediaViewed = { item ->
                    readingHistory?.markMediaViewed(item.boardCode, item.attachment.tim)
                },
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
    windowInsets: WindowInsets,
    hazeState: HazeState,
) {
    val titleContent: @Composable () -> Unit = {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    val navigationIcon: @Composable () -> Unit = {
        if (canNavigateBack) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                )
            }
        }
    }
    val actions: @Composable RowScope.() -> Unit = {
        FilledTonalIconButton(
            onClick = onOpenSettings,
            shape = ExpressiveShapes.pill,
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = stringResource(R.string.settings_open),
            )
        }
    }

    FrostedSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RectangleShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        solidContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
        hazeState = hazeState,
    ) {
        if (canNavigateBack) {
            TopAppBar(
                title = titleContent,
                navigationIcon = navigationIcon,
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                windowInsets = windowInsets,
            )
        } else {
            CenterAlignedTopAppBar(
                title = titleContent,
                actions = actions,
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                windowInsets = windowInsets,
            )
        }
    }
}

@Composable
private fun AppNavigationBar(
    destinations: List<TopLevelDestination>,
    selectedDestination: TopLevelDestination?,
    onDestinationSelected: (TopLevelDestination) -> Unit,
    hazeState: HazeState,
) {
    FrostedSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RectangleShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        solidContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
        hazeState = hazeState,
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
            ),
        ) {
            destinations.forEach { destination ->
                val selected = destination == selectedDestination
                NavigationBarItem(
                    selected = selected,
                    onClick = { onDestinationSelected(destination) },
                    icon = {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = null,
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(destination.labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

@Composable
private fun AppNavigationRail(
    destinations: List<TopLevelDestination>,
    selectedDestination: TopLevelDestination?,
    onDestinationSelected: (TopLevelDestination) -> Unit,
) {
    FrostedSurface(
        modifier = Modifier.fillMaxHeight(),
        shape = ExpressiveShapes.rail,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        solidContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
    ) {
        NavigationRail(
            modifier = Modifier.fillMaxHeight(),
            containerColor = Color.Transparent,
            windowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Vertical + WindowInsetsSides.Start,
            ),
        ) {
            destinations.forEach { destination ->
                val selected = destination == selectedDestination
                NavigationRailItem(
                    selected = selected,
                    onClick = { onDestinationSelected(destination) },
                    icon = {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = null,
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(destination.labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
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
