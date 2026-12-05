package org.lerchenflo.schneaggchatv3mp.chat.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.asEmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.chat.data.local.MessageLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.MessageRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity

/** Messages per backfill page (server default 50, at most 200). */
private const val BACKFILL_PAGE_SIZE = 50

/**
 * Loads a chat's older messages one page at a time, below its loaded-history edge
 * (`GET /chats/{id}/messages`, plans/E2E_ROADMAP_PLAN.md section 2.3). Used by the chat screen
 * (scrolling up) and for the first page of a chat that appears while a cursor exists. Its own
 * class so the chat sync can load first pages without depending on [OfflineFirstMessageRepository].
 */
class ChatHistoryLoader(
    private val messageLocalDataSource: MessageLocalDataSource,
    private val messageRemoteDataSource: MessageRemoteDataSource,
    private val messageHandler: MessageHandler,
) {
    // One page at a time: a second call waits and then loads below the edge the first one left
    private val loadLock = Mutex()

    /**
     * Loads one page below the stored edge of [chatId]. Nothing to do when the history is
     * complete or the chat has no edge yet (the initial load sets it).
     */
    suspend fun loadOlderMessages(chatId: String): EmptyDataResult<DataError> = loadLock.withLock {
        val ownId = SessionCache.requireLoggedIn()?.userId ?: return@withLock DataResult.Success(Unit)
        val edge = messageLocalDataSource.getHistoryEdge(chatId)
        if (edge == null || edge.complete) return@withLock DataResult.Success(Unit)

        messageRemoteDataSource.getChatMessages(chatId, beforeVersion = edge.edge, limit = BACKFILL_PAGE_SIZE)
            .trackConnectivity()
            .onSuccess { page ->
                messageHandler.applyHistoryPage(chatId, expectedEdge = edge.edge, page = page, limit = BACKFILL_PAGE_SIZE, ownId = ownId)
            }
            .asEmptyDataResult()
    }
}
