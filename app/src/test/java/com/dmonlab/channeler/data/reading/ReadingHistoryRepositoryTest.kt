package com.dmonlab.channeler.data.reading

import com.dmonlab.channeler.data.settings.InMemorySettingsKeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingHistoryRepositoryTest {

    private fun repository(store: InMemorySettingsKeyValueStore = InMemorySettingsKeyValueStore()) =
        SharedPreferencesReadingHistoryRepository(store)

    @Test
    fun threadKeysAreStableAndDeterministic() {
        assertEquals("g/123", ReadingHistoryRepository.threadKey("g", 123L))
        assertEquals("g/456/789", ReadingHistoryRepository.postKey("g", 456L, 789L))
        assertEquals("g/321", ReadingHistoryRepository.mediaKey("g", 321L))
    }

    @Test
    fun marksThreadsAndExposesViewedSet() {
        val repo = repository()

        assertTrue(repo.viewedThreads.value.isEmpty())

        repo.markThreadViewed("g", 1L)
        repo.markThreadViewed("pol", 2L)
        repo.markThreadViewed("g", 1L)

        assertEquals(setOf("g/1", "pol/2"), repo.viewedThreads.value)
    }

    @Test
    fun mediaViewsSkipInvalidTimAndDeduplicate() {
        val repo = repository()

        repo.markMediaViewed("g", 0L)
        repo.markMediaViewed("g", -5L)
        assertTrue(repo.viewedMedia.value.isEmpty())

        repo.markMediaViewed("g", 123L)
        repo.markMediaViewed("g", 123L)
        repo.markMediaViewed("pol", 123L)

        assertEquals(setOf("g/123", "pol/123"), repo.viewedMedia.value)
    }

    @Test
    fun marksPostsViewedIgnoringInvalidIds() {
        val repo = repository()

        repo.markPostsViewed("g", 100L, emptyList())
        assertTrue(repo.viewedPosts.value.isEmpty())

        repo.markPostsViewed("g", 100L, listOf(10L, 0L, -1L))
        repo.markPostsViewed("g", 100L, listOf(10L, 11L))

        assertEquals(setOf("g/100/10", "g/100/11"), repo.viewedPosts.value)
    }

    @Test
    fun readPositionRoundTripsAndClears() {
        val repo = repository()

        assertNull(repo.readPosition("g", 100L))

        repo.saveReadPosition("g", 100L, 42)
        assertEquals(42, repo.readPosition("g", 100L))
        assertNull(repo.readPosition("pol", 100L))

        repo.saveReadPosition("g", 100L, -7)
        assertEquals(0, repo.readPosition("g", 100L))

        repo.clearReadPosition("g", 100L)
        assertNull(repo.readPosition("g", 100L))
    }

    @Test
    fun extractsViewedPostIdsAndMediaTimsForCurrentThread() {
        assertEquals(
            setOf(10L, 11L),
            ReadingHistoryRepository.postIdsForThread(
                boardCode = "g",
                threadId = 100L,
                viewedPosts = setOf("g/100/10", "g/100/11", "g/101/12", "pol/100/13", "g/100/bad"),
            ),
        )
        assertEquals(
            setOf(321L, 654L),
            ReadingHistoryRepository.mediaTimsForBoard(
                boardCode = "g",
                viewedMedia = setOf("g/321", "g/654", "pol/321", "g/bad"),
            ),
        )
    }

    @Test
    fun viewedStateSurvivesRepositoryRecreation() {
        val store = InMemorySettingsKeyValueStore()
        repository(store).apply {
            markThreadViewed("g", 1L)
            markMediaViewed("g", 2L)
            markPostsViewed("g", 1L, listOf(3L))
            saveReadPosition("g", 1L, 9)
        }

        val reloaded = repository(store)
        assertEquals(setOf("g/1"), reloaded.viewedThreads.value)
        assertEquals(setOf("g/2"), reloaded.viewedMedia.value)
        assertEquals(setOf("g/1/3"), reloaded.viewedPosts.value)
        assertEquals(9, reloaded.readPosition("g", 1L))
    }

    @Test
    fun viewedSetsRemainDistinctBetweenBoards() {
        val repo = repository()
        repo.markThreadViewed("g", 1L)
        repo.markThreadViewed("pol", 1L)

        assertFalse(repo.viewedThreads.value.isEmpty())
        assertEquals(2, repo.viewedThreads.value.size)
    }
}
