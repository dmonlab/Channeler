package com.dmonlab.channeler.data.repository

import com.dmonlab.channeler.data.fake.SampleBoards
import com.dmonlab.channeler.data.mapper.BoardMapper
import com.dmonlab.channeler.data.model.Board
import com.dmonlab.channeler.data.model.FetchResult
import com.dmonlab.channeler.data.remote.ConditionalResponseCache
import com.dmonlab.channeler.data.remote.FourChanApi
import com.dmonlab.channeler.data.remote.conditionalFetch
import com.dmonlab.channeler.data.remote.dto.BoardsResponseDto
import com.dmonlab.channeler.data.settings.AppSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Network-backed board repository with offline/first-launch fallback.
 *
 * `/boards.json` is fetched once through the shared conditional cache; until it
 * arrives (or if it fails) the curated [SampleBoards] list is served so the board
 * picker is immediately usable. Pins persist in [AppSettingsRepository] and are
 * re-applied on top of whichever board list is active, without defaults overwriting a
 * saved (including empty) user selection. When no settings repository is supplied (for
 * lightweight previews/tests), pins stay in memory.
 */
class NetworkBoardRepository(
    private val api: FourChanApi,
    private val cache: ConditionalResponseCache,
    private val scope: CoroutineScope,
    private val mapper: BoardMapper = BoardMapper(),
    private val fallbackBoards: List<Board> = SampleBoards.boards,
    private val settingsRepository: AppSettingsRepository? = null,
) : BoardRepository {

    private val localPinnedCodes = MutableStateFlow(
        fallbackBoards.filter { it.isPinned }.map { board -> normalize(board.code) }.toSet(),
    )
    private val pinnedCodes: Flow<Set<String>> = settingsRepository?.settings?.let { settings ->
        settings.map { current -> current.pinnedBoardCodes }
    } ?: localPinnedCodes
    private val remoteBoards = MutableStateFlow<List<Board>?>(null)

    override val boards: Flow<List<Board>> = combine(remoteBoards, pinnedCodes) { remote, pinned ->
        val base = remote ?: fallbackBoards
        base.map { board -> board.copy(isPinned = normalize(board.code) in pinned) }
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = fallbackBoards.map { board ->
            board.copy(isPinned = normalize(board.code) in currentPinnedCodes())
        },
    )

    init {
        scope.launch { refresh() }
    }

    override suspend fun getBoard(boardCode: String): Board? {
        val code = normalize(boardCode)
        val base = remoteBoards.value ?: fallbackBoards
        return base.firstOrNull { normalize(it.code) == code }
            ?.copy(isPinned = code in currentPinnedCodes())
    }

    override suspend fun togglePinned(boardCode: String) {
        val code = normalize(boardCode)
        if (code.isEmpty()) return
        val current = currentPinnedCodes()
        val next = if (code in current) current - code else current + code
        val settings = settingsRepository
        if (settings != null) {
            settings.setPinnedBoardCodes(next)
        } else {
            localPinnedCodes.value = next
        }
    }

    private fun currentPinnedCodes(): Set<String> =
        settingsRepository?.settings?.value?.pinnedBoardCodes ?: localPinnedCodes.value

    override suspend fun refresh(): FetchResult<Unit> {
        val result = withContext(Dispatchers.IO) {
            conditionalFetch<BoardsResponseDto, List<Board>>(
                key = BOARDS_CACHE_KEY,
                cache = cache,
                notFoundMessage = "The 4chan boards list was not found.",
                request = { ifModifiedSince -> api.getBoards(ifModifiedSince) },
                map = { dto -> dto.boards.mapNotNull { mapper.toDomain(it) } },
            )
        }
        return when (result) {
            is FetchResult.Success -> {
                if (result.data.isNotEmpty()) {
                    remoteBoards.value = result.data
                }
                FetchResult.Success(
                    data = Unit,
                    notModified = result.notModified,
                    servedFromCache = result.servedFromCache,
                )
            }

            is FetchResult.Failure -> FetchResult.Failure(error = result.error)
        }
    }

    private fun normalize(boardCode: String): String =
        boardCode.trim().trim('/').lowercase(Locale.US)

    companion object {
        private const val BOARDS_CACHE_KEY = "boards"
    }
}
