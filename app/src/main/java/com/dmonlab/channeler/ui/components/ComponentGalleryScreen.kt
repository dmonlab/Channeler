package com.dmonlab.channeler.ui.components

import android.os.Build
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.settings.ThemeMode
import com.dmonlab.channeler.data.settings.ThemePalette
import com.dmonlab.channeler.ui.navigation.AppRoutes
import com.dmonlab.channeler.ui.navigation.LocalShellChromeInsets
import com.dmonlab.channeler.ui.navigation.TopLevelDestination
import com.dmonlab.channeler.ui.theme.AppTheme
import com.dmonlab.channeler.ui.theme.CategorySlot
import com.dmonlab.channeler.ui.theme.ChannelerSpacing
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalSignaturePalette

/**
 * Debug-only component gallery. Chrome and controls stay at normal text scale while the
 * preview stage can be rendered at 200% text, in light/dark and static/dynamic modes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComponentGalleryScreen(
    modifier: Modifier = Modifier,
) {
    val chrome = LocalShellChromeInsets.current
    val baseDensity = LocalDensity.current
    var themeMode by remember { mutableStateOf(ThemeMode.SYSTEM) }
    var dynamic by remember { mutableStateOf(false) }
    var scale200 by remember { mutableStateOf(false) }
    var forceFallback by remember { mutableStateOf(false) }
    val previewDensity = Density(
        density = baseDensity.density,
        fontScale = if (scale200) baseDensity.fontScale * 2f else baseDensity.fontScale,
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(
            start = ChannelerSpacing.screenPadding,
            end = ChannelerSpacing.screenPadding,
            top = chrome.top + ChannelerSpacing.xs,
            bottom = chrome.scrollContentBottomPadding(ChannelerSpacing.xl),
        ),
        verticalArrangement = Arrangement.spacedBy(ChannelerSpacing.md),
    ) {
        item(key = "gallery_controls", contentType = "controls") {
            Column(verticalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs)) {
                Text(
                    text = stringResource(R.string.gallery_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.gallery_controls_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PillSegmentedSelector(
                    options = ThemeMode.entries,
                    selected = themeMode,
                    label = { mode ->
                        when (mode) {
                            ThemeMode.SYSTEM -> stringResource(R.string.theme_mode_system)
                            ThemeMode.LIGHT -> stringResource(R.string.theme_mode_light)
                            ThemeMode.DARK -> stringResource(R.string.theme_mode_dark)
                        }
                    },
                    onSelect = { themeMode = it },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs)) {
                    ChannelerFilterChip(
                        selected = !dynamic,
                        onClick = { dynamic = false },
                        label = stringResource(R.string.gallery_dynamic_off),
                    )
                    ChannelerFilterChip(
                        selected = dynamic,
                        onClick = { dynamic = true },
                        label = stringResource(R.string.gallery_dynamic_on),
                    )
                    ChannelerFilterChip(
                        selected = scale200,
                        onClick = { scale200 = !scale200 },
                        label = stringResource(
                            if (scale200) R.string.gallery_scale_200 else R.string.gallery_scale_normal,
                        ),
                    )
                }
                val shaderWorking = SignatureShimmerRendererPolicy.isShaderWorking(Build.VERSION.SDK_INT)
                val shaderFailure = SignatureShimmerRendererPolicy.shaderFailureReason(Build.VERSION.SDK_INT)
                val usingShader = SignatureShimmerRendererPolicy.shouldUseShader(
                    Build.VERSION.SDK_INT,
                    forceFallback,
                ) && shaderWorking
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs)) {
                        ChannelerFilterChip(
                            selected = forceFallback,
                            onClick = { forceFallback = !forceFallback },
                            label = stringResource(R.string.gallery_force_fallback),
                        )
                        Text(
                            text = stringResource(
                                when {
                                    !shaderWorking -> R.string.gallery_renderer_shader_unavailable
                                    usingShader -> R.string.gallery_renderer_shader
                                    else -> R.string.gallery_renderer_fallback
                                },
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                    }
                    if (!shaderWorking && !shaderFailure.isNullOrBlank()) {
                        Text(
                            text = shaderFailure,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
        item(key = "gallery_stage", contentType = "stage") {
            AppTheme(
                themeMode = themeMode,
                palette = if (dynamic) ThemePalette.DYNAMIC else ThemePalette.MULTICOLOR,
                animationsEnabled = true,
                animationSpeed = 1f,
            ) {
                CompositionLocalProvider(
                    LocalForceFallbackRenderer provides forceFallback,
                    LocalDensity provides previewDensity,
                ) {
                    GalleryStage()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GalleryStage() {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalSignaturePalette.current
    var previewRoute by remember { mutableStateOf(AppRoutes.BOARDS) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ExpressiveShapes.cardLarge)
            .background(scheme.surface)
            .padding(ChannelerSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(ChannelerSpacing.md),
    ) {
        GallerySection(
            title = stringResource(R.string.gallery_section_pills),
            description = stringResource(R.string.gallery_pills_help),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
        ) {
            SignaturePill(
                text = stringResource(R.string.gallery_pill_auto_organize),
                onClick = {},
                style = SignaturePillStyle.SOLID,
            )
            SignaturePill(
                text = stringResource(R.string.gallery_pill_batch_sort),
                onClick = {},
                style = SignaturePillStyle.SOLID,
                glyph = SignaturePillGlyph.MAGIC_PENCIL,
            )
            SignaturePill(
                text = stringResource(R.string.gallery_pill_quick_tag),
                onClick = {},
                style = SignaturePillStyle.TONAL,
            )
            SignaturePill(
                text = stringResource(R.string.gallery_pill_unavailable),
                onClick = {},
                enabled = false,
            )
            SignaturePill(
                text = stringResource(R.string.gallery_pill_compact_solid),
                onClick = {},
                style = SignaturePillStyle.SOLID,
                compact = true,
            )
            SignaturePill(
                text = stringResource(R.string.gallery_pill_compact_tonal),
                onClick = {},
                style = SignaturePillStyle.TONAL,
                compact = true,
            )
            SignaturePill(
                text = stringResource(R.string.gallery_pill_read_only),
                onClick = {},
                enabled = false,
                compact = true,
            )
        }

        GallerySection(
            title = stringResource(R.string.gallery_section_renderer_compare),
            description = stringResource(R.string.gallery_renderer_compare_help),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
        ) {
            CompositionLocalProvider(LocalForceFallbackRenderer provides false) {
                SignaturePill(
                    text = stringResource(R.string.gallery_pill_shader_compare),
                    onClick = {},
                    style = SignaturePillStyle.SOLID,
                )
            }
            CompositionLocalProvider(LocalForceFallbackRenderer provides true) {
                SignaturePill(
                    text = stringResource(R.string.gallery_pill_fallback_compare),
                    onClick = {},
                    style = SignaturePillStyle.SOLID,
                )
            }
        }

        GallerySection(
            title = stringResource(R.string.gallery_section_sparkle),
            description = stringResource(R.string.gallery_badges_help),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.sm),
        ) {
            listOf(24, 32, 48).forEach { size ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SparkleBadge(size = size.dp)
                    Text(
                        text = "${size}dp",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
        ) {
            SparkleSurfaceSample(
                label = stringResource(R.string.gallery_surface_category),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 64.dp)
                    .clip(ExpressiveShapes.cardSmall)
                    .background(scheme.surfaceContainerHigh)
                    .padding(ChannelerSpacing.sm),
                contentColor = scheme.onSurface,
            )
            SparkleSurfaceSample(
                label = stringResource(R.string.gallery_surface_hero),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 64.dp)
                    .clip(ExpressiveShapes.cardSmall)
                    .background(Brush.linearGradient(colors = palette.heroStops))
                    .padding(ChannelerSpacing.sm),
                contentColor = palette.heroContent,
            )
        }

        GallerySection(
            title = stringResource(R.string.gallery_section_hero),
            description = stringResource(R.string.gallery_hero_help),
        )
        HeroCard(
            eyebrow = stringResource(R.string.gallery_hero_eyebrow),
            statusLine = stringResource(R.string.gallery_hero_status_enabled),
            actions = {
                SignaturePill(
                    text = stringResource(R.string.gallery_pill_auto_organize),
                    onClick = {},
                    style = SignaturePillStyle.SOLID,
                    compact = true,
                )
                SignaturePill(
                    text = stringResource(R.string.gallery_pill_batch_sort),
                    onClick = {},
                    style = SignaturePillStyle.SOLID,
                    compact = true,
                    glyph = SignaturePillGlyph.MAGIC_PENCIL,
                )
            },
        )
        HeroCard(
            eyebrow = stringResource(R.string.gallery_hero_eyebrow_disabled),
            statusLine = stringResource(R.string.gallery_hero_status_disabled),
            actions = {
                SignaturePill(
                    text = stringResource(R.string.gallery_pill_auto_organize),
                    onClick = {},
                    enabled = false,
                    compact = true,
                )
                SignaturePill(
                    text = stringResource(R.string.gallery_pill_batch_sort),
                    onClick = {},
                    enabled = false,
                    compact = true,
                    glyph = SignaturePillGlyph.MAGIC_PENCIL,
                )
            },
        )

        GallerySection(
            title = stringResource(R.string.gallery_section_summary),
            description = stringResource(R.string.gallery_summary_help),
        )
        SummaryCard(
            title = stringResource(R.string.gallery_summary_title),
            value = stringResource(R.string.gallery_summary_value),
            progress = AdaptiveLayout.progressFraction(68f, 100f),
        )

        GallerySection(
            title = stringResource(R.string.gallery_section_categories),
            description = stringResource(R.string.gallery_categories_help),
        )
        CategoryGrid(
            items = listOf(
                CategoryGridItem(
                    CategorySlot.MINT,
                    stringResource(R.string.gallery_category_downloads),
                    Icons.Filled.KeyboardArrowDown,
                ),
                CategoryGridItem(
                    CategorySlot.CORAL,
                    stringResource(R.string.gallery_category_images),
                    Icons.Filled.Star,
                ),
                CategoryGridItem(
                    CategorySlot.IRIS,
                    stringResource(R.string.gallery_category_documents),
                    Icons.Filled.Home,
                ),
                CategoryGridItem(
                    CategorySlot.PLUM,
                    stringResource(R.string.gallery_category_audio),
                    Icons.Filled.PlayArrow,
                ),
                CategoryGridItem(
                    CategorySlot.GOLD,
                    stringResource(R.string.gallery_category_archives),
                    Icons.Filled.DateRange,
                ),
                CategoryGridItem(
                    CategorySlot.MOONSTONE,
                    stringResource(R.string.gallery_category_trash),
                    Icons.Filled.Delete,
                ),
            ),
            onSelect = {},
        )
        CategoryCard(
            slot = CategorySlot.MOONSTONE,
            label = stringResource(R.string.gallery_category_disabled),
            icon = Icons.Filled.Delete,
            onClick = {},
            enabled = false,
            horizontal = true,
            modifier = Modifier.fillMaxWidth(),
        )

        GallerySection(
            title = stringResource(R.string.gallery_section_folders),
            description = stringResource(R.string.gallery_folders_help),
        )
        ContentTileGrid(
            items = listOf(
                ContentTileItem(
                    title = stringResource(R.string.gallery_folder_project_orion),
                    subtitle = stringResource(R.string.gallery_folder_16_items),
                    icon = Icons.Filled.Home,
                    slot = CategorySlot.IRIS,
                    pinned = true,
                ),
                ContentTileItem(
                    title = stringResource(R.string.gallery_folder_tax_receipts),
                    subtitle = stringResource(R.string.gallery_folder_26_items),
                    icon = Icons.Filled.Home,
                    slot = CategorySlot.IRIS,
                    tagged = true,
                ),
                ContentTileItem(
                    title = stringResource(R.string.gallery_folder_design_assets),
                    subtitle = stringResource(R.string.gallery_folder_27_items),
                    icon = Icons.Filled.Home,
                    slot = CategorySlot.IRIS,
                    selected = true,
                ),
                ContentTileItem(
                    title = stringResource(R.string.gallery_folder_invoices),
                    subtitle = stringResource(R.string.gallery_folder_27_items),
                    icon = Icons.Filled.Home,
                    slot = CategorySlot.IRIS,
                    enabled = false,
                ),
            ),
            onSelect = {},
        )

        GallerySection(
            title = stringResource(R.string.gallery_section_bottom_nav),
            description = stringResource(R.string.gallery_bottom_nav_help),
        )
        ChannelerBottomBar(
            destinations = TopLevelDestination.entries.map { destination ->
                BottomBarDestination(
                    route = destination.route,
                    label = stringResource(destination.labelRes),
                    icon = destination.icon,
                )
            },
            activeRoute = previewRoute,
            onSelect = { previewRoute = it },
            applyNavigationInsets = false,
        )

        GallerySectionLabel(stringResource(R.string.gallery_section_chips))
        Row(horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs)) {
            ChannelerFilterChip(selected = true, onClick = {}, label = "All")
            ChannelerFilterChip(selected = false, onClick = {}, label = "Pinned")
            CollectionChip(label = "Shortcut", onClick = {}, count = 3)
        }

        GallerySectionLabel(stringResource(R.string.gallery_section_rows))
        ChannelerListRow(
            title = "/g/ Technology",
            subtitle = "Pinned · 124 threads",
            icon = Icons.Filled.Home,
            monogram = "/g/",
            slot = CategorySlot.MINT,
            onClick = {},
            trailing = {
                ChannelerIconTile(slot = null, icon = Icons.Filled.Star, size = 32.dp)
            },
        )
        InfoPanel(
            rows = listOf(
                InfoRow("Format", "Thread · Live catalog"),
                InfoRow("Updated", "Today"),
            ),
        )
        OperationRow(
            title = "Open thread",
            supportingText = "Read and reply",
            icon = Icons.Filled.PlayArrow,
            onClick = {},
        )
        OperationRow(
            title = "Delete archived copy",
            supportingText = "Disabled · Read-only archive",
            icon = Icons.Filled.Delete,
            onClick = {},
            enabled = false,
            destructive = true,
        )

        GallerySectionLabel(stringResource(R.string.gallery_section_states))
        SkeletonCard(height = 72.dp)
        InlineErrorCard(
            title = "Couldn't load",
            message = "Check the connection and try again.",
            onRetry = {},
        )
        ReadOnlyChip(text = "Read-only archive")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp),
        ) {
            EmptyState(
                icon = Icons.Filled.Search,
                title = "No matches",
                message = "Try a different search term.",
                actionLabel = "Clear search",
                onAction = {},
            )
        }
        val forceFallback = LocalForceFallbackRenderer.current
        val shaderWorking = SignatureShimmerRendererPolicy.isShaderWorking(Build.VERSION.SDK_INT)
        val shaderActive = SignatureShimmerRendererPolicy.shouldUseShader(
            Build.VERSION.SDK_INT,
            forceFallback,
        ) && shaderWorking
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
        ) {
            SparkleBadge(size = 24.dp)
            Text(
                text = stringResource(
                    when {
                        shaderActive -> R.string.gallery_stage_shader
                        shaderWorking -> R.string.gallery_stage_fallback
                        else -> R.string.gallery_stage_shader_unavailable
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SparkleSurfaceSample(
    label: String,
    modifier: Modifier,
    contentColor: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
    ) {
        SparkleGlyph(size = 20.dp)
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
        )
    }
}

@Composable
private fun GallerySection(
    title: String,
    description: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (!description.isNullOrBlank()) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GallerySectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
