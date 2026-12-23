package com.dmonlab.channeler.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ConditionalResponseCacheTest {

    @Test
    fun evictsLeastRecentlyUsedEntriesAtCapacity() {
        val cache = ConditionalResponseCache(maxEntries = 2)

        cache.put("a", "Mon", "value-a", storedAtMillis = 1L)
        cache.put("b", "Tue", "value-b", storedAtMillis = 2L)
        // Touch "a" so "b" becomes least recently used.
        assertEquals("value-a", cache.get("a")?.value)

        cache.put("c", "Wed", "value-c", storedAtMillis = 3L)

        assertEquals(2, cache.size())
        assertNotNull(cache.get("a"))
        assertNull(cache.get("b"))
        assertNotNull(cache.get("c"))
    }

    @Test
    fun removeAndClearShrinkCache() {
        val cache = ConditionalResponseCache(maxEntries = 4)
        cache.put("a", null, 1)
        cache.put("b", null, 2)

        cache.remove("a")
        assertNull(cache.get("a"))
        assertEquals(1, cache.size())

        cache.clear()
        assertEquals(0, cache.size())
        assertNull(cache.get("b"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveMaxEntries() {
        ConditionalResponseCache(maxEntries = 0)
    }
}
