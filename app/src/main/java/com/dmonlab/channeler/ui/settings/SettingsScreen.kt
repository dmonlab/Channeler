package com.dmonlab.channeler.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.model.Board
import com.dmonlab.channeler.data.settings.AppSettings
import com.dmonlab.channeler.data.settings.LayoutType
import com.dmonlab.channeler.data.settings.ThemeMode
import com.dmonlab.channeler.data.settings.ThemePalette
import com.dmonlab.channeler.ui.theme.staticColorSchemeFor
import kotlin.math.roundToInt

private val SyncIntervalOptions = listOf(15, 30, 60, 120, 240)
private val MaxArchivedThreadOptions = listOf(25, 50, 100, 250, 0)

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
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
        onShowNsfwToggleOnHomeChange = viewModel::setShowNsfwToggleOnHome,
        onShowNsfwBoardsChange = viewModel::setShowNsfwBoards,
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
        onMessageShown = viewModel::onMessageShown,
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
    onShowNsfwToggleOnHomeChange: (Boolean) -> Unit,
    onShowNsfwBoardsChange: (Boolean) -> Unit,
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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showBoardsDialog by remember { mutableStateOf(false) }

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

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            item(key = "section_appearance") {
                SettingsSectionHeader(stringResource(R.string.settings_section_appearance))
            }
            item(key = "theme_mode") {
                SettingsChoiceGroup(
                    title = stringResource(R.string.settings_theme_mode),
                    options = ThemeMode.entries,
                    selected = uiState.settings.themeMode,
                    label = { mode -> stringResource(themeModeLabelRes(mode)) },
                    onSelect = onThemeModeChange,
                )
            }
            item(key = "theme_palette") {
                PaletteChoiceGroup(
                    selected = uiState.settings.themePalette,
                    onSelect = onThemePaletteChange,
                )
            }
            item(key = "ui_scale") {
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
            }
            item(key = "layout_type") {
                SettingsChoiceGroup(
                    title = stringResource(R.string.settings_layout_type),
                    options = LayoutType.entries,
                    selected = uiState.settings.layoutType,
                    label = { type ->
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
            item(key = "font_scale") {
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
            }
            item(key = "animations") {
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_animations_enable),
                    subtitle = stringResource(R.string.settings_animations_help),
                    checked = uiState.settings.animationsEnabled,
                    onCheckedChange = onAnimationsEnabledChange,
                )
            }
            item(key = "animation_speed") {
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
            item(key = "divider_media") { SettingsDivider() }
            item(key = "section_media") {
                SettingsSectionHeader(stringResource(R.string.settings_section_media))
            }
            item(key = "video_audio") {
                SettingsChoiceGroup(
                    title = stringResource(R.string.settings_video_audio),
                    options = listOf(true, false),
                    selected = uiState.settings.videoMutedByDefault,
                    label = { muted ->
                        stringResource(
                            if (muted) {
                                R.string.settings_video_audio_muted
                            } else {
                                R.string.settings_video_audio_unmuted
                            },
                        )
                    },
                    description = { muted ->
                        if (muted) stringResource(R.string.settings_video_audio_muted_help)
                        else stringResource(R.string.settings_video_audio_unmuted_help)
                    },
                    onSelect = onVideoMutedByDefaultChange,
                )
            }
            item(key = "divider_boards") { SettingsDivider() }
            item(key = "section_boards") {
                SettingsSectionHeader(stringResource(R.string.settings_section_boards))
            }
            item(key = "nsfw_toggle_home") {
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_show_nsfw_toggle_on_home),
                    subtitle = stringResource(R.string.settings_show_nsfw_toggle_on_home_help),
                    checked = uiState.settings.showNsfwToggleOnHome,
                    onCheckedChange = onShowNsfwToggleOnHomeChange,
                )
            }
            item(key = "nsfw_boards") {
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_show_nsfw_boards),
                    subtitle = stringResource(R.string.settings_show_nsfw_boards_help),
                    checked = uiState.settings.showNsfwBoards,
                    onCheckedChange = onShowNsfwBoardsChange,
                )
            }
            item(key = "manage_boards") {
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
            item(key = "divider_downloads") { SettingsDivider() }
            item(key = "section_downloads") {
                SettingsSectionHeader(stringResource(R.string.settings_section_downloads))
            }
            item(key = "download_folder") {
                DownloadFolderSection(
                    settings = uiState.settings,
                    onChooseFolder = { treePicker.launch(null) },
                    onClearFolder = { onDownloadTreeUriChange(null) },
                    onSubfolderChange = onDownloadSubfolderChange,
                )
            }
            item(key = "divider_archive") { SettingsDivider() }
            item(key = "section_archive") {
                SettingsSectionHeader(stringResource(R.string.settings_section_archive))
            }
            item(key = "archive_background_sync") {
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_archive_background_sync),
                    subtitle = stringResource(R.string.settings_archive_background_sync_help),
                    checked = uiState.backgroundSyncEnabled,
                    onCheckedChange = onBackgroundSyncEnabledChange,
                )
            }
            item(key = "archive_wifi_only") {
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_archive_wifi_only),
                    subtitle = stringResource(R.string.settings_archive_wifi_only_help),
                    checked = uiState.wifiOnly,
                    onCheckedChange = onWifiOnlyChange,
                )
            }
            item(key = "archive_interval") {
                SettingsChipRow(
                    title = stringResource(
                        R.string.settings_archive_interval_value,
                        uiState.syncIntervalMinutes,
                    ),
                    options = SyncIntervalOptions,
                    selected = uiState.syncIntervalMinutes,
                    label = { minutes -> stringResource(R.string.archives_sync_interval_option, minutes) },
                    onSelect = onSyncIntervalChange,
                )
            }
            item(key = "archive_max_threads") {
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
            item(key = "archive_media_mode") {
                SettingsChoiceGroup(
                    title = stringResource(R.string.settings_archive_media_mode),
                    options = listOf(true, false),
                    selected = uiState.saveAttachmentMedia,
                    label = { saveMedia ->
                        stringResource(
                            if (saveMedia) {
                                R.string.settings_archive_media_full
                            } else {
                                R.string.settings_archive_media_text_only
                            },
                        )
                    },
                    description = { saveMedia ->
                        if (saveMedia) stringResource(R.string.settings_archive_media_full_help)
                        else stringResource(R.string.settings_archive_media_text_only_help)
                    },
                    onSelect = onSaveAttachmentMediaChange,
                )
            }
            item(key = "archive_prune") {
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
            item(key = "about") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_about_version),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.settings_about_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )

        if (showBoardsDialog) {
            BoardsVisibilityDialog(
                boards = uiState.boards,
                hiddenBoardCodes = uiState.settings.hiddenBoardCodes,
                onBoardVisibleChange = onBoardVisibleChange,
                onShowAllBoards = onShowAllBoards,
                onDismiss = { showBoardsDialog = false },
            )
        }
    }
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
private fun SettingsSectionHeader(title: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(top = 12.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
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
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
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
        Switch(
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
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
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
private fun <T> SettingsChoiceGroup(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    description: (@Composable (T) -> String?)? = null,
) {
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        options.forEach { option ->
            val isSelected = option == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(option) }
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = { onSelect(option) },
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val subtitle = description?.invoke(option)
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaletteChoiceGroup(
    selected: ThemePalette,
    onSelect: (ThemePalette) -> Unit,
) {
    val darkTheme = isSystemInDarkTheme()
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            text = stringResource(R.string.settings_palette),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        ThemePalette.entries.forEach { palette ->
            val isSelected = palette == selected
            val swatch = staticColorSchemeFor(
                if (palette == ThemePalette.DYNAMIC) ThemePalette.FOREST else palette,
                darkTheme,
            ).primary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(palette) }
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = { onSelect(palette) },
                )
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(swatch, CircleShape),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(paletteLabelRes(palette)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (palette == ThemePalette.DYNAMIC) {
                        Text(
                            text = stringResource(R.string.settings_palette_dynamic_help),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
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
            .padding(horizontal = 16.dp, vertical = 4.dp),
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
        )
    }
}

@Composable
private fun SettingsChipRow(
    title: String,
    options: List<Int>,
    selected: Int,
    label: @Composable (Int) -> String,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(label(option)) },
                )
            }
        }
    }
}

@Composable
private fun DownloadFolderSection(
    settings: AppSettings,
    onChooseFolder: () -> Unit,
    onClearFolder: () -> Unit,
    onSubfolderChange: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Text(
            text = stringResource(R.string.settings_download_folder),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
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
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(onClick = onChooseFolder) {
                Text(stringResource(R.string.settings_choose_folder))
            }
            if (settings.hasCustomDownloadFolder) {
                TextButton(onClick = onClearFolder) {
                    Text(stringResource(R.string.settings_clear_folder))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = settings.downloadSubfolder,
            onValueChange = onSubfolderChange,
            modifier = Modifier.fillMaxWidth(),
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
private fun BoardsVisibilityDialog(
    boards: List<Board>,
    hiddenBoardCodes: Set<String>,
    onBoardVisibleChange: (String, Boolean) -> Unit,
    onShowAllBoards: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_boards_dialog_title)) },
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
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(boards, key = { board -> board.code }) { board ->
                        val code = board.code.trim().trim('/').lowercase()
                        val visible = code !in hiddenBoardCodes
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onBoardVisibleChange(board.code, !visible) }
                                .padding(vertical = 4.dp),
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
                            Switch(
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
