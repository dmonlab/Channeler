package com.dmonlab.channeler.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.data.navigation.SavedLocation
import com.dmonlab.channeler.data.navigation.SavedLocationKind
import com.dmonlab.channeler.data.settings.StartupScreen
import com.dmonlab.channeler.data.post.ActivePosting
import com.dmonlab.channeler.data.post.PostingPhase
import com.dmonlab.channeler.ui.components.PendingStatusSheet
import com.dmonlab.channeler.ui.components.PendingStatusSlot
import com.dmonlab.channeler.ui.components.FloatingRefreshLayout
import com.dmonlab.channeler.ui.post.CaptchaHostOverlay
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import kotlinx.coroutines.delay
import kotlin.math.ceil
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dmonlab.channeler.R
import com.dmonlab.channeler.ui.media.LocalMediaViewerOpen
import com.dmonlab.channeler.ui.media.LocalMediaViewerThreadSync
import com.dmonlab.channeler.ui.media.LocalSharedElementVisibilityScope
import com.dmonlab.channeler.ui.media.LocalSharedTransitionScope
import com.dmonlab.channeler.ui.media.MEDIA_VIEWER_TRANSITION_MILLIS
import com.dmonlab.channeler.ui.media.MediaDownloadViewModel
import com.dmonlab.channeler.ui.media.MediaViewerRequest
import com.dmonlab.channeler.ui.media.MediaViewerScreen
import com.dmonlab.channeler.ui.media.MediaViewerThreadSyncState
import com.dmonlab.channeler.ui.theme.FrostedSurface
import com.dmonlab.channeler.ui.theme.LocalAppSettings
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import com.dmonlab.channeler.ui.theme.LocalReadingHistory
import com.dmonlab.channeler.ui.components.ChannelerBottomBar
import com.dmonlab.channeler.ui.components.BottomBarDestination
import com.dmonlab.channeler.ui.components.BrandMark
import com.dmonlab.channeler.ui.settings.SettingsSection

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppShell(
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val motionSpecs = LocalMotionSpecs.current
    val context = LocalContext.current
    val container = remember(context) {
        (context.applicationContext as? ChannelerApplication)?.container
    }
    val initialNotification = remember {
        container?.navigationRequests?.tryReceive()?.getOrNull()
    }
    val initialRestore = remember {
        if (initialNotification == null &&
            container?.settingsRepository?.settings?.value?.startupScreen ==
            StartupScreen.LAST_PAGE
        ) {
            container.lastLocationStore.load()
        } else {
            null
        }
    }
    var restorePending by remember { mutableStateOf(initialRestore != null) }
    val statusFlow = container?.statusCenter?.state
    val statusState by (
        statusFlow?.collectAsStateWithLifecycle()
            ?: remember { mutableStateOf(com.dmonlab.channeler.data.status.PendingStatusState()) }
        )
    val localSlotFlow = container?.statusCenter?.localSlotCount
    val localSlotCount by (
        localSlotFlow?.collectAsStateWithLifecycle()
            ?: remember { mutableStateOf(0) }
        )
    var showPendingStatuses by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, container) {
        val center = container?.statusCenter
        val queue = container?.postQueueCoordinator
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    center?.setForeground(true)
                    queue?.setForeground(true)
                }

                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    center?.setForeground(false)
                    queue?.setForeground(false)
                }

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        val resumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        center?.setForeground(resumed)
        queue?.setForeground(resumed)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            center?.setForeground(false)
            queue?.setForeground(false)
        }
    }
    val downloadViewModel: MediaDownloadViewModel = viewModel(
        factory = MediaDownloadViewModel.factory(),
    )
    val readingHistory = LocalReadingHistory.current
    val appSettings = LocalAppSettings.current
    var boardLayoutSheetBoard by remember { mutableStateOf<String?>(null) }
    var mediaViewerRequest by remember { mutableStateOf<MediaViewerRequest?>(null) }
    val mediaViewerThreadSync = remember { MediaViewerThreadSyncState() }
    val mediaViewerTransitionState = remember { MutableTransitionState(false) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val boardCode = backStackEntry?.arguments?.getString(AppRoutes.BOARD_CODE_ARG)
    val settingsSectionSlug = backStackEntry?.arguments?.getString(AppRoutes.SETTINGS_SECTION_ARG)
    val canNavigateBack = ShellTopBar.canNavigateBack(currentRoute)
    val boardLayoutCode = boardCode?.takeIf {
        currentRoute == AppRoutes.THREAD_LIST ||
            currentRoute == AppRoutes.THREAD_DETAIL ||
            currentRoute == AppRoutes.ARCHIVED_THREAD
    }

    LaunchedEffect(container, navController) {
        initialNotification?.let { request ->
            navController.navigate(
                AppRoutes.threadDetailAtPost(request.boardCode, request.threadId, request.postId),
            ) {
                launchSingleTop = true
            }
        }
        container?.navigationRequests?.receiveAsFlow()?.collect { request ->
            navController.navigate(
                AppRoutes.threadDetailAtPost(request.boardCode, request.threadId, request.postId),
            ) {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(navController, container) {
        if (restorePending) {
            initialRestore?.let { location ->
                restoreLocation(navController, container, location)
            }
            restorePending = false
        }
    }

    val title = when {
        currentRoute == AppRoutes.BOARDS -> stringResource(R.string.app_name)
        currentRoute == AppRoutes.ARCHIVES -> stringResource(R.string.nav_archives)
        currentRoute == AppRoutes.FILTERS -> stringResource(R.string.nav_filters)
        currentRoute == AppRoutes.SETTINGS -> stringResource(R.string.settings_title)
        currentRoute == AppRoutes.SETTINGS_SECTION -> {
            val section = SettingsSection.fromRoute(settingsSectionSlug)
            if (section != null) stringResource(section.titleRes) else stringResource(R.string.settings_title)
        }
        currentRoute == AppRoutes.GALLERY -> stringResource(R.string.gallery_title)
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

    val overlayBottomPadding = WindowInsets.navigationBars.asPaddingValues()
        .calculateBottomPadding() + FloatingRefreshLayout.EdgeMargin +
        if (ShellTopBar.showsBottomBar(currentRoute)) ChannelerSpacing.bottomBarHeight else 0.dp
    val currentThreadId = backStackEntry?.arguments?.getLong(AppRoutes.THREAD_ID_ARG) ?: 0L
    LaunchedEffect(
        currentRoute,
        boardCode,
        currentThreadId,
        restorePending,
    ) {
        val store = container?.lastLocationStore ?: return@LaunchedEffect
        if (restorePending) return@LaunchedEffect
        val location = when (currentRoute) {
            AppRoutes.BOARDS -> SavedLocation(SavedLocationKind.BOARDS)
            AppRoutes.THREAD_LIST -> boardCode?.takeIf { it.isNotBlank() }
                ?.let { SavedLocation(SavedLocationKind.CATALOG, boardCode = it) }

            AppRoutes.THREAD_DETAIL -> boardCode?.takeIf { it.isNotBlank() && currentThreadId > 0L }
                ?.let { SavedLocation(SavedLocationKind.THREAD, it, currentThreadId) }

            AppRoutes.ARCHIVES -> SavedLocation(SavedLocationKind.ARCHIVES)
            AppRoutes.ARCHIVED_THREAD -> boardCode?.takeIf { it.isNotBlank() && currentThreadId > 0L }
                ?.let { SavedLocation(SavedLocationKind.ARCHIVED_THREAD, it, currentThreadId) }

            AppRoutes.FILTERS -> SavedLocation(SavedLocationKind.FILTERS)
            AppRoutes.SETTINGS -> SavedLocation(SavedLocationKind.SETTINGS)
            else -> null
        }
        if (location != null) store.save(location)
    }
    val onPostingAction: (ActivePosting) -> Unit = { posting ->
        when (posting.phase) {
            PostingPhase.WAITING -> container?.postingCoordinator?.checkNow(posting.id)
            PostingPhase.CONFIRMED -> {
                val threadId = posting.threadId
                val postId = posting.postId
                if (threadId != null && postId != null) {
                    navController.navigate(
                        AppRoutes.threadDetailAtPost(posting.boardCode, threadId, postId),
                    )
                }
                container?.postingCoordinator?.dismiss(posting.id)
            }

            PostingPhase.FAILED -> container?.postingCoordinator?.retry(posting.id)
            PostingPhase.POSTING -> Unit
        }
    }
    val screenOwnsStatusSlot = localSlotCount > 0 ||
        currentRoute == AppRoutes.THREAD_DETAIL ||
        currentRoute == AppRoutes.THREAD_LIST

    SharedTransitionLayout(modifier = modifier.fillMaxSize()) {
        val sharedTransitionScope = this
        CompositionLocalProvider(
            LocalSharedTransitionScope provides sharedTransitionScope,
            LocalMediaViewerThreadSync provides mediaViewerThreadSync,
            LocalMediaViewerOpen provides mediaViewerTransitionState.targetState,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        if (ShellTopBar.showsTopBar(currentRoute)) {
                            AppTopBar(
                                title = title,
                                canNavigateBack = canNavigateBack,
                                showBrand = currentRoute == AppRoutes.BOARDS,
                                onNavigateBack = { navController.popBackStack() },
                                onBoardLayoutClick = boardLayoutCode?.let { code ->
                                    { boardLayoutSheetBoard = code }
                                },
                                boardLayoutOverridden = boardLayoutCode?.let { code ->
                                    appSettings.hasBoardLayoutOverride(code)
                                } == true,
                                windowInsets = WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                                ),
                            )
                        }
                    },
                    bottomBar = {
                        if (ShellTopBar.showsBottomBar(currentRoute)) {
                            val destinations = TopLevelDestination.entries.map { destination ->
                                BottomBarDestination(
                                    route = destination.route,
                                    label = stringResource(destination.labelRes),
                                    icon = destination.icon,
                                )
                            }
                            ChannelerBottomBar(
                                destinations = destinations,
                                activeRoute = ShellTopBar.activeBottomRoute(currentRoute),
                                onSelect = { route ->
                                    if (route == AppRoutes.BOARDS) {
                                        if (currentRoute != AppRoutes.BOARDS) {
                                            val popped = navController.popBackStack(
                                                AppRoutes.BOARDS,
                                                inclusive = false,
                                            )
                                            if (!popped) {
                                                navController.navigate(AppRoutes.BOARDS) {
                                                    launchSingleTop = true
                                                }
                                            }
                                        }
                                    } else if (currentRoute != route) {
                                        navController.navigate(route) {
                                            popUpTo(AppRoutes.BOARDS) { inclusive = false }
                                            launchSingleTop = true
                                        }
                                    }
                                },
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
                            onMediaClick = { request ->
                                mediaViewerRequest = request
                                mediaViewerThreadSync.clear()
                                mediaViewerThreadSync.update(
                                    boardCode = request.boardCode,
                                    threadId = request.threadId,
                                    postId = request.currentItem.postId,
                                )
                                mediaViewerTransitionState.targetState = true
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = chromeInsets.start, end = chromeInsets.end),
                        )
                    }
                }

                if (!screenOwnsStatusSlot && statusState.primary != null) {
                    PendingStatusSlot(
                        state = statusState,
                        onPostingAction = onPostingAction,
                        onCaptchaAction = { session ->
                            container?.captchaCoordinator?.expand(session.id)
                        },
                        onOpenPending = { showPendingStatuses = true },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 24.dp)
                            .padding(bottom = overlayBottomPadding)
                            .height(52.dp),
                    )
                }

                // Full-screen viewer overlays the whole window (including the app bars) so it can
                // draw edge-to-edge and drive immersive system bars cleanly. The request is retained
                // through the exit transition so the media can collapse back to its thumbnail; it is
                // cleared once the overlay leaves composition, resetting the video mute session.
                LaunchedEffect(
                    mediaViewerTransitionState.currentState,
                    mediaViewerTransitionState.targetState,
                    mediaViewerTransitionState.isIdle,
                ) {
                    if (!mediaViewerTransitionState.targetState &&
                        mediaViewerTransitionState.isIdle &&
                        !mediaViewerTransitionState.currentState
                    ) {
                        mediaViewerRequest = null
                        mediaViewerThreadSync.clear()
                    }
                }
                mediaViewerRequest?.let { request ->
                    AnimatedVisibility(
                        visibleState = mediaViewerTransitionState,
                        enter = fadeIn(
                            animationSpec = tween(
                                durationMillis = motionSpecs.durationMillis(
                                    MEDIA_VIEWER_TRANSITION_MILLIS,
                                ),
                            ),
                        ),
                        exit = fadeOut(
                            animationSpec = tween(
                                durationMillis = motionSpecs.durationMillis(
                                    MEDIA_VIEWER_TRANSITION_MILLIS,
                                ),
                            ),
                        ),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        CompositionLocalProvider(
                            LocalSharedElementVisibilityScope provides this@AnimatedVisibility,
                        ) {
                            MediaViewerScreen(
                                request = request,
                                downloadViewModel = downloadViewModel,
                                onDismiss = { mediaViewerTransitionState.targetState = false },
                                onMediaViewed = { item ->
                                    readingHistory?.markMediaViewed(item.boardCode, item.attachment.tim)
                                },
                                onActiveItemChanged = { item ->
                                    mediaViewerThreadSync.update(
                                        boardCode = request.boardCode,
                                        threadId = request.threadId,
                                        postId = item.postId,
                                    )
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
                if (showPendingStatuses) {
                    PendingStatusSheet(
                        state = statusState,
                        onDismiss = { showPendingStatuses = false },
                        onPostingAction = onPostingAction,
                        onDismissPosting = { posting -> container?.postingCoordinator?.dismiss(posting.id) },
                        onCaptchaAction = { session -> container?.captchaCoordinator?.expand(session.id) },
                        onCancelCaptcha = { session -> container?.captchaCoordinator?.cancel(session.id) },
                    )
                }
                boardLayoutSheetBoard?.let { board ->
                    BoardLayoutSheet(
                        boardCode = board,
                        settings = appSettings,
                        onCardLayoutSelected = { layout ->
                            container?.settingsRepository?.setBoardCardLayout(board, layout)
                        },
                        onReplyLayoutSelected = { layout ->
                            container?.settingsRepository?.setBoardReplyLayout(board, layout)
                        },
                        onReset = {
                            container?.settingsRepository?.resetBoardLayoutOverride(board)
                        },
                        onDismiss = { boardLayoutSheetBoard = null },
                    )
                }
                if (restorePending) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surface)
                            .zIndex(15f),
                    )
                }
                container?.let { appContainer ->
                    CaptchaHostOverlay(
                        coordinator = appContainer.captchaCoordinator,
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(20f),
                    )
                }
            }
        }
    }
}

/** Compact single-row top app bar height (excluding safe-area insets). */
private val AppTopBarHeight = 56.dp

@Composable
private fun AppTopBar(
    title: String,
    canNavigateBack: Boolean,
    showBrand: Boolean,
    onNavigateBack: () -> Unit,
    windowInsets: WindowInsets,
    onBoardLayoutClick: (() -> Unit)? = null,
    boardLayoutOverridden: Boolean = false,
) {
    FrostedSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RectangleShape,
        containerColor = MaterialTheme.colorScheme.surface,
        borderColor = null,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(windowInsets)
                .heightIn(min = AppTopBarHeight)
                .padding(horizontal = ChannelerSpacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (canNavigateBack) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.size(ChannelerSpacing.minTouchTarget),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            if (showBrand) {
                Spacer(Modifier.width(ChannelerSpacing.sm))
                BrandMark(size = 32.dp)
                Spacer(Modifier.width(ChannelerSpacing.xs))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(
                        start = if (canNavigateBack) 4.dp else if (showBrand) 0.dp else 12.dp,
                        end = 12.dp,
                        top = 2.dp,
                        bottom = 2.dp,
                    ),
            )
            if (onBoardLayoutClick != null) {
                IconButton(
                    onClick = onBoardLayoutClick,
                    modifier = Modifier.size(ChannelerSpacing.minTouchTarget),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = stringResource(R.string.board_layout_menu),
                        tint = if (boardLayoutOverridden) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }
        }
    }
}

object ShellTopBar {
    fun showsTopBar(@Suppress("UNUSED_PARAMETER") route: String?): Boolean = true

    fun showsBottomBar(route: String?): Boolean =
        AppRoutes.isTopLevel(route) || route == AppRoutes.THREAD_LIST

    fun activeBottomRoute(route: String?): String = when (route) {
        AppRoutes.THREAD_LIST, AppRoutes.THREAD_DETAIL -> AppRoutes.BOARDS
        AppRoutes.ARCHIVED_THREAD -> AppRoutes.ARCHIVES
        else -> route.orEmpty()
    }

    fun canNavigateBack(route: String?): Boolean =
        route != null && !AppRoutes.isTopLevel(route)
}

private val ChannelerSpacing = com.dmonlab.channeler.ui.theme.ChannelerSpacing

private suspend fun restoreLocation(
    navController: androidx.navigation.NavHostController,
    container: com.dmonlab.channeler.di.AppContainer?,
    location: SavedLocation,
) {
    if (container == null) return
    val board = location.boardCode
    when (location.kind) {
        SavedLocationKind.BOARDS -> Unit
        SavedLocationKind.CATALOG -> {
            if (board != null && container.boardRepository.getBoard(board) != null) {
                navController.navigate(AppRoutes.threadList(board)) { launchSingleTop = true }
            }
        }

        SavedLocationKind.THREAD -> {
            val threadId = location.threadId
            if (board != null && threadId != null && container.boardRepository.getBoard(board) != null) {
                navController.navigate(AppRoutes.threadList(board)) { launchSingleTop = true }
                navController.navigate(AppRoutes.threadDetail(board, threadId)) { launchSingleTop = true }
            }
        }

        SavedLocationKind.ARCHIVES ->
            navController.navigate(AppRoutes.ARCHIVES) { launchSingleTop = true }

        SavedLocationKind.ARCHIVED_THREAD -> {
            val threadId = location.threadId
            if (board != null && threadId != null) {
                navController.navigate(AppRoutes.ARCHIVES) { launchSingleTop = true }
                navController.navigate(AppRoutes.archivedThread(board, threadId)) { launchSingleTop = true }
            }
        }

        SavedLocationKind.FILTERS ->
            navController.navigate(AppRoutes.FILTERS) { launchSingleTop = true }

        SavedLocationKind.SETTINGS ->
            navController.navigate(AppRoutes.SETTINGS) { launchSingleTop = true }
    }
}
