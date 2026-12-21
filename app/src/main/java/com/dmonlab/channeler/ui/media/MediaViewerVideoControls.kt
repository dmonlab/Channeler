package com.dmonlab.channeler.ui.media

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.ui.components.formatDuration
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.FrostedSurface
import com.dmonlab.channeler.ui.theme.LocalAppTextStyles

/**
 * Playback state published by the active video page so the viewer's bottom control bar
 * can stay anchored to the viewport instead of being attached to a scrolling page.
 *
 * Only the active page publishes; preloaded neighbor pages stay quiet. The bar therefore
 * stays visually static during a swipe and switches its contents to the new video once
 * the pager settles.
 */
@Stable
class MediaVideoControlsState {

    var source: String? by mutableStateOf(null)
        private set
    var isPlaying: Boolean by mutableStateOf(false)
        private set
    var hasError: Boolean by mutableStateOf(false)
        private set
    var positionMs: Long by mutableStateOf(0L)
        private set
    var durationMs: Long by mutableStateOf(0L)
        private set
    var isScrubbing: Boolean by mutableStateOf(false)
        private set
    var scrubPositionMs: Long by mutableStateOf(0L)
        private set

    private var onTogglePlay: () -> Unit = {}
    private var onRetry: () -> Unit = {}
    private var onScrubStart: (Long) -> Unit = {}
    private var onScrubMove: (Long) -> Unit = {}
    private var onScrubFinish: (Long) -> Unit = {}

    fun publish(
        source: String,
        isPlaying: Boolean,
        hasError: Boolean,
        positionMs: Long,
        durationMs: Long,
        isScrubbing: Boolean,
        scrubPositionMs: Long,
        onTogglePlay: () -> Unit,
        onRetry: () -> Unit,
        onScrubStart: (Long) -> Unit,
        onScrubMove: (Long) -> Unit,
        onScrubFinish: (Long) -> Unit,
    ) {
        this.source = source
        this.isPlaying = isPlaying
        this.hasError = hasError
        this.positionMs = positionMs
        this.durationMs = durationMs
        this.isScrubbing = isScrubbing
        this.scrubPositionMs = scrubPositionMs
        this.onTogglePlay = onTogglePlay
        this.onRetry = onRetry
        this.onScrubStart = onScrubStart
        this.onScrubMove = onScrubMove
        this.onScrubFinish = onScrubFinish
    }

    fun togglePlay() {
        if (hasError) onRetry() else onTogglePlay()
    }

    fun retry() = onRetry()

    fun onScrubValueChange(valueMs: Long) {
        val target = valueMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
        if (!isScrubbing) {
            isScrubbing = true
            scrubPositionMs = target
            positionMs = target
            onScrubStart(target)
        } else {
            scrubPositionMs = target
            positionMs = target
            onScrubMove(target)
        }
    }

    fun onScrubFinished() {
        val target = scrubPositionMs
        onScrubFinish(target)
        positionMs = target
        isScrubbing = false
    }
}

/**
 * Viewport-anchored video controls: play/pause, scrubber, and mute toggle.
 *
 * This is rendered above the pager by the viewer rather than inside each video page, so
 * only the media content scrolls under a fixed control surface during a swipe.
 */
@Composable
internal fun MediaVideoControlsOverlay(
    state: MediaVideoControlsState,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val styles = LocalAppTextStyles.current
    val scheme = MaterialTheme.colorScheme
    val displayedPosition = if (state.isScrubbing) state.scrubPositionMs else state.positionMs
    val durationMs = state.durationMs

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                mediaViewerSafeInsets().only(
                    WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                ),
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        FrostedSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveShapes.cardLarge,
            containerColor = scheme.surfaceContainerHigh,
            contentColor = scheme.onSurface,
            borderColor = null,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                // Two rows keep play/pause, time and mute readable and unclipped even
                // at the largest UI scale / font-size settings.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { state.togglePlay() }) {
                        Icon(
                            imageVector = if (state.isPlaying) {
                                MediaIcons.Pause
                            } else {
                                Icons.Filled.PlayArrow
                            },
                            contentDescription = stringResource(
                                if (state.isPlaying) {
                                    R.string.media_viewer_pause
                                } else {
                                    R.string.media_viewer_play
                                },
                            ),
                            tint = scheme.onSurface,
                        )
                    }
                    Text(
                        text = "${formatDuration(displayedPosition)} / " +
                            formatDuration(durationMs),
                        style = styles.metadata,
                        color = scheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onToggleMute) {
                        Icon(
                            imageVector = if (isMuted) {
                                MediaIcons.VolumeOff
                            } else {
                                MediaIcons.VolumeUp
                            },
                            contentDescription = stringResource(
                                if (isMuted) {
                                    R.string.media_viewer_unmute
                                } else {
                                    R.string.media_viewer_mute
                                },
                            ),
                            tint = scheme.onSurface,
                        )
                    }
                }
                val sliderValue = displayedPosition.coerceIn(
                    0L,
                    durationMs.coerceAtLeast(0L),
                ).toFloat()
                val sliderRange = 0f..durationMs.coerceAtLeast(1L).toFloat()
                val sliderState = remember(sliderRange) {
                    SliderState(value = sliderValue, steps = 0, trackRange = sliderRange)
                }
                sliderState.value = sliderValue
                Slider(
                    state = sliderState,
                    onValueChange = { value ->
                        state.onScrubValueChange(value.toLong())
                    },
                    onValueChangeFinished = { state.onScrubFinished() },
                    enabled = durationMs > 0L,
                    colors = SliderDefaults.colors(
                        thumbColor = scheme.primary,
                        activeTrackColor = scheme.primary,
                        inactiveTrackColor = scheme.surfaceContainerHighest,
                        disabledThumbColor = scheme.onSurface.copy(alpha = 0.38f),
                        disabledActiveTrackColor = scheme.primary.copy(alpha = 0.38f),
                        disabledInactiveTrackColor = scheme.surfaceContainerHighest.copy(alpha = 0.6f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                )
            }
        }
    }
}
