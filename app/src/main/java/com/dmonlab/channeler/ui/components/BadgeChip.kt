package com.dmonlab.channeler.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R

/** Compact pill used for sticky/closed/archived/media badges. */
@Composable
fun BadgeChip(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/** Sticky/closed/archived indicators shared by catalog cards and thread posts. */
@Composable
fun ThreadBadgeRow(
    isSticky: Boolean,
    isClosed: Boolean,
    isArchived: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!isSticky && !isClosed && !isArchived) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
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
