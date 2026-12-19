package com.dmonlab.channeler.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.data.settings.CardLayout
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes

/** Skeleton matching CatalogThreadCard for every browse Card layout option. */
@Composable
fun CatalogThreadSkeletonCard(
    layout: CardLayout,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    ExpressiveCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Loading" },
        shape = ExpressiveShapes.card,
        containerColor = scheme.surfaceContainerLow,
        contentPadding = PaddingValues(0.dp),
    ) {
        if (layout == CardLayout.LIST) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                SkeletonBlock(
                    modifier = Modifier
                        .padding(start = 8.dp, top = 8.dp, bottom = 8.dp)
                        .width(96.dp)
                        .height(96.dp),
                    shape = ExpressiveShapes.mediaThumb,
                )
                CatalogSkeletonText(
                    layout = layout,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            Column {
                val thumbnailModifier = when (layout) {
                    CardLayout.COMPACT -> Modifier
                        .padding(4.dp)
                        .fillMaxWidth()
                        .height(104.dp)

                    CardLayout.GALLERY -> Modifier
                        .padding(6.dp)
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)

                    else -> Modifier
                        .padding(6.dp)
                        .fillMaxWidth()
                        .height(140.dp)
                }
                SkeletonBlock(
                    modifier = thumbnailModifier,
                    shape = ExpressiveShapes.mediaThumb,
                )
                CatalogSkeletonText(layout = layout)
            }
        }
    }
}

@Composable
private fun CatalogSkeletonText(
    layout: CardLayout,
    modifier: Modifier = Modifier,
) {
    val compact = layout == CardLayout.COMPACT
    val contentPadding = when (layout) {
        CardLayout.CLASSIC -> PaddingValues(horizontal = 10.dp, vertical = 8.dp)
        CardLayout.COMPACT -> PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        CardLayout.GALLERY -> PaddingValues(horizontal = 10.dp, vertical = 8.dp)
        CardLayout.LIST -> PaddingValues(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 4.dp)
    }
    Column(modifier = modifier.padding(contentPadding)) {
        SkeletonLine(
            modifier = Modifier.fillMaxWidth(if (compact) 0.62f else 0.72f),
            height = if (compact) 12.dp else 14.dp,
        )
        Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
        when (layout) {
            CardLayout.CLASSIC -> {
                SkeletonLine(fraction = 1f, height = 10.dp)
                Spacer(Modifier.height(4.dp))
                SkeletonLine(fraction = 0.9f, height = 10.dp)
                Spacer(Modifier.height(4.dp))
                SkeletonLine(fraction = 0.64f, height = 10.dp)
            }

            CardLayout.COMPACT -> {
                SkeletonLine(fraction = 1f, height = 9.dp)
                Spacer(Modifier.height(3.dp))
                SkeletonLine(fraction = 0.7f, height = 9.dp)
            }

            CardLayout.GALLERY -> SkeletonLine(fraction = 0.94f, height = 10.dp)
            CardLayout.LIST -> {
                SkeletonLine(fraction = 1f, height = 9.dp)
                Spacer(Modifier.height(3.dp))
                SkeletonLine(fraction = 0.78f, height = 9.dp)
            }
        }
        Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SkeletonLine(modifier = Modifier.weight(1f), height = 10.dp)
            SkeletonBlock(
                modifier = Modifier.size(if (compact) 16.dp else 18.dp),
                shape = CircleShape,
            )
        }
    }
}

/** Skeleton matching ArchivedThreadCard for every browse Card layout option. */
@Composable
fun ArchivedThreadSkeletonCard(
    layout: CardLayout,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val compact = layout == CardLayout.COMPACT
    val list = layout == CardLayout.LIST
    ExpressiveCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Loading" },
        shape = ExpressiveShapes.card,
        containerColor = scheme.surfaceContainerLow,
        contentPadding = if (list) {
            PaddingValues(0.dp)
        } else {
            PaddingValues(if (compact) 10.dp else 12.dp)
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            if (list) {
                SkeletonBlock(
                    modifier = Modifier
                        .padding(start = 12.dp, top = 12.dp)
                        .size(44.dp),
                    shape = ExpressiveShapes.iconTile,
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (list) {
                            Modifier.padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                        } else {
                            Modifier
                        },
                    ),
                verticalArrangement = Arrangement.spacedBy(
                    if (compact) 3.dp else if (list) 4.dp else 6.dp,
                ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!list) {
                        SkeletonBlock(
                            modifier = Modifier.size(width = 36.dp, height = 18.dp),
                            shape = ExpressiveShapes.pill,
                        )
                    }
                    SkeletonBlock(
                        modifier = Modifier.size(width = 56.dp, height = 18.dp),
                        shape = ExpressiveShapes.pill,
                    )
                    SkeletonBlock(
                        modifier = Modifier.size(width = 64.dp, height = 18.dp),
                        shape = ExpressiveShapes.pill,
                    )
                    Spacer(Modifier.weight(1f))
                    SkeletonBlock(
                        modifier = Modifier.size(18.dp),
                        shape = CircleShape,
                    )
                }
                SkeletonLine(
                    modifier = Modifier.fillMaxWidth(if (compact) 0.65f else 0.72f),
                    height = if (compact) 12.dp else 14.dp,
                )
                SkeletonLine(fraction = 0.96f, height = 9.dp)
                if (!compact && !list) {
                    Spacer(Modifier.height(2.dp))
                    SkeletonLine(fraction = 0.7f, height = 9.dp)
                }
                SkeletonLine(fraction = 0.82f, height = 9.dp)
            }
        }
    }
}

/** Skeleton matching WatchedThreadCard for every browse Card layout option. */
@Composable
fun WatcherThreadSkeletonCard(
    layout: CardLayout,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val compact = layout == CardLayout.COMPACT
    val list = layout == CardLayout.LIST
    ExpressiveCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Loading" },
        shape = ExpressiveShapes.card,
        containerColor = scheme.surfaceContainerLow,
        contentPadding = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            if (list) {
                SkeletonBlock(
                    modifier = Modifier
                        .padding(start = 12.dp, top = 12.dp)
                        .size(44.dp),
                    shape = ExpressiveShapes.iconTile,
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(
                        if (list) {
                            PaddingValues(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                        } else {
                            PaddingValues(if (compact) 10.dp else 14.dp)
                        },
                    ),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SkeletonLine(
                        modifier = Modifier.weight(1f),
                        height = if (compact) 12.dp else 14.dp,
                        fraction = if (compact) 0.62f else 0.72f,
                    )
                    SkeletonBlock(
                        modifier = Modifier.size(18.dp),
                        shape = CircleShape,
                    )
                }
                SkeletonLine(fraction = 0.72f, height = if (compact) 9.dp else 10.dp)
                SkeletonLine(fraction = 0.9f, height = 9.dp)
                SkeletonLine(fraction = 0.55f, height = 9.dp)
            }
        }
    }
}

@Composable
private fun SkeletonLine(
    modifier: Modifier = Modifier,
    height: Dp = 10.dp,
    fraction: Float? = null,
) {
    val widthModifier = if (fraction != null) Modifier.fillMaxWidth(fraction) else Modifier
    SkeletonBlock(
        modifier = modifier
            .then(widthModifier)
            .height(height),
        shape = ExpressiveShapes.pill,
    )
}

@Composable
private fun SkeletonBlock(
    modifier: Modifier = Modifier,
    shape: Shape,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    )
}
