package com.dmonlab.channeler.ui.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaMuteSessionTest {

    @Test
    fun sessionStartsFromConfiguredDefault() {
        val mutedByDefault = MediaMuteSession(defaultMuted = true)
        assertTrue(mutedByDefault.isMuted)
        assertEquals(0f, mutedByDefault.volume, 0f)

        val unmutedByDefault = MediaMuteSession(defaultMuted = false)
        assertFalse(unmutedByDefault.isMuted)
        assertEquals(1f, unmutedByDefault.volume, 0f)
    }

    @Test
    fun toggleFlipsMuteAndVolumeWithinSession() {
        val session = MediaMuteSession(defaultMuted = true)

        assertFalse(session.toggle())
        assertFalse(session.isMuted)
        assertEquals(1f, session.volume, 0f)

        assertTrue(session.toggle())
        assertTrue(session.isMuted)
        assertEquals(0f, session.volume, 0f)
    }

    @Test
    fun sameSessionStateIsSharedAcrossSwipedVideos() {
        // Simulates MediaViewerScreen holding one session while paging across videos:
        // toggling once is observed by every subsequent page in the same session.
        val session = MediaMuteSession(defaultMuted = true)
        session.toggle() // unmute on first video
        val secondVideoMuted = session.isMuted
        val thirdVideoMuted = session.isMuted
        assertFalse(secondVideoMuted)
        assertFalse(thirdVideoMuted)
        assertEquals(1f, session.volume, 0f)
    }

    @Test
    fun reopeningViewerCreatesFreshSessionFromSettingsDefault() {
        val firstSession = MediaMuteSession(defaultMuted = true)
        firstSession.toggle()
        assertFalse(firstSession.isMuted)

        // Exit + reopen with default Muted by default => reset.
        val reopenedMutedDefault = MediaMuteSession(defaultMuted = true)
        assertTrue(reopenedMutedDefault.isMuted)

        // Exit + reopen with default Unmuted by default => reset to unmuted.
        firstSession.toggle()
        assertTrue(firstSession.isMuted)
        val reopenedUnmutedDefault = MediaMuteSession(defaultMuted = false)
        assertFalse(reopenedUnmutedDefault.isMuted)
    }

    @Test
    fun resetToDefaultAndSetMuted() {
        val session = MediaMuteSession(defaultMuted = true)
        session.updateMuted(false)
        assertFalse(session.isMuted)
        session.resetToDefault(true)
        assertTrue(session.isMuted)
        session.resetToDefault(false)
        assertFalse(session.isMuted)
    }
}
