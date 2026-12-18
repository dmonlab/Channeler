package com.dmonlab.channeler.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import android.os.Build
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.settings.ThemeMode
import com.dmonlab.channeler.data.settings.ThemePalette
import com.dmonlab.channeler.ui.navigation.LocalShellChromeInsets
import com.dmonlab.channeler.ui.theme.AppTheme
import com.dmonlab.channeler.ui.theme.CategorySlot
import com.dmonlab.channeler.ui.theme.ChannelerSpacing
import com.dmonlab.channeler.ui.theme.ExpressiveShapes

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
                    text = stringResource(R.string.gallery_help),
                    style = MaterialTheme.typography.bodyMedium,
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
                Row(horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs)) {
                    ChannelerFilterChip(
                        selected = forceFallback,
                        onClick = { forceFallback = !forceFallback },
                        label = stringResource(R.string.gallery_force_fallback),
                    )
                    Text(
                        text = stringResource(
                            if (SignatureShimmerRendererPolicy.shouldUseShader(
                                    Build.VERSION.SDK_INT,
                                    forceFallback,
                                )
                            ) {
                                R.string.gallery_renderer_shader
                            } else {
                                R.string.gallery_renderer_fallback
                            },
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ExpressiveShapes.cardLarge)
            .background(scheme.surface)
            .padding(ChannelerSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(ChannelerSpacing.md),
    ) {
        GallerySectionLabel(stringResource(R.string.gallery_section_sparkle))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.sm),
        ) {
            SparkleBadge(size = 32.dp)
            SparkleBadge(size = 24.dp)
            SparkleGlyph(size = 24.dp)
        }

        GallerySectionLabel(stringResource(R.string.gallery_section_pills))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
        ) {
            SignaturePill(text = "Review changes", onClick = {}, style = SignaturePillStyle.HERO)
            SignaturePill(text = "Apply changes", onClick = {}, style = SignaturePillStyle.SOLID)
            SignaturePill(text = "Tonal action", onClick = {}, style = SignaturePillStyle.TONAL)
            SignaturePill(text = "Compact", onClick = {}, compact = true)
            SignaturePill(text = "Disabled", onClick = {}, enabled = false)
        }

        GallerySectionLabel(stringResource(R.string.gallery_section_hero))
        HeroCard(
            statusLine = "18 boards · 3 pinned",
            supportingText = "Browse boards or open your offline archives.",
            actions = {
                SignaturePill(
                    text = "Browse boards",
                    onClick = {},
                    style = SignaturePillStyle.SOLID,
                    compact = true,
                )
            },
        )

        GallerySectionLabel(stringResource(R.string.gallery_section_summary))
        SummaryCard(
            title = "Pinned boards",
            value = "3 / 10",
            supportingText = "30% of the default board set",
            progress = AdaptiveLayout.progressFraction(3f, 10f),
        )

        GallerySectionLabel(stringResource(R.string.gallery_section_categories))
        CategoryGrid(
            items = listOf(
                CategoryGridItem(CategorySlot.MINT, "Pinned", Icons.Filled.Star),
                CategoryGridItem(CategorySlot.CORAL, "Boards", Icons.Filled.Home),
                CategoryGridItem(CategorySlot.IRIS, "Search", Icons.Filled.Search),
                CategoryGridItem(CategorySlot.PLUM, "Archives", Icons.Filled.DateRange),
                CategoryGridItem(CategorySlot.GOLD, "Media", Icons.Filled.PlayArrow),
                CategoryGridItem(CategorySlot.MOONSTONE, "Settings", Icons.Filled.Settings),
            ),
            onSelect = {},
            selectedLabel = "Boards",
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
        val shaderActive = SignatureShimmerRendererPolicy.shouldUseShader(
            Build.VERSION.SDK_INT,
            forceFallback,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
        ) {
            SparkleBadge(size = 24.dp)
            Text(
                text = stringResource(
                    if (shaderActive) {
                        R.string.gallery_stage_shader
                    } else {
                        R.string.gallery_stage_fallback
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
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
