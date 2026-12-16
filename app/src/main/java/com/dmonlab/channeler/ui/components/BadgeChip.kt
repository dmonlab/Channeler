package com.dmonlab.channeler.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.ui.theme.ExpressiveShapes

/** Compact full-pill badge used for sticky/closed/archived/media labels. */
@Composable
fun BadgeChip(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    textStyle: TextStyle = MaterialTheme.typography.labelSmall,
    maxLines: Int = 1,
) {
    val translucentContainer = if (containerColor.alpha >= 0.999f) {
        containerColor.copy(alpha = 0.94f)
    } else {
        containerColor
    }
    Surface(
        modifier = modifier,
        shape = ExpressiveShapes.pill,
        color = translucentContainer,
        contentColor = contentColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.14f)),
        tonalElevation = 0.dp,
    ) {
        Text(
            text = text,
            style = textStyle,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

/** Sticky/closed/archived indicators shared by catalog cards and thread posts. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreadBadgeRow(
    isSticky: Boolean,
    isClosed: Boolean,
    isArchived: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!isSticky && !isClosed && !isArchived) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (isSticky) {
            BadgeChip(text = stringResource(R.string.badge_sticky))
        }
        if (isClosed) {
            BadgeChip(
                text = stringResource(R.string.badge_closed),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
        if (isArchived) {
            BadgeChip(
                text = stringResource(R.string.badge_archived),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}
