package com.dmonlab.channeler.data.debug

import com.dmonlab.channeler.data.model.Board
import com.dmonlab.channeler.data.model.CatalogThread
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.FetchResult
import com.dmonlab.channeler.data.remote.FourChanUrls
import com.dmonlab.channeler.data.remote.PostResult
import com.dmonlab.channeler.data.repository.BoardRepository
import com.dmonlab.channeler.data.repository.CatalogRepository
import com.dmonlab.channeler.data.repository.NewThreadRequest
import com.dmonlab.channeler.data.repository.PostRepository
import com.dmonlab.channeler.data.repository.ReplyRequest
import com.dmonlab.channeler.data.repository.ThreadRepository
import com.dmonlab.channeler.data.settings.InMemorySettingsKeyValueStore
import com.dmonlab.channeler.data.settings.SharedPreferencesAppSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DebugBoardTest {

    private class EmptyBoardRepository : BoardRepository {
        override val boards: Flow<List<Board>> = flowOf(emptyList())
        override suspend fun getBoard(boardCode: String): Board? = null
        override suspend fun togglePinned(boardCode: String) = Unit
    }

    private class NoopCatalogRepository : CatalogRepository {
        override suspend fun getCatalog(boardCode: String): FetchResult<List<CatalogThread>> =
            FetchResult.Success(emptyList())
    }

    private class NoopThreadRepository : ThreadRepository {
        override suspend fun getThread(boardCode: String, threadId: Long): FetchResult<ChanThread> =
            FetchResult.Failure(com.dmonlab.channeler.data.model.DataError(com.dmonlab.channeler.data.model.DataErrorKind.NOT_FOUND, "not found"))
    }

    private class RecordingPostRepository : PostRepository {
        var calls = 0
        override suspend fun submitThread(request: NewThreadRequest): PostResult {
            calls++
            return PostResult.Rejected("should not reach network")
        }

        override suspend fun submitReply(request: ReplyRequest): PostResult {
            calls++
            return PostResult.Rejected("should not reach network")
        }
    }

    @Test
    fun debugBoardIsOnlyVisibleWhenEnabledAndPersistsSetting() = runTest {
        val store = InMemorySettingsKeyValueStore()
        val settings = SharedPreferencesAppSettingsRepository(store)
        val boards = DebugAwareBoardRepository(EmptyBoardRepository(), settings)
        assertNull(boards.getBoard("dbg"))

        settings.setDebugBoardEnabled(true)
        assertEquals("dbg", boards.getBoard("dbg")?.code)
        assertTrue(
            SharedPreferencesAppSettingsRepository(store).settings.value.debugBoardEnabled,
        )

        settings.setDebugBoardEnabled(false)
        assertFalse(settings.settings.value.debugBoardEnabled)
        assertNull(boards.getBoard("dbg"))
    }

    @Test
    fun debugBoardSeedsAspectRatioTestThreadsWithExpectedRanges() {
        val store = DebugBoardStore()
        val within = store.getThread(900_101L)!!
        val outside = store.getThread(900_201L)!!

        val withinRatios = within.posts.mapNotNull { post ->
            post.attachment?.let { attachment ->
                attachment.width!!.toFloat() / attachment.height!!
            }
        }
        assertTrue(withinRatios.isNotEmpty())
        assertTrue(withinRatios.all { it in 0.4f..2.5f })
        assertTrue(withinRatios.any { it == 0.4f })
        assertTrue(withinRatios.any { it == 2.5f })
        assertEquals(within.posts.size, withinRatios.size)

        val outsideRatios = outside.posts.mapNotNull { post ->
            post.attachment?.let { attachment ->
                attachment.width!!.toFloat() / attachment.height!!
            }
        }
        assertTrue(outsideRatios.isNotEmpty())
        assertTrue(outsideRatios.all { it < 0.4f || it > 2.5f })
        assertEquals(outside.posts.size, outsideRatios.size)

        val attachment = within.op.attachment!!
        assertTrue(
            FourChanUrls.thumbnailUrl("dbg", attachment).startsWith("file:///android_asset/debug/"),
        )
        assertEquals(
            FourChanUrls.thumbnailUrl("dbg", attachment),
            FourChanUrls.mediaUrl("dbg", attachment),
        )
        assertTrue(FourChanUrls.thumbnailUrl("g", attachment).startsWith("https://"))
    }

    @Test
    fun postingToDebugBoardCreatesThreadsAndRepliesLocally() = runTest {
        val settings = SharedPreferencesAppSettingsRepository(InMemorySettingsKeyValueStore())
        settings.setDebugBoardEnabled(true)
        val store = DebugBoardStore()
        val networkPosts = RecordingPostRepository()
        val posts = DebugAwarePostRepository(networkPosts, store, settings, simulatedDelayMillis = 0L)
        val threads = DebugAwareThreadRepository(NoopThreadRepository(), store, settings)
        val catalogs = DebugAwareCatalogRepository(NoopCatalogRepository(), store, settings)

        val created = posts.submitThread(
            NewThreadRequest(boardCode = "dbg", subject = "Test", comment = "Hello from test"),
        )
        assertTrue(created is PostResult.Success)
        val threadId = (created as PostResult.Success).threadId
        assertEquals(0, networkPosts.calls)
        assertEquals(threadId, catalogs.getCatalog("dbg").let { (it as FetchResult.Success).data.first().threadId })

        val reply = posts.submitReply(
            ReplyRequest(boardCode = "dbg", threadId = threadId, comment = "A reply"),
        )
        assertTrue(reply is PostResult.Success)
        val fetched = threads.getThreadFresh("dbg", threadId) as FetchResult.Success
        assertEquals(2, fetched.data.posts.size)
        assertEquals("A reply", fetched.data.replies.single().parsedComment.plainText)
        assertEquals(0, networkPosts.calls)
    }
}
