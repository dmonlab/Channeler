package com.dmonlab.channeler.data.repository

import com.dmonlab.channeler.data.remote.ConditionalResponseCache
import com.dmonlab.channeler.data.remote.FourChanApi
import com.dmonlab.channeler.data.remote.dto.BoardsResponseDto
import com.dmonlab.channeler.data.remote.dto.BoardDto
import com.dmonlab.channeler.data.remote.dto.CatalogPageDto
import com.dmonlab.channeler.data.remote.dto.ThreadResponseDto
import com.dmonlab.channeler.data.settings.InMemorySettingsKeyValueStore
import com.dmonlab.channeler.data.settings.SharedPreferencesAppSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class NetworkBoardRepositoryTest {

    @Test
    fun pinChangesPersistAcrossFallbackRepositoryReloads() = runBlocking {
        val store = InMemorySettingsKeyValueStore()
        val settings = SharedPreferencesAppSettingsRepository(store)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val first = NetworkBoardRepository(
                api = FailingApi(),
                cache = ConditionalResponseCache(),
                scope = scope,
                settingsRepository = settings,
            )
            val initial = first.boards.first()
            assertTrue(initial.first { it.code == "g" }.isPinned)
            assertTrue(initial.first { it.code == "vg" }.isPinned)
            assertTrue(initial.first { it.code == "a" }.isPinned)
            assertFalse(initial.first { it.code == "pol" }.isPinned)

            first.togglePinned("g")
            first.togglePinned("pol")
            assertEquals(setOf("vg", "a", "pol"), settings.settings.value.pinnedBoardCodes)
            assertEquals(setOf("vg", "a", "pol"), store.stringSets["pinned_board_codes"])

            val restartedSettings = SharedPreferencesAppSettingsRepository(store)
            val restarted = NetworkBoardRepository(
                api = FailingApi(),
                cache = ConditionalResponseCache(),
                scope = scope,
                settingsRepository = restartedSettings,
            )
            val reloaded = restarted.boards.first()
            assertFalse(reloaded.first { it.code == "g" }.isPinned)
            assertTrue(reloaded.first { it.code == "pol" }.isPinned)
            assertTrue(reloaded.first { it.code == "vg" }.isPinned)
            assertTrue(reloaded.first { it.code == "a" }.isPinned)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun persistedEmptyPinSelectionIsNotOverwrittenByDefaultPinsOnRestart() = runBlocking {
        val store = InMemorySettingsKeyValueStore()
        val settings = SharedPreferencesAppSettingsRepository(store)
        settings.setBoardPinned("g", false)
        settings.setBoardPinned("vg", false)
        settings.setBoardPinned("a", false)
        assertTrue(settings.settings.value.pinnedBoardCodes.isEmpty())

        val restartedSettings = SharedPreferencesAppSettingsRepository(store)
        assertTrue(restartedSettings.settings.value.pinnedBoardCodes.isEmpty())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val repository = NetworkBoardRepository(
                api = FailingApi(),
                cache = ConditionalResponseCache(),
                scope = scope,
                settingsRepository = restartedSettings,
            )
            val boards = repository.boards.first()
            assertTrue(boards.none { it.isPinned })
            assertTrue(restartedSettings.settings.value.pinnedBoardCodes.isEmpty())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun liveBoardsApplyPersistedPinsWithoutOverwritingThem() = runBlocking {
        val store = InMemorySettingsKeyValueStore()
        val settings = SharedPreferencesAppSettingsRepository(store)
        settings.setPinnedBoardCodes(setOf("b", "pol"))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val liveApi = SuccessApi()
            val repository = NetworkBoardRepository(
                api = liveApi,
                cache = ConditionalResponseCache(),
                scope = scope,
                settingsRepository = settings,
            )
            val boards = withTimeout(5_000L) {
                repository.boards.first { list ->
                    list.any { it.name == "Live Technology" }
                }
            }
            assertFalse(boards.first { it.code == "g" }.isPinned)
            assertFalse(boards.first { it.code == "a" }.isPinned)
            assertTrue(boards.first { it.code == "b" }.isPinned)
            assertTrue(boards.first { it.code == "pol" }.isPinned)
            assertEquals(setOf("b", "pol"), settings.settings.value.pinnedBoardCodes)

            repository.togglePinned("g")
            assertEquals(setOf("b", "pol", "g"), settings.settings.value.pinnedBoardCodes)

            val restartedSettings = SharedPreferencesAppSettingsRepository(store)
            val restarted = NetworkBoardRepository(
                api = SuccessApi(),
                cache = ConditionalResponseCache(),
                scope = scope,
                settingsRepository = restartedSettings,
            )
            val reloaded = withTimeout(5_000L) {
                restarted.boards.first { list ->
                    list.any { it.name == "Live Technology" }
                }
            }
            assertTrue(reloaded.first { it.code == "g" }.isPinned)
            assertTrue(reloaded.first { it.code == "b" }.isPinned)
            assertTrue(reloaded.first { it.code == "pol" }.isPinned)
            assertFalse(reloaded.first { it.code == "a" }.isPinned)
        } finally {
            scope.cancel()
        }
    }

    private class FailingApi : FourChanApi {
        override suspend fun getBoards(ifModifiedSince: String?): Response<BoardsResponseDto> {
            throw IOException("offline")
        }

        override suspend fun getCatalog(
            board: String,
            ifModifiedSince: String?,
        ): Response<List<CatalogPageDto>> = error("unused")

        override suspend fun getThread(
            board: String,
            threadId: Long,
            ifModifiedSince: String?,
        ): Response<ThreadResponseDto> = error("unused")
    }

    private class SuccessApi : FourChanApi {
        override suspend fun getBoards(ifModifiedSince: String?): Response<BoardsResponseDto> {
            val boards = listOf(
                boardDto("g", "Live Technology"),
                boardDto("a", "Live Anime"),
                boardDto("b", "Live Random", wsBoard = 0),
                boardDto("pol", "Live Politics", wsBoard = 0),
            )
            return Response.success(BoardsResponseDto(boards = boards))
        }

        override suspend fun getCatalog(
            board: String,
            ifModifiedSince: String?,
        ): Response<List<CatalogPageDto>> = error("unused")

        override suspend fun getThread(
            board: String,
            threadId: Long,
            ifModifiedSince: String?,
        ): Response<ThreadResponseDto> = error("unused")

        private fun boardDto(code: String, title: String, wsBoard: Int = 1) = BoardDto(
            board = code,
            title = title,
            wsBoard = wsBoard,
            pages = 10,
            metaDescription = "$title description",
        )
    }
}
