package com.dmonlab.channeler.ui.components

import androidx.compose.foundation.lazy.LazyListState
import com.dmonlab.channeler.ui.theme.AnimationSettings

/** Scrolls a lazy list, jumping instantly when animation effects are disabled in Settings. */
suspend fun LazyListState.animateOrJumpToItem(
    index: Int,
    animationSettings: AnimationSettings,
) {
    if (animationSettings.enabled) {
        animateScrollToItem(index)
    } else {
        scrollToItem(index)
    }
}
