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
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.dmonlab.channeler.ui.components.EmptyState
import com.dmonlab.channeler.ui.components.ExpressiveAlertDialog
import com.dmonlab.channeler.ui.components.ExpressiveFilterChip
import com.dmonlab.channeler.ui.components.ExpressiveSectionCard
import com.dmonlab.channeler.ui.components.ExpressiveSnackbar
import com.dmonlab.channeler.ui.components.ExpressiveSwitch
import com.dmonlab.channeler.ui.components.PillSegmentedSelector
import com.dmonlab.channeler.ui.components.SearchPillBar
import com.dmonlab.channeler.ui.components.TonalTextField
import com.dmonlab.channeler.ui.components.formatDateTime
import com.dmonlab.channeler.ui.navigation.LocalShellChromeInsets
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalSignaturePalette
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import com.dmonlab.channeler.ui.theme.staticColorSchemeFor
import kotlin.math.roundToInt

private val SyncIntervalOptions = listOf(15, 30, 60, 120, 240)
private val MaxArchivedThreadOptions = listOf(25, 50, 100, 250, 0)

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    section: SettingsSection? = null,
    onOpenSection: (SettingsSection) -> Unit = {},
    onOpenFilters: () -> Unit = {},
    onOpenGallery: () -> Unit = {},
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory()),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(onBack = onBack)

    SettingsScreen(
        section = section,
        onOpenSection = onOpenSection,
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
        onOpenGallery = onOpenGallery,
        modifier = modifier,
    )
}

@Composable
fun SettingsScreen(
    section: SettingsSection? = null,
    onOpenSection: (SettingsSection) -> Unit = {},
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
    onOpenGallery: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    var showBoardsDialog by remember { mutableStateOf(false) }
    var showCategoriesDialog by remember { mutableStateOf(false) }
    var settingsSearchQuery by rememberSaveable { mutableStateOf("") }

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
    val activeSection = section
    Box(modifier = modifier.fillMaxSize()) {
        if (activeSection == null) {
            val rootGroups = listOf(
                listOf(
                    SettingsSection.APPEARANCE,
                    SettingsSection.DISPLAY_MOTION,
                    SettingsSection.BOARDS_CONTENT,
                    SettingsSection.MEDIA_POSTING,
                ),
                listOf(
                    SettingsSection.DOWNLOADS_ARCHIVES,
                    SettingsSection.THREAD_WATCHER,
                    SettingsSection.DEVELOPER,
                ),
                listOf(SettingsSection.ABOUT),
            )
            val query = settingsSearchQuery.trim()
            val filteredGroups = rootGroups
                .map { group ->
                    group.filter { entry ->
                        query.isEmpty() ||
                            context.getString(entry.titleRes).contains(query, ignoreCase = true) ||
                            context.getString(entry.subtitleRes).contains(query, ignoreCase = true)
                    }
                }
                .filter { it.isNotEmpty() }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = chrome.top + 8.dp,
                    bottom = chrome.scrollContentBottomPadding(32.dp),
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "settings_search", contentType = "search") {
                    SearchPillBar(
                        value = settingsSearchQuery,
                        onValueChange = { settingsSearchQuery = it },
                        placeholder = stringResource(R.string.settings_search_placeholder),
                        trailingIcon = {
                            if (settingsSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { settingsSearchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.action_clear_search),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        },
                    )
                }
                if (filteredGroups.isEmpty()) {
                    item(key = "settings_search_empty", contentType = "empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp),
                        ) {
                            EmptyState(
                                icon = Icons.Filled.Search,
                                title = stringResource(R.string.settings_search_empty_title),
                                message = stringResource(R.string.settings_search_empty_message),
                                actionLabel = stringResource(R.string.action_clear_search),
                                onAction = { settingsSearchQuery = "" },
                            )
                        }
                    }
                } else {
                    filteredGroups.forEachIndexed { index, group ->
                        item(key = "settings_group_$index", contentType = "group") {
                            SettingsMenuGroup(
                                sections = group,
                                onSelect = onOpenSection,
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = chrome.top + 8.dp,
                    bottom = chrome.scrollContentBottomPadding(32.dp),
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (activeSection) {
                    SettingsSection.APPEARANCE -> {
                        item(key = "appearance_theme", contentType = "card") {
                            SettingsCard {
                                SegmentedField(
                                    label = stringResource(R.string.settings_theme_mode),
                                    options = ThemeMode.entries,
                                    selected = uiState.settings.themeMode,
                                    optionLabel = { mode -> stringResource(themeModeLabelRes(mode)) },
                                    onSelect = onThemeModeChange,
                                )
                                SettingsDivider()
                                val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                                SettingsSwitchRow(
                                    title = stringResource(R.string.settings_wallpaper_colors),
                                    subtitle = stringResource(
                                        if (dynamicSupported) {
                                            R.string.settings_wallpaper_colors_help
                                        } else {
                                            R.string.settings_wallpaper_colors_unsupported
                                        },
                                    ),
                                    checked = uiState.settings.themePalette == ThemePalette.DYNAMIC,
                                    enabled = dynamicSupported,
                                    onCheckedChange = { enabled ->
                                        onThemePaletteChange(
                                            if (enabled) ThemePalette.DYNAMIC else ThemePalette.MULTICOLOR,
                                        )
                                    },
                                )
                            }
                        }
                        item(key = "appearance_startup", contentType = "card") {
                            SettingsCard {
                                SegmentedField(
                                    label = stringResource(R.string.settings_startup_screen),
                                    options = StartupScreen.entries,
                                    selected = uiState.settings.startupScreen,
                                    optionLabel = { screen ->
                                        stringResource(
                                            when (screen) {
                                                StartupScreen.BOARDS -> R.string.settings_startup_boards
                                                StartupScreen.PINNED -> R.string.settings_startup_pinned
                                                StartupScreen.LAST_PAGE -> R.string.settings_startup_last_page
                                            },
                                        )
                                    },
                                    description = { screen ->
                                        stringResource(
                                            when (screen) {
                                                StartupScreen.BOARDS ->
                                                    R.string.settings_startup_boards_help

                                                StartupScreen.PINNED ->
                                                    R.string.settings_startup_pinned_help

                                                StartupScreen.LAST_PAGE ->
                                                    R.string.settings_startup_last_page_help
                                            },
                                        )
                                    },
                                    onSelect = onStartupScreenChange,
                                )
                            }
                        }
                    }

                    SettingsSection.DISPLAY_MOTION -> {
                        item(key = "display_scale", contentType = "card") {
                            SettingsCard {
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
                        item(key = "display_motion", contentType = "card") {
                            SettingsCard {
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
                    }

                    SettingsSection.BOARDS_CONTENT -> {
                        item(key = "boards_links", contentType = "card") {
                            SettingsCard {
                                SettingsActionRow(
                                    title = stringResource(R.string.settings_filters_title),
                                    subtitle = stringResource(R.string.settings_filters_summary),
                                    actionLabel = stringResource(R.string.settings_filters_action),
                                    onAction = onOpenFilters,
                                )
                                SettingsDivider()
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
                        item(key = "boards_visibility", contentType = "card") {
                            SettingsCard {
                                SettingsSwitchRow(
                                    title = stringResource(R.string.settings_show_nsfw_toggle_on_home),
                                    subtitle = stringResource(R.string.settings_show_nsfw_toggle_on_home_help),
                                    checked = uiState.settings.showNsfwToggleOnHome,
                                    onCheckedChange = onShowNsfwToggleOnHomeChange,
                                )
                                SettingsDivider()
                                SettingsSwitchRow(
                                    title = stringResource(R.string.settings_show_nsfw_boards),
                                    subtitle = stringResource(R.string.settings_show_nsfw_boards_help),
                                    checked = uiState.settings.showNsfwBoards,
                                    onCheckedChange = onShowNsfwBoardsChange,
                                )
                                SettingsDivider()
                                SettingsSwitchRow(
                                    title = stringResource(R.string.settings_blur_nsfw_media_previews),
                                    subtitle = stringResource(R.string.settings_blur_nsfw_media_previews_help),
                                    checked = uiState.settings.blurNsfwMediaPreviews,
                                    onCheckedChange = onBlurNsfwMediaPreviewsChange,
                                )
                                SettingsDivider()
                                SettingsSwitchRow(
                                    title = stringResource(R.string.settings_show_board_categories),
                                    subtitle = stringResource(R.string.settings_show_board_categories_help),
                                    checked = uiState.settings.boardCategoriesEnabled,
                                    onCheckedChange = onBoardCategoriesEnabledChange,
                                )
                            }
                        }
                    }

                    SettingsSection.MEDIA_POSTING -> {
                        item(key = "media_audio", contentType = "card") {
                            SettingsCard {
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
                        item(key = "media_pass", contentType = "card") {
                            SettingsCard {
                                Text(
                                    text = stringResource(R.string.settings_section_pass),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 12.dp,
                                    ),
                                )
                                PassAccountSection(
                                    authState = uiState.passAuthState,
                                    isBusy = uiState.isPassBusy,
                                    error = uiState.passError,
                                    onSignIn = onPassSignIn,
                                    onSignOut = onPassSignOut,
                                )
                            }
                        }
                    }

                    SettingsSection.DOWNLOADS_ARCHIVES -> {
                        item(key = "downloads_folder", contentType = "card") {
                            SettingsCard {
                                DownloadFolderSection(
                                    settings = uiState.settings,
                                    onChooseFolder = { treePicker.launch(null) },
                                    onClearFolder = { onDownloadTreeUriChange(null) },
                                    onSubfolderChange = onDownloadSubfolderChange,
                                )
                            }
                        }
                        item(key = "downloads_sync", contentType = "card") {
                            SettingsCard {
                                SettingsSwitchRow(
                                    title = stringResource(R.string.settings_archive_background_sync),
                                    subtitle = stringResource(R.string.settings_archive_background_sync_help),
                                    checked = uiState.backgroundSyncEnabled,
                                    onCheckedChange = onBackgroundSyncEnabledChange,
                                )
                                SettingsDivider()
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
                            }
                        }
                        item(key = "downloads_archive_media", contentType = "card") {
                            SettingsCard {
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
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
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
                    }

                    SettingsSection.THREAD_WATCHER -> {
                        item(key = "watcher_background", contentType = "card") {
                            SettingsCard {
                                SettingsSwitchRow(
                                    title = stringResource(R.string.settings_watcher_background),
                                    subtitle = stringResource(R.string.settings_watcher_background_help),
                                    checked = uiState.watchBackgroundChecksEnabled,
                                    onCheckedChange = onWatchBackgroundChecksChange,
                                )
                                SettingsDivider()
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
                            }
                        }
                        item(key = "watcher_modes", contentType = "card") {
                            SettingsCard {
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
                            }
                        }
                        item(key = "watcher_clear", contentType = "card") {
                            SettingsCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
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
                    }

                    SettingsSection.DEVELOPER -> {
                        item(key = "developer_tools", contentType = "card") {
                            SettingsCard {
                                SettingsSwitchRow(
                                    title = stringResource(R.string.settings_debug_board),
                                    subtitle = stringResource(R.string.settings_debug_board_help),
                                    checked = uiState.settings.debugBoardEnabled,
                                    onCheckedChange = onDebugBoardEnabledChange,
                                )
                                val debuggable = (context.applicationInfo.flags and
                                    android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
                                if (debuggable) {
                                    SettingsDivider()
                                    SettingsActionRow(
                                        title = stringResource(R.string.gallery_title),
                                        subtitle = stringResource(R.string.gallery_help),
                                        actionLabel = stringResource(R.string.gallery_open),
                                        onAction = onOpenGallery,
                                    )
                                }
                            }
                        }
                    }

                    SettingsSection.ABOUT -> {
                        item(key = "about_info", contentType = "card") {
                            SettingsCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_about_version),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_about_offline),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_about_license),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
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

@Composable
private fun SettingsMenuGroup(
    sections: List<SettingsSection>,
    onSelect: (SettingsSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(ExpressiveShapes.cardLarge)
            .background(scheme.surfaceContainerLow),
    ) {
        sections.forEachIndexed { index, section ->
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = scheme.outlineVariant.copy(alpha = 0.6f),
                )
            }
            SettingsMenuRow(section = section, onClick = { onSelect(section) })
        }
    }
}

@Composable
private fun SettingsMenuRow(
    section: SettingsSection,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalSignaturePalette.current
    val iconContainer: Color
    val iconContent: Color
    if (palette.dynamic) {
        // Dynamic color mode: use Material scheme roles only, never fixed rainbow accents.
        iconContainer = scheme.secondaryContainer
        iconContent = scheme.onSecondaryContainer
    } else {
        val category = palette.category(section.slot)
        iconContainer = category.container
        iconContent = category.onContainer
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 80.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(iconContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = section.icon,
                contentDescription = null,
                tint = iconContent,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(section.titleRes),
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(section.subtitleRes),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(ExpressiveShapes.cardLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(vertical = 4.dp),
        content = content,
    )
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
    ThemePalette.MULTICOLOR -> R.string.settings_palette_multicolor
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
            TonalTextField(
                value = token,
                onValueChange = { token = it },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isBusy,
                singleLine = true,
                label = { Text(stringResource(R.string.settings_pass_token_label)) },
            )
            TonalTextField(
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
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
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
            enabled = enabled,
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
        TonalTextField(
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
                    TonalTextField(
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
