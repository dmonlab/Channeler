package com.dmonlab.channeler.ui.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.auth.PassAuthState
import com.dmonlab.channeler.data.model.Board
import com.dmonlab.channeler.data.settings.AppSettings
import com.dmonlab.channeler.data.settings.BoardCategory
import com.dmonlab.channeler.data.settings.BoardVisibility
import com.dmonlab.channeler.data.settings.LayoutType
import com.dmonlab.channeler.data.settings.StartupScreen
import com.dmonlab.channeler.data.settings.ThemeMode
import com.dmonlab.channeler.data.settings.ThemePalette
import com.dmonlab.channeler.data.watch.WatchMode
import com.dmonlab.channeler.ui.components.ExpressiveAlertDialog
import com.dmonlab.channeler.ui.components.ExpressiveFilterChip
import com.dmonlab.channeler.ui.components.ExpressiveSectionCard
import com.dmonlab.channeler.ui.components.ExpressiveSnackbar
import com.dmonlab.channeler.ui.components.ExpressiveSwitch
import com.dmonlab.channeler.ui.components.PillSegmentedSelector
import com.dmonlab.channeler.ui.components.formatDateTime
import com.dmonlab.channeler.ui.navigation.LocalShellChromeInsets
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import com.dmonlab.channeler.ui.theme.staticColorSchemeFor
import kotlin.math.roundToInt

private val SyncIntervalOptions = listOf(15, 30, 60, 120, 240)
private val MaxArchivedThreadOptions = listOf(25, 50, 100, 250, 0)
private val PaletteRows: List<List<ThemePalette>> = ThemePalette.entries.chunked(2)

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenFilters: () -> Unit = {},
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory()),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(onBack = onBack)

    SettingsScreen(
        uiState = uiState,
        onThemeModeChange = viewModel::setThemeMode,
        onThemePaletteChange = viewModel::setThemePalette,
        onUiScaleChange = viewModel::setUiScale,
        onLayoutTypeChange = viewModel::setLayoutType,
        onFontScaleChange = viewModel::setFontScale,
        onAnimationsEnabledChange = viewModel::setAnimationsEnabled,
        onAnimationSpeedChange = viewModel::setAnimationSpeed,
        onVideoMutedByDefaultChange = viewModel::setVideoMutedByDefault,
        onDebugBoardEnabledChange = viewModel::setDebugBoardEnabled,
        onStartupScreenChange = viewModel::setStartupScreen,
        onShowNsfwToggleOnHomeChange = viewModel::setShowNsfwToggleOnHome,
        onShowNsfwBoardsChange = viewModel::setShowNsfwBoards,
        onBlurNsfwMediaPreviewsChange = viewModel::setBlurNsfwMediaPreviews,
        onBoardCategoriesEnabledChange = viewModel::setBoardCategoriesEnabled,
        onAddBoardCategory = viewModel::addBoardCategory,
        onRemoveBoardCategory = viewModel::removeBoardCategory,
        onToggleBoardInCategory = viewModel::toggleBoardInCategory,
        onResetBoardCategories = viewModel::resetBoardCategories,
        onBoardVisibleChange = viewModel::setBoardVisible,
        onShowAllBoards = viewModel::showAllBoards,
        onDownloadSubfolderChange = viewModel::setDownloadSubfolder,
        onDownloadTreeUriChange = viewModel::setDownloadTreeUri,
        onBackgroundSyncEnabledChange = viewModel::setBackgroundSyncEnabled,
        onWifiOnlyChange = viewModel::setWifiOnly,
        onSyncIntervalChange = viewModel::setSyncInterval,
        onMaxArchivedThreadsChange = viewModel::setMaxArchivedThreads,
        onSaveAttachmentMediaChange = viewModel::setSaveAttachmentMedia,
        onPruneArchivedThreads = viewModel::pruneArchivedThreads,
        onWatchBackgroundChecksChange = viewModel::setWatchBackgroundChecksEnabled,
        onWatchIntervalChange = viewModel::setWatchInterval,
        onWatchNotificationsChange = viewModel::setWatchNotificationsEnabled,
        onWatchAutoCreatedChange = viewModel::setWatchAutoCreated,
        onWatchAutoRepliedChange = viewModel::setWatchAutoReplied,
        onWatchCreatedModeChange = viewModel::setWatchCreatedMode,
        onWatchRepliedModeChange = viewModel::setWatchRepliedMode,
        onWatchManualModeChange = viewModel::setWatchManualMode,
        onClearWatchData = viewModel::clearWatchData,
        onMessageShown = viewModel::onMessageShown,
        onPassSignIn = viewModel::signInPass,
        onPassSignOut = viewModel::signOutPass,
        onOpenFilters = onOpenFilters,
        modifier = modifier,
    )
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onThemeModeChange: (ThemeMode) -> Unit,
    onThemePaletteChange: (ThemePalette) -> Unit,
    onUiScaleChange: (Float) -> Unit,
    onLayoutTypeChange: (LayoutType) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onAnimationsEnabledChange: (Boolean) -> Unit,
    onAnimationSpeedChange: (Float) -> Unit,
    onVideoMutedByDefaultChange: (Boolean) -> Unit,
    onDebugBoardEnabledChange: (Boolean) -> Unit = {},
    onStartupScreenChange: (StartupScreen) -> Unit = {},
    onShowNsfwToggleOnHomeChange: (Boolean) -> Unit,
    onShowNsfwBoardsChange: (Boolean) -> Unit,
    onBlurNsfwMediaPreviewsChange: (Boolean) -> Unit = {},
    onBoardCategoriesEnabledChange: (Boolean) -> Unit = {},
    onAddBoardCategory: (String) -> Unit = {},
    onRemoveBoardCategory: (String) -> Unit = {},
    onToggleBoardInCategory: (String, String) -> Unit = { _, _ -> },
    onResetBoardCategories: () -> Unit = {},
    onBoardVisibleChange: (String, Boolean) -> Unit,
    onShowAllBoards: () -> Unit,
    onDownloadSubfolderChange: (String) -> Unit,
    onDownloadTreeUriChange: (String?) -> Unit,
    onBackgroundSyncEnabledChange: (Boolean) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onSyncIntervalChange: (Int) -> Unit,
    onMaxArchivedThreadsChange: (Int) -> Unit,
    onSaveAttachmentMediaChange: (Boolean) -> Unit,
    onPruneArchivedThreads: () -> Unit,
    onMessageShown: () -> Unit,
    onWatchBackgroundChecksChange: (Boolean) -> Unit = {},
    onWatchIntervalChange: (Int) -> Unit = {},
    onWatchNotificationsChange: (Boolean) -> Unit = {},
    onWatchAutoCreatedChange: (Boolean) -> Unit = {},
    onWatchAutoRepliedChange: (Boolean) -> Unit = {},
    onWatchCreatedModeChange: (WatchMode) -> Unit = {},
    onWatchRepliedModeChange: (WatchMode) -> Unit = {},
    onWatchManualModeChange: (WatchMode) -> Unit = {},
    onClearWatchData: () -> Unit = {},
    onPassSignIn: (String, String) -> Unit = { _, _ -> },
    onPassSignOut: () -> Unit = {},
    onOpenFilters: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    var showBoardsDialog by remember { mutableStateOf(false) }
    var showCategoriesDialog by remember { mutableStateOf(false) }
    var appearanceExpanded by rememberSaveable { mutableStateOf(false) }
    var typographyExpanded by rememberSaveable { mutableStateOf(false) }
    var motionExpanded by rememberSaveable { mutableStateOf(false) }
    var mediaExpanded by rememberSaveable { mutableStateOf(false) }
    var passExpanded by rememberSaveable { mutableStateOf(false) }
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    var boardsExpanded by rememberSaveable { mutableStateOf(false) }
    var watcherExpanded by rememberSaveable { mutableStateOf(false) }
    var downloadsExpanded by rememberSaveable { mutableStateOf(false) }
    var developerExpanded by rememberSaveable { mutableStateOf(false) }

    val treePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            try {
                context.contentResolver.takePersistableUriPermission(uri, flags)
            } catch (_: SecurityException) {
                // Some document providers do not offer persistable permissions; the URI
                // still works for this session and is validated again at download time.
            }
            onDownloadTreeUriChange(uri.toString())
        }
    }

    val messageText = uiState.message?.let { message ->
        context.getString(message.messageRes, *message.formatArgs.toTypedArray())
    }
    LaunchedEffect(uiState.message) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            onMessageShown()
        }
    }

    val chrome = LocalShellChromeInsets.current
    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = chrome.top + 8.dp,
                bottom = chrome.scrollContentBottomPadding(40.dp),
            ),
        ) {
            item(key = "section_appearance", contentType = "section_appearance") {
                ExpressiveSectionCard(
                    title = stringResource(R.string.settings_section_appearance_palette),
                    icon = Icons.Filled.Star,
                    expanded = appearanceExpanded,
                    onExpandedChange = { appearanceExpanded = it },
                ) {
                    SegmentedField(
                        label = stringResource(R.string.settings_theme_mode),
                        options = ThemeMode.entries,
                        selected = uiState.settings.themeMode,
                        optionLabel = { mode -> stringResource(themeModeLabelRes(mode)) },
                        onSelect = onThemeModeChange,
                    )
                    SettingsDivider()
                    PaletteChoiceGrid(
                        selected = uiState.settings.themePalette,
                        onSelect = onThemePaletteChange,
                    )
                    SettingsDivider()
                    SegmentedField(
                        label = stringResource(R.string.settings_startup_screen),
                        options = StartupScreen.entries,
                        selected = uiState.settings.startupScreen,
                        optionLabel = { screen ->
                            stringResource(
                                when (screen) {
                                    StartupScreen.ALL_BOARDS -> R.string.settings_startup_all_boards
                                    StartupScreen.FAVORITES -> R.string.settings_startup_favorites
                                    StartupScreen.LAST_PAGE -> R.string.settings_startup_last_page
                                },
                            )
                        },
                        description = { screen ->
                            stringResource(
                                when (screen) {
                                    StartupScreen.ALL_BOARDS ->
                                        R.string.settings_startup_all_boards_help

                                    StartupScreen.FAVORITES ->
                                        R.string.settings_startup_favorites_help

                                    StartupScreen.LAST_PAGE ->
                                        R.string.settings_startup_last_page_help
                                },
                            )
                        },
                        onSelect = onStartupScreenChange,
                    )
                }
            }

            item(key = "section_typography", contentType = "section_typography") {
                ExpressiveSectionCard(
                    title = stringResource(R.string.settings_section_typography_layout),
                    icon = Icons.AutoMirrored.Filled.List,
                    expanded = typographyExpanded,
                    onExpandedChange = { typographyExpanded = it },
                ) {
                    SettingsSlider(
                        title = stringResource(
                            R.string.settings_font_size_value,
                            (uiState.settings.fontSizeScale * 100).roundToInt(),
                        ),
                        value = uiState.settings.fontSizeScale,
                        valueRange = AppSettings.MIN_FONT_SCALE..AppSettings.MAX_FONT_SCALE,
                        steps = 12,
                        onChange = { value ->
                            onFontScaleChange((value * 20).roundToInt() / 20f)
                        },
                    )
                    SettingsSlider(
                        title = stringResource(
                            R.string.settings_ui_scale_value,
                            (uiState.settings.uiScale * 100).roundToInt(),
                        ),
                        value = uiState.settings.uiScale,
                        valueRange = AppSettings.MIN_UI_SCALE..AppSettings.MAX_UI_SCALE,
                        steps = 9,
                        onChange = { value ->
                            onUiScaleChange((value * 20).roundToInt() / 20f)
                        },
                    )
                    SettingsDivider()
                    SegmentedField(
                        label = stringResource(R.string.settings_layout_type),
                        options = LayoutType.entries,
                        selected = uiState.settings.layoutType,
                        optionLabel = { type ->
                            stringResource(
                                when (type) {
                                    LayoutType.GRID -> R.string.settings_layout_grid
                                    LayoutType.LIST -> R.string.settings_layout_list
                                },
                            )
                        },
                        onSelect = onLayoutTypeChange,
                    )
                }
            }

            item(key = "section_motion", contentType = "section_motion") {
                ExpressiveSectionCard(
                    title = stringResource(R.string.settings_section_motion_effects),
                    icon = Icons.Filled.Refresh,
                    expanded = motionExpanded,
                    onExpandedChange = { motionExpanded = it },
                ) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_animations_enable),
                        subtitle = stringResource(R.string.settings_animations_help),
                        checked = uiState.settings.animationsEnabled,
                        onCheckedChange = onAnimationsEnabledChange,
                    )
                    SettingsDivider()
                    SettingsSlider(
                        title = stringResource(
                            R.string.settings_animation_speed_value,
                            uiState.settings.animationSpeed,
                        ),
                        value = uiState.settings.animationSpeed,
                        valueRange = AppSettings.MIN_ANIMATION_SPEED..AppSettings.MAX_ANIMATION_SPEED,
                        steps = 5,
                        enabled = uiState.settings.animationsEnabled,
                        onChange = { value ->
                            onAnimationSpeedChange((value * 4).roundToInt() / 4f)
                        },
                    )
                }
            }

            item(key = "section_media", contentType = "section_media") {
                ExpressiveSectionCard(
                    title = stringResource(R.string.settings_section_media_playback),
                    icon = Icons.Filled.PlayArrow,
                    expanded = mediaExpanded,
                    onExpandedChange = { mediaExpanded = it },
                ) {
                    SegmentedField(
                        label = stringResource(R.string.settings_video_audio),
                        options = listOf(true, false),
                        selected = uiState.settings.videoMutedByDefault,
                        optionLabel = { muted ->
                            stringResource(
                                if (muted) {
                                    R.string.settings_video_audio_muted
                                } else {
                                    R.string.settings_video_audio_unmuted
                                },
                            )
                        },
                        description = { muted ->
                            if (muted) {
                                stringResource(R.string.settings_video_audio_muted_help)
                            } else {
                                stringResource(R.string.settings_video_audio_unmuted_help)
                            }
                        },
                        onSelect = onVideoMutedByDefaultChange,
                    )
                }
            }

            item(key = "section_pass", contentType = "section_pass") {
                ExpressiveSectionCard(
                    title = stringResource(R.string.settings_section_pass),
                    icon = Icons.Filled.Email,
                    expanded = passExpanded,
                    onExpandedChange = { passExpanded = it },
                ) {
                    PassAccountSection(
                        authState = uiState.passAuthState,
                        isBusy = uiState.isPassBusy,
                        error = uiState.passError,
                        onSignIn = onPassSignIn,
                        onSignOut = onPassSignOut,
                    )
                }
            }

            item(key = "section_filters", contentType = "section_filters") {
                ExpressiveSectionCard(
                    title = stringResource(R.string.settings_section_filters),
                    icon = Icons.AutoMirrored.Filled.List,
                    expanded = filtersExpanded,
                    onExpandedChange = { filtersExpanded = it },
                ) {
                    SettingsActionRow(
                        title = stringResource(R.string.settings_filters_title),
                        subtitle = stringResource(R.string.settings_filters_summary),
                        actionLabel = stringResource(R.string.settings_filters_action),
                        onAction = onOpenFilters,
                    )
                }
            }

            item(key = "section_boards", contentType = "section_boards") {
                ExpressiveSectionCard(
                    title = stringResource(R.string.settings_section_boards_nsfw),
                    icon = Icons.Filled.Home,
                    expanded = boardsExpanded,
                    onExpandedChange = { boardsExpanded = it },
                ) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_show_nsfw_toggle_on_home),
                        subtitle = stringResource(R.string.settings_show_nsfw_toggle_on_home_help),
                        checked = uiState.settings.showNsfwToggleOnHome,
                        onCheckedChange = onShowNsfwToggleOnHomeChange,
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_show_nsfw_boards),
                        subtitle = stringResource(R.string.settings_show_nsfw_boards_help),
                        checked = uiState.settings.showNsfwBoards,
                        onCheckedChange = onShowNsfwBoardsChange,
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_blur_nsfw_media_previews),
                        subtitle = stringResource(R.string.settings_blur_nsfw_media_previews_help),
                        checked = uiState.settings.blurNsfwMediaPreviews,
                        onCheckedChange = onBlurNsfwMediaPreviewsChange,
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_show_board_categories),
                        subtitle = stringResource(R.string.settings_show_board_categories_help),
                        checked = uiState.settings.boardCategoriesEnabled,
                        onCheckedChange = onBoardCategoriesEnabledChange,
                    )
                    SettingsActionRow(
                        title = stringResource(R.string.settings_board_categories),
                        subtitle = stringResource(
                            R.string.settings_board_categories_summary,
                            uiState.effectiveBoardCategories.size,
                            uiState.assignedBoardCategoryCount,
                        ),
                        actionLabel = stringResource(R.string.settings_board_categories_action),
                        onAction = { showCategoriesDialog = true },
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        title = stringResource(R.string.settings_manage_boards),
                        subtitle = stringResource(
                            R.string.settings_manage_boards_summary,
                            uiState.visibleBoardCount,
                            uiState.boards.size,
                        ),
                        actionLabel = stringResource(R.string.settings_manage_boards_action),
                        onAction = { showBoardsDialog = true },
                    )
                }
            }

            item(key = "section_downloads_archive", contentType = "section_downloads_archive") {
                ExpressiveSectionCard(
                    title = stringResource(R.string.settings_section_downloads_archival),
                    icon = Icons.Filled.DateRange,
                    expanded = downloadsExpanded,
                    onExpandedChange = { downloadsExpanded = it },
                ) {
                    DownloadFolderSection(
                        settings = uiState.settings,
                        onChooseFolder = { treePicker.launch(null) },
                        onClearFolder = { onDownloadTreeUriChange(null) },
                        onSubfolderChange = onDownloadSubfolderChange,
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_archive_background_sync),
                        subtitle = stringResource(R.string.settings_archive_background_sync_help),
                        checked = uiState.backgroundSyncEnabled,
                        onCheckedChange = onBackgroundSyncEnabledChange,
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_archive_wifi_only),
                        subtitle = stringResource(R.string.settings_archive_wifi_only_help),
                        checked = uiState.wifiOnly,
                        onCheckedChange = onWifiOnlyChange,
                    )
                    SettingsDivider()
                    SettingsChipRow(
                        title = stringResource(
                            R.string.settings_archive_interval_value,
                            uiState.syncIntervalMinutes,
                        ),
                        options = SyncIntervalOptions,
                        selected = uiState.syncIntervalMinutes,
                        label = { minutes ->
                            stringResource(R.string.archives_sync_interval_option, minutes)
                        },
                        onSelect = onSyncIntervalChange,
                    )
                    SettingsChipRow(
                        title = stringResource(
                            if (uiState.maxArchivedThreads == 0) {
                                R.string.settings_archive_max_threads_unlimited
                            } else {
                                R.string.settings_archive_max_threads_value
                            },
                            uiState.maxArchivedThreads,
                        ),
                        options = MaxArchivedThreadOptions,
                        selected = uiState.maxArchivedThreads,
                        label = { value ->
                            if (value == 0) {
                                stringResource(R.string.settings_archive_unlimited)
                            } else {
                                stringResource(R.string.settings_archive_thread_limit_option, value)
                            }
                        },
                        onSelect = onMaxArchivedThreadsChange,
                    )
                    SettingsDivider()
                    SegmentedField(
                        label = stringResource(R.string.settings_archive_media_mode),
                        options = listOf(true, false),
                        selected = uiState.saveAttachmentMedia,
                        optionLabel = { saveMedia ->
                            stringResource(
                                if (saveMedia) {
                                    R.string.settings_archive_media_full
                                } else {
                                    R.string.settings_archive_media_text_only
                                },
                            )
                        },
                        description = { saveMedia ->
                            if (saveMedia) {
                                stringResource(R.string.settings_archive_media_full_help)
                            } else {
                                stringResource(R.string.settings_archive_media_text_only_help)
                            }
                        },
                        onSelect = onSaveAttachmentMediaChange,
                    )
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_archive_prune_help),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = onPruneArchivedThreads) {
                            Text(stringResource(R.string.settings_archive_prune_now))
                        }
                    }
                }
            }

            item(key = "section_watcher", contentType = "section_watcher") {
                ExpressiveSectionCard(
                    title = stringResource(R.string.settings_watcher_section),
                    icon = Icons.Filled.Email,
                    expanded = watcherExpanded,
                    onExpandedChange = { watcherExpanded = it },
                ) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_watcher_background),
                        subtitle = stringResource(R.string.settings_watcher_background_help),
                        checked = uiState.watchBackgroundChecksEnabled,
                        onCheckedChange = onWatchBackgroundChecksChange,
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_watcher_notifications),
                        subtitle = stringResource(R.string.settings_watcher_notifications_help),
                        checked = uiState.watchNotificationsEnabled,
                        onCheckedChange = { enabled ->
                            onWatchNotificationsChange(enabled)
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                    )
                    SettingsDivider()
                    SettingsChipRow(
                        title = stringResource(
                            R.string.settings_watcher_interval,
                            uiState.watchIntervalMinutes,
                        ),
                        options = SyncIntervalOptions,
                        selected = uiState.watchIntervalMinutes,
                        label = { minutes ->
                            stringResource(R.string.watcher_interval_value, minutes)
                        },
                        onSelect = onWatchIntervalChange,
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_watcher_auto_created),
                        subtitle = stringResource(R.string.watch_mode_all),
                        checked = uiState.watchAutoCreated,
                        onCheckedChange = onWatchAutoCreatedChange,
                    )
                    SettingsChipRow(
                        title = stringResource(R.string.settings_watcher_created_mode),
                        options = WatchMode.entries,
                        selected = uiState.watchCreatedMode,
                        label = { mode -> stringResource(watchModeLabelRes(mode)) },
                        onSelect = onWatchCreatedModeChange,
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_watcher_auto_replied),
                        subtitle = stringResource(R.string.watch_mode_direct),
                        checked = uiState.watchAutoReplied,
                        onCheckedChange = onWatchAutoRepliedChange,
                    )
                    SettingsChipRow(
                        title = stringResource(R.string.settings_watcher_replied_mode),
                        options = WatchMode.entries,
                        selected = uiState.watchRepliedMode,
                        label = { mode -> stringResource(watchModeLabelRes(mode)) },
                        onSelect = onWatchRepliedModeChange,
                    )
                    SettingsDivider()
                    SettingsChipRow(
                        title = stringResource(R.string.settings_watcher_manual_mode),
                        options = WatchMode.entries,
                        selected = uiState.watchManualMode,
                        label = { mode -> stringResource(watchModeLabelRes(mode)) },
                        onSelect = onWatchManualModeChange,
                    )
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_watcher_clear_help),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = onClearWatchData) {
                            Text(stringResource(R.string.settings_watcher_clear))
                        }
                    }
                }
            }

            item(key = "section_developer", contentType = "section_developer") {
                ExpressiveSectionCard(
                    title = stringResource(R.string.settings_section_developer),
                    icon = Icons.Filled.PlayArrow,
                    expanded = developerExpanded,
                    onExpandedChange = { developerExpanded = it },
                ) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_debug_board),
                        subtitle = stringResource(R.string.settings_debug_board_help),
                        checked = uiState.settings.debugBoardEnabled,
                        onCheckedChange = onDebugBoardEnabledChange,
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = chrome.scrollContentBottomPadding(16.dp)),
        ) { data ->
            ExpressiveSnackbar(data = data)
        }

        if (showBoardsDialog) {
            BoardsVisibilityDialog(
                boards = uiState.boards,
                hiddenBoardCodes = uiState.settings.hiddenBoardCodes,
                onBoardVisibleChange = onBoardVisibleChange,
                onShowAllBoards = onShowAllBoards,
                onDismiss = { showBoardsDialog = false },
            )
        }

        if (showCategoriesDialog) {
            BoardCategoriesDialog(
                boards = uiState.boards,
                categories = uiState.effectiveBoardCategories,
                onAddCategory = onAddBoardCategory,
                onRemoveCategory = onRemoveBoardCategory,
                onToggleBoardInCategory = onToggleBoardInCategory,
                onResetCategories = onResetBoardCategories,
                onDismiss = { showCategoriesDialog = false },
            )
        }
    }
}

private fun watchModeLabelRes(mode: WatchMode): Int = when (mode) {
    WatchMode.ALL_POSTS -> R.string.watch_mode_all
    WatchMode.DIRECT_REPLIES -> R.string.watch_mode_direct
    WatchMode.ALL_EXCEPT_OWN -> R.string.watch_mode_all_except_own
}

private fun themeModeLabelRes(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.theme_mode_system
    ThemeMode.LIGHT -> R.string.theme_mode_light
    ThemeMode.DARK -> R.string.theme_mode_dark
}

private fun paletteLabelRes(palette: ThemePalette): Int = when (palette) {
    ThemePalette.DYNAMIC -> R.string.settings_palette_dynamic
    ThemePalette.FOREST -> R.string.settings_palette_forest
    ThemePalette.BLUE -> R.string.settings_palette_blue
    ThemePalette.PURPLE -> R.string.settings_palette_purple
    ThemePalette.ORANGE -> R.string.settings_palette_orange
    ThemePalette.MONOCHROME -> R.string.settings_palette_monochrome
}

@Composable
private fun SettingsGroupLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun <T> SegmentedField(
    label: String,
    options: List<T>,
    selected: T,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    description: (@Composable (T) -> String?)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsGroupLabel(text = label)
        PillSegmentedSelector(
            options = options,
            selected = selected,
            label = optionLabel,
            onSelect = onSelect,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
        )
        val descriptionText = description?.invoke(selected)
        if (!descriptionText.isNullOrBlank()) {
            Text(
                text = descriptionText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun PassAccountSection(
    authState: PassAuthState,
    isBusy: Boolean,
    error: SettingsMessage?,
    onSignIn: (String, String) -> Unit,
    onSignOut: () -> Unit,
) {
    // Credentials stay local to the composition and are never placed in UI state.
    var token by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    LaunchedEffect(authState) {
        if (authState is PassAuthState.Active) {
            token = ""
            pin = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val statusText = when (authState) {
            is PassAuthState.Active -> stringResource(
                R.string.settings_pass_status_active,
                formatDateTime(authState.expiresAt),
            )

            PassAuthState.Expired -> stringResource(R.string.settings_pass_status_expired)
            PassAuthState.SignedOut -> stringResource(R.string.settings_pass_status_signed_out)
        }
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.settings_pass_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (authState is PassAuthState.Active) {
            FilledTonalButton(
                onClick = onSignOut,
                enabled = !isBusy,
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(stringResource(R.string.settings_pass_sign_out))
            }
        } else {
            OutlinedTextField(
                value = token,
                onValueChange = { token = it },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isBusy,
                singleLine = true,
                label = { Text(stringResource(R.string.settings_pass_token_label)) },
            )
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isBusy,
                singleLine = true,
                label = { Text(stringResource(R.string.settings_pass_pin_label)) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done,
                ),
            )
            FilledTonalButton(
                onClick = { onSignIn(token, pin) },
                enabled = !isBusy && token.isNotBlank() && pin.isNotBlank(),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(stringResource(R.string.settings_pass_sign_in))
            }
            Text(
                text = stringResource(R.string.settings_pass_credentials_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (error != null) {
            Text(
                text = stringResource(error.messageRes, *error.formatArgs.toTypedArray()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        ExpressiveSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String?,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onAction)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalButton(onClick = onAction) {
            Text(actionLabel)
        }
    }
}

@Composable
private fun PaletteChoiceGrid(
    selected: ThemePalette,
    onSelect: (ThemePalette) -> Unit,
) {
    val darkTheme = isSystemInDarkTheme()
    val scheme = MaterialTheme.colorScheme
    val motion = LocalMotionSpecs.current
    val swatches = remember(darkTheme) {
        ThemePalette.entries.associateWith { palette ->
            staticColorSchemeFor(
                if (palette == ThemePalette.DYNAMIC) ThemePalette.FOREST else palette,
                darkTheme,
            ).primary
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SettingsGroupLabel(
            text = stringResource(R.string.settings_palette),
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        PaletteRows.forEach { rowPalettes ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowPalettes.forEach { palette ->
                    val isSelected = palette == selected
                    val selectionProgress by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0f,
                        animationSpec = motion.smooth(),
                        label = "palettePillSelection",
                    )
                    val containerColor = lerp(
                        scheme.surfaceContainerHigh,
                        scheme.primaryContainer,
                        selectionProgress,
                    )
                    val contentColor = lerp(
                        scheme.onSurface,
                        scheme.onPrimaryContainer,
                        selectionProgress,
                    )
                    val borderColor = lerp(
                        scheme.outlineVariant,
                        scheme.primary,
                        selectionProgress,
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(ExpressiveShapes.pill)
                            .background(containerColor)
                            .border(1.dp, borderColor, ExpressiveShapes.pill)
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onSelect(palette) },
                            )
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(swatches.getValue(palette), CircleShape)
                                .border(1.dp, scheme.outline, CircleShape),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(paletteLabelRes(palette)),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (rowPalettes.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
        if (selected == ThemePalette.DYNAMIC) {
            Text(
                text = stringResource(R.string.settings_palette_dynamic_help),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun SettingsSlider(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            },
        )
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            ),
        )
    }
}

@Composable
private fun <T> SettingsChipRow(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        SettingsGroupLabel(text = title)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option ->
                ExpressiveFilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(label(option)) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloadFolderSection(
    settings: AppSettings,
    onChooseFolder: () -> Unit,
    onClearFolder: () -> Unit,
    onSubfolderChange: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        SettingsGroupLabel(text = stringResource(R.string.settings_download_folder))
        Text(
            text = if (settings.hasCustomDownloadFolder) {
                stringResource(
                    R.string.settings_download_folder_custom,
                    Uri.decode(settings.downloadTreeUri.orEmpty()),
                )
            } else {
                stringResource(
                    R.string.settings_download_folder_default,
                    settings.effectiveDownloadSubfolder,
                )
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FilledTonalButton(onClick = onChooseFolder) {
                Text(stringResource(R.string.settings_choose_folder), maxLines = 1)
            }
            if (settings.hasCustomDownloadFolder) {
                TextButton(onClick = onClearFolder) {
                    Text(stringResource(R.string.settings_clear_folder), maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = settings.downloadSubfolder,
            onValueChange = onSubfolderChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = ExpressiveShapes.container,
            label = { Text(stringResource(R.string.settings_download_subfolder)) },
            supportingText = {
                Text(stringResource(R.string.settings_download_subfolder_help))
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        )
    }
}

@Composable
private fun BoardCategoriesDialog(
    boards: List<Board>,
    categories: List<BoardCategory>,
    onAddCategory: (String) -> Unit,
    onRemoveCategory: (String) -> Unit,
    onToggleBoardInCategory: (String, String) -> Unit,
    onResetCategories: () -> Unit,
    onDismiss: () -> Unit,
) {
    var newCategoryName by rememberSaveable { mutableStateOf("") }
    var selectedCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedCategory = categories.firstOrNull { it.name == selectedCategoryName }
        ?: categories.firstOrNull()

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.settings_board_categories_dialog_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.settings_board_categories_dialog_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { value ->
                            newCategoryName = value.take(AppSettings.MAX_BOARD_CATEGORY_NAME_LENGTH)
                        },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = {
                            Text(stringResource(R.string.settings_board_categories_add_label))
                        },
                    )
                    FilledTonalButton(
                        onClick = {
                            val name = newCategoryName.trim()
                            if (name.isNotEmpty()) {
                                onAddCategory(name)
                                selectedCategoryName = name
                                newCategoryName = ""
                            }
                        },
                        enabled = newCategoryName.isNotBlank(),
                    ) {
                        Text(stringResource(R.string.settings_board_categories_add_action))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onResetCategories) {
                        Text(stringResource(R.string.settings_board_categories_reset))
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = stringResource(
                            R.string.settings_board_categories_count,
                            categories.size,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (categories.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_board_categories_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        items(categories, key = { category -> category.name }) { category ->
                            ExpressiveFilterChip(
                                selected = category.name == selectedCategory?.name,
                                onClick = { selectedCategoryName = category.name },
                                label = {
                                    Text("${category.name} (${category.boardCodes.size})")
                                },
                            )
                        }
                    }
                    if (selectedCategory != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = selectedCategory.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    onRemoveCategory(selectedCategory.name)
                                    selectedCategoryName = null
                                },
                            ) {
                                Text(stringResource(R.string.settings_board_categories_remove))
                            }
                        }
                        Text(
                            text = stringResource(R.string.settings_board_categories_boards_help),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                            items(boards, key = { board -> board.code }) { board ->
                                val code = BoardVisibility.normalizeCode(board.code)
                                val inCategory = code in selectedCategory.boardCodes
                                val currentCategory = categories.firstOrNull {
                                    code in it.boardCodes
                                }?.name
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onToggleBoardInCategory(
                                                selectedCategory.name,
                                                board.code,
                                            )
                                        }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "/${board.code}/ ${board.name}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (currentCategory != null &&
                                            currentCategory != selectedCategory.name
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    R.string.settings_board_categories_current,
                                                    currentCategory,
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    ExpressiveSwitch(
                                        checked = inCategory,
                                        onCheckedChange = {
                                            onToggleBoardInCategory(
                                                selectedCategory.name,
                                                board.code,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_done))
            }
        },
    )
}

@Composable
private fun BoardsVisibilityDialog(
    boards: List<Board>,
    hiddenBoardCodes: Set<String>,
    onBoardVisibleChange: (String, Boolean) -> Unit,
    onShowAllBoards: () -> Unit,
    onDismiss: () -> Unit,
) {
    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.settings_boards_dialog_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.settings_boards_dialog_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onShowAllBoards) {
                    Text(stringResource(R.string.settings_show_all_boards))
                }
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(boards, key = { board -> board.code }) { board ->
                        val code = board.code.trim().trim('/').lowercase()
                        val visible = code !in hiddenBoardCodes
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onBoardVisibleChange(board.code, !visible) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "/${board.code}/ ${board.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (board.isNsfw) {
                                    Text(
                                        text = stringResource(R.string.label_nsfw),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                            ExpressiveSwitch(
                                checked = visible,
                                onCheckedChange = { checked ->
                                    onBoardVisibleChange(board.code, checked)
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_done))
            }
        },
    )
}
