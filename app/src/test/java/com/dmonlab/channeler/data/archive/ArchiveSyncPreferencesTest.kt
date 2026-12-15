package com.dmonlab.channeler.data.archive

import com.dmonlab.channeler.data.settings.InMemorySettingsKeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchiveSyncPreferencesTest {

    @Test
    fun defaultsMatchMilestone5BehaviourPlusNewOptions() {
        val prefs = SharedPreferencesArchiveSyncPreferences(InMemorySettingsKeyValueStore())
        assertFalse(prefs.wifiOnly.value)
        assertEquals(30, prefs.syncIntervalMinutes.value)
        assertTrue(prefs.backgroundSyncEnabled.value)
        assertEquals(100, prefs.maxArchivedThreads.value)
        assertTrue(prefs.saveAttachmentMedia.value)
    }

    @Test
    fun intervalRespectsWorkManagerFifteenMinuteFloor() {
        val prefs = SharedPreferencesArchiveSyncPreferences(InMemorySettingsKeyValueStore())

        prefs.setSyncIntervalMinutes(5)
        assertEquals(15, prefs.syncIntervalMinutes.value)

        prefs.setSyncIntervalMinutes(0)
        assertEquals(15, prefs.syncIntervalMinutes.value)

        prefs.setSyncIntervalMinutes(-30)
        assertEquals(15, prefs.syncIntervalMinutes.value)

        prefs.setSyncIntervalMinutes(120)
        assertEquals(120, prefs.syncIntervalMinutes.value)
        assertEquals(15, SharedPreferencesArchiveSyncPreferences.sanitizeInterval(1))
    }

    @Test
    fun maxArchivedThreadsSanitizationAndUnlimitedZero() {
        val prefs = SharedPreferencesArchiveSyncPreferences(InMemorySettingsKeyValueStore())

        prefs.setMaxArchivedThreads(25)
        assertEquals(25, prefs.maxArchivedThreads.value)

        // Zero means unlimited and is preserved.
        prefs.setMaxArchivedThreads(0)
        assertEquals(0, prefs.maxArchivedThreads.value)

        // Negative values fall back to the default limit.
        prefs.setMaxArchivedThreads(-10)
        assertEquals(
            SharedPreferencesArchiveSyncPreferences.DEFAULT_MAX_ARCHIVED_THREADS,
            prefs.maxArchivedThreads.value,
        )
        assertEquals(
            SharedPreferencesArchiveSyncPreferences.MAX_MAX_ARCHIVED_THREADS,
            SharedPreferencesArchiveSyncPreferences.sanitizeMaxArchivedThreads(1_000_000),
        )
    }

    @Test
    fun allArchiveOptionsPersistAcrossRestarts() {
        val store = InMemorySettingsKeyValueStore()
        val prefs = SharedPreferencesArchiveSyncPreferences(store)

        prefs.setWifiOnly(true)
        prefs.setSyncIntervalMinutes(60)
        prefs.setBackgroundSyncEnabled(false)
        prefs.setMaxArchivedThreads(50)
        prefs.setSaveAttachmentMedia(false)

        val restarted = SharedPreferencesArchiveSyncPreferences(store)
        assertTrue(restarted.wifiOnly.value)
        assertEquals(60, restarted.syncIntervalMinutes.value)
        assertFalse(restarted.backgroundSyncEnabled.value)
        assertEquals(50, restarted.maxArchivedThreads.value)
        assertFalse(restarted.saveAttachmentMedia.value)
    }
}
