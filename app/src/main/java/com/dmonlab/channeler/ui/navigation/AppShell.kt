package com.dmonlab.channeler.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dmonlab.channeler.R
import com.dmonlab.channeler.ui.media.MediaDownloadViewModel
import com.dmonlab.channeler.ui.media.MediaViewerRequest
import com.dmonlab.channeler.ui.media.MediaViewerScreen
import com.dmonlab.channeler.ui.theme.FrostedSurface
import com.dmonlab.channeler.ui.theme.LocalReadingHistory

@Composable
fun AppShell(
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val downloadViewModel: MediaDownloadViewModel = viewModel(
        factory = MediaDownloadViewModel.factory(),
    )
    val readingHistory = LocalReadingHistory.current
    var mediaViewerRequest by remember { mutableStateOf<MediaViewerRequest?>(null) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val boardCode = backStackEntry?.arguments?.getString(AppRoutes.BOARD_CODE_ARG)
    val canNavigateBack = ShellTopBar.canNavigateBack(currentRoute)

    val title = when {
        currentRoute == AppRoutes.BOARDS -> stringResource(R.string.nav_boards)
        currentRoute == AppRoutes.ARCHIVES -> stringResource(R.string.nav_archives)
        currentRoute == AppRoutes.FILTERS -> stringResource(R.string.nav_filters)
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

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                if (ShellTopBar.showsTopBar(currentRoute)) {
                    AppTopBar(
                        title = title,
                        canNavigateBack = canNavigateBack,
                        onNavigateBack = { navController.popBackStack() },
                        windowInsets = WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                        ),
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
            ) {
                AppNavHost(
                    navController = navController,
                    downloadViewModel = downloadViewModel,
                    onMediaClick = { request -> mediaViewerRequest = request },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = chromeInsets.start, end = chromeInsets.end),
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
    windowInsets: WindowInsets,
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

    FrostedSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RectangleShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        borderColor = null,
    ) {
        TopAppBar(
            title = titleContent,
            navigationIcon = navigationIcon,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            windowInsets = windowInsets,
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
    }
}


object ShellTopBar {
    fun showsTopBar(@Suppress("UNUSED_PARAMETER") route: String?): Boolean = true

    fun canNavigateBack(route: String?): Boolean =
        route != null && route != AppRoutes.BOARDS
}
