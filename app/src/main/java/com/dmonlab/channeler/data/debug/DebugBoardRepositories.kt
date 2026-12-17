package com.dmonlab.channeler.data.debug

import com.dmonlab.channeler.data.model.Board
import com.dmonlab.channeler.data.model.DataError
import com.dmonlab.channeler.data.model.DataErrorKind
import com.dmonlab.channeler.data.model.FetchResult
import com.dmonlab.channeler.data.remote.PostResult
import com.dmonlab.channeler.data.repository.BoardRepository
import com.dmonlab.channeler.data.repository.CatalogRepository
import com.dmonlab.channeler.data.repository.NewThreadRequest
import com.dmonlab.channeler.data.repository.PostRepository
import com.dmonlab.channeler.data.repository.ReplyRequest
import com.dmonlab.channeler.data.repository.ThreadRepository
import com.dmonlab.channeler.data.settings.AppSettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

private fun AppSettingsRepository.debugBoardActive(): Boolean =
    settings.value.debugBoardEnabled

private fun AppSettingsRepository.isDebugBoardEnabledFlow(): Flow<Boolean> =
    settings.map { it.debugBoardEnabled }

private fun AppSettingsRepository.debugBoard(): Board = Board(
    code = DebugBoard.CODE,
    name = DebugBoard.NAME,
    category = DebugBoard.CATEGORY,
    isNsfw = false,
    description = DebugBoard.DESCRIPTION,
    isPinned = DebugBoard.CODE in settings.value.pinnedBoardCodes,
)

/** Adds the opt-in local `/dbg/` board to the board picker. */
class DebugAwareBoardRepository(
    private val delegate: BoardRepository,
    private val settingsRepository: AppSettingsRepository,
) : BoardRepository {

    override val boards: Flow<List<Board>> = combine(
        delegate.boards,
        settingsRepository.settings,
    ) { boards, settings ->
        val withoutDebug = boards.filterNot { it.code.equals(DebugBoard.CODE, ignoreCase = true) }
        if (!settings.debugBoardEnabled) {
            withoutDebug
        } else {
            listOf(
                Board(
                    code = DebugBoard.CODE,
                    name = DebugBoard.NAME,
                    category = DebugBoard.CATEGORY,
                    isNsfw = false,
                    description = DebugBoard.DESCRIPTION,
                    isPinned = DebugBoard.CODE in settings.pinnedBoardCodes,
                ),
            ) + withoutDebug
        }
    }

    override suspend fun getBoard(boardCode: String): Board? {
        if (boardCode.equals(DebugBoard.CODE, ignoreCase = true) &&
            settingsRepository.settings.value.debugBoardEnabled
        ) {
            return settingsRepository.debugBoard()
        }
        return delegate.getBoard(boardCode)
    }

    override suspend fun togglePinned(boardCode: String) {
        if (boardCode.equals(DebugBoard.CODE, ignoreCase = true)) {
            if (!settingsRepository.settings.value.debugBoardEnabled) return
            val pinned = DebugBoard.CODE in settingsRepository.settings.value.pinnedBoardCodes
            settingsRepository.setBoardPinned(DebugBoard.CODE, !pinned)
            return
        }
        delegate.togglePinned(boardCode)
    }

    override suspend fun refresh(): FetchResult<Unit> = delegate.refresh()
}

/** Serves the in-memory debug catalog while enabled. */
class DebugAwareCatalogRepository(
    private val delegate: CatalogRepository,
    private val store: DebugBoardStore,
    private val settingsRepository: AppSettingsRepository,
) : CatalogRepository {

    override suspend fun getCatalog(boardCode: String): FetchResult<List<com.dmonlab.channeler.data.model.CatalogThread>> {
        if (boardCode.trim().trim('/').equals(DebugBoard.CODE, ignoreCase = true) &&
            settingsRepository.settings.value.debugBoardEnabled
        ) {
            return FetchResult.Success(store.catalogThreads())
        }
        return delegate.getCatalog(boardCode)
    }
}

/** Serves in-memory debug threads while enabled and delegates everything else. */
class DebugAwareThreadRepository(
    private val delegate: ThreadRepository,
    private val store: DebugBoardStore,
    private val settingsRepository: AppSettingsRepository,
) : ThreadRepository {

    override suspend fun getThread(
        boardCode: String,
        threadId: Long,
    ): FetchResult<com.dmonlab.channeler.data.model.ChanThread> {
        if (isDebugBoard(boardCode)) {
            val thread = store.getThread(threadId)
            return if (thread != null) {
                FetchResult.Success(thread)
            } else {
                FetchResult.Failure(
                    DataError(
                        kind = DataErrorKind.NOT_FOUND,
                        message = "Debug thread No.$threadId wasn't found.",
                        httpCode = 404,
                    ),
                )
            }
        }
        return delegate.getThread(boardCode, threadId)
    }

    override suspend fun getThreadFresh(
        boardCode: String,
        threadId: Long,
    ): FetchResult<com.dmonlab.channeler.data.model.ChanThread> =
        if (isDebugBoard(boardCode)) getThread(boardCode, threadId) else delegate.getThreadFresh(boardCode, threadId)

    private fun isDebugBoard(boardCode: String): Boolean =
        boardCode.trim().trim('/').equals(DebugBoard.CODE, ignoreCase = true) &&
            settingsRepository.settings.value.debugBoardEnabled
}

/** Accepts debug-board submissions locally without CAPTCHA, auth or network I/O. */
class DebugAwarePostRepository(
    private val delegate: PostRepository,
    private val store: DebugBoardStore,
    private val settingsRepository: AppSettingsRepository,
    private val simulatedDelayMillis: Long = 650L,
) : PostRepository {

    override suspend fun submitThread(request: NewThreadRequest): PostResult {
        if (!isDebugBoard(request.boardCode)) return delegate.submitThread(request)
        request.attachment?.file?.delete()
        delay(simulatedDelayMillis)
        val ids = store.submitThread(
            subject = request.subject,
            name = request.name,
            comment = request.comment,
        )
        return PostResult.Success(
            boardCode = DebugBoard.CODE,
            threadId = ids.threadId,
            postId = ids.postId,
        )
    }

    override suspend fun submitReply(request: ReplyRequest): PostResult {
        if (!isDebugBoard(request.boardCode)) return delegate.submitReply(request)
        request.attachment?.file?.delete()
        delay(simulatedDelayMillis)
        val ids = store.submitReply(
            threadId = request.threadId,
            name = request.name,
            comment = request.comment,
        ) ?: return PostResult.Rejected("Debug thread no longer exists.")
        return PostResult.Success(
            boardCode = DebugBoard.CODE,
            threadId = ids.threadId,
            postId = ids.postId,
        )
    }

    private fun isDebugBoard(boardCode: String): Boolean =
        boardCode.trim().trim('/').equals(DebugBoard.CODE, ignoreCase = true) &&
            settingsRepository.settings.value.debugBoardEnabled
}
