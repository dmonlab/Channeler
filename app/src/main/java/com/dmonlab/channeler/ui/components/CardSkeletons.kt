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
import com.dmonlab.channeler.data.settings.ReplyLayout
import com.dmonlab.channeler.data.settings.ThreadControlsPlacement
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppSettings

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

/** Skeleton matching the live thread screen: optional top controls, OP card and reply cards. */
@Composable
fun ThreadDetailSkeleton(
    boardCode: String,
    modifier: Modifier = Modifier,
    replyLayout: ReplyLayout = LocalAppSettings.current.replyLayoutFor(boardCode),
    showTopControls: Boolean = LocalAppSettings.current.threadControlsPlacement ==
        ThreadControlsPlacement.TOP,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showTopControls) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(2) {
                    SkeletonBlock(
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                    )
                }
                SkeletonBlock(
                    modifier = Modifier
                        .width(168.dp)
                        .height(40.dp),
                    shape = ExpressiveShapes.pill,
                )
            }
        }
        ThreadPostSkeletonCard(
            isOp = true,
            layout = ReplyLayout.CARDS,
        )
        repeat(2) {
            ThreadPostSkeletonCard(
                isOp = false,
                layout = replyLayout,
            )
        }
    }
}

@Composable
private fun ThreadPostSkeletonCard(
    isOp: Boolean,
    layout: ReplyLayout,
) {
    val scheme = MaterialTheme.colorScheme
    val compact = layout == ReplyLayout.COMPACT
    val flat = layout == ReplyLayout.FLAT || layout == ReplyLayout.MINIMAL
    val minimal = layout == ReplyLayout.MINIMAL
    val contentPadding = when (layout) {
        ReplyLayout.CARDS -> PaddingValues(12.dp)
        ReplyLayout.COMPACT -> PaddingValues(8.dp)
        ReplyLayout.FLAT -> PaddingValues(horizontal = 4.dp, vertical = 10.dp)
        ReplyLayout.MINIMAL -> PaddingValues(horizontal = 2.dp, vertical = 6.dp)
    }
    val sectionSpacing = when (layout) {
        ReplyLayout.CARDS -> 8.dp
        ReplyLayout.COMPACT -> 5.dp
        ReplyLayout.FLAT -> 8.dp
        ReplyLayout.MINIMAL -> 4.dp
    }
    val badgeSpacing = if (compact || minimal) 4.dp else 6.dp
    val textHeight = if (compact || minimal) 9.dp else 11.dp

    val content: @Composable () -> Unit = {
        ThreadPostSkeletonHeader(compact = compact || minimal)

        if (isOp) {
            Spacer(Modifier.height(sectionSpacing))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SkeletonBlock(
                    modifier = Modifier.size(width = 34.dp, height = 20.dp),
                    shape = ExpressiveShapes.pill,
                )
                SkeletonLine(
                    modifier = Modifier.width(142.dp),
                    height = 14.dp,
                )
            }

            Spacer(Modifier.height(sectionSpacing))
            SkeletonBlock(
                modifier = Modifier.size(width = 240.dp, height = 180.dp),
                shape = ExpressiveShapes.mediaThumb,
            )
            Spacer(Modifier.height(6.dp))
            SkeletonBlock(
                modifier = Modifier.size(width = 196.dp, height = 22.dp),
                shape = ExpressiveShapes.pill,
            )
        }

        Spacer(Modifier.height(sectionSpacing))
        Column(verticalArrangement = Arrangement.spacedBy(badgeSpacing)) {
            val lines = if (isOp) {
                listOf(1f, 0.96f, 0.92f, 0.68f)
            } else {
                listOf(0.96f, 0.58f)
            }
            lines.forEach { fraction ->
                SkeletonLine(
                    height = textHeight,
                    fraction = fraction,
                )
            }
        }

        if (isOp) {
            Spacer(Modifier.height(sectionSpacing))
            SkeletonLine(
                modifier = Modifier.width(126.dp),
                height = 10.dp,
            )
        }

        Spacer(Modifier.height(if (minimal) 0.dp else 2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            SkeletonBlock(
                modifier = Modifier.size(width = 84.dp, height = 32.dp),
                shape = ExpressiveShapes.pill,
            )
            SkeletonBlock(
                modifier = Modifier.size(34.dp),
                shape = CircleShape,
            )
        }
    }

    if (flat) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(scheme.outlineVariant.copy(alpha = 0.55f)),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
            ) {
                content()
            }
        }
    } else {
        ExpressiveCard(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveShapes.card,
            containerColor = if (isOp) {
                scheme.surfaceContainer
            } else {
                scheme.surfaceContainerLow
            },
            contentPadding = contentPadding,
        ) {
            content()
        }
    }
}

@Composable
private fun ThreadPostSkeletonHeader(compact: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SkeletonLine(
            modifier = Modifier.width(if (compact) 78.dp else 86.dp),
            height = if (compact) 11.dp else 13.dp,
        )
        Spacer(Modifier.weight(1f))
        SkeletonBlock(
            modifier = Modifier.size(if (compact) 18.dp else 20.dp),
            shape = CircleShape,
        )
    }
    Spacer(Modifier.height(if (compact) 2.dp else 5.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SkeletonLine(
            modifier = Modifier.width(92.dp),
            height = 10.dp,
        )
        Spacer(Modifier.weight(1f))
        SkeletonBlock(
            modifier = Modifier.size(width = 70.dp, height = 20.dp),
            shape = ExpressiveShapes.pill,
        )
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
