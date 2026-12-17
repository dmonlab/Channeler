package com.dmonlab.channeler.data.navigation

import com.dmonlab.channeler.data.settings.InMemorySettingsKeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LastLocationStoreTest {
    @Test
    fun savesAndRestoresThreadLocationAcrossStoreInstances() {
        val backing = InMemorySettingsKeyValueStore()
        SharedPreferencesLastLocationStore(backing).save(
            SavedLocation(SavedLocationKind.THREAD, boardCode = "g", threadId = 9_000_000_123L),
        )

        val restored = SharedPreferencesLastLocationStore(backing).load()
        assertEquals(SavedLocationKind.THREAD, restored?.kind)
        assertEquals("g", restored?.boardCode)
        assertEquals(9_000_000_123L, restored?.threadId)
    }

    @Test
    fun invalidThreadSnapshotIsIgnoredAndClearRemovesLocation() {
        val backing = InMemorySettingsKeyValueStore()
        val store = SharedPreferencesLastLocationStore(backing)
        backing.putString("kind", SavedLocationKind.THREAD.name)
        backing.putString("board_code", "g")
        assertNull(store.load())

        store.save(SavedLocation(SavedLocationKind.ARCHIVES))
        assertEquals(SavedLocationKind.ARCHIVES, store.load()?.kind)
        store.clear()
        assertNull(store.load())
    }
}
