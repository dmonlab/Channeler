package com.dmonlab.channeler.ui.media

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Viewer-session-scoped mute state.
 *
 * One instance lives for the lifetime of [MediaViewerScreen] so swiping between videos
 * keeps the user's mute choice. When the viewer is dismissed the composable leaves
 * composition and the session is discarded; reopening creates a new session initialised
 * from the configured Settings default (muted or unmuted by default).
 */
class MediaMuteSession(defaultMuted: Boolean) {

    var isMuted: Boolean by mutableStateOf(defaultMuted)
        private set

    /** Flips mute and returns the new state. */
    fun toggle(): Boolean {
        isMuted = !isMuted
        return isMuted
    }

    fun updateMuted(muted: Boolean) {
        isMuted = muted
    }

    /** Re-applies the Settings default (used when a new viewer session starts). */
    fun resetToDefault(defaultMuted: Boolean) {
        isMuted = defaultMuted
    }

    /** ExoPlayer volume matching the current mute state. */
    val volume: Float get() = if (isMuted) 0f else 1f
}
