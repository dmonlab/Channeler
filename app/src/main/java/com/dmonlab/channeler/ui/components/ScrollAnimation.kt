package com.dmonlab.channeler.ui.components

import androidx.compose.foundation.lazy.LazyListState
import com.dmonlab.channeler.ui.theme.MotionSpecs

/**
 * Scrolls a lazy list to [index], jumping instantly when animation effects are disabled in
 * Settings and otherwise animating smoothly. Driven by [MotionSpecs.enabled] so list
 * navigation respects the same animation toggle as every other transition.
 */
suspend fun LazyListState.animateOrJumpToItem(
    index: Int,
    motionSpecs: MotionSpecs,
) {
    if (motionSpecs.enabled) {
        animateScrollToItem(index)
    } else {
        scrollToItem(index)
    }
}
