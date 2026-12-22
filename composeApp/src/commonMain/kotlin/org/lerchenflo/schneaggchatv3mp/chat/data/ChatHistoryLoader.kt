package org.lerchenflo.schneaggchatv3mp.chat.data

import kotlinx.coroutines.delay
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

/** Messages per page of the background load of the whole history: the server's maximum. */
private const val BACKGROUND_PAGE_SIZE = 200

/** Pause between two background pages: at most 60 of the 300 requests a minute the server allows (user, 2026-12-21). */
private const val BACKGROUND_PAGE_PAUSE_MS = 1_000L

/**
 * Loads a chat's older messages one page at a time, below its loaded-history edge
 * (`GET /chats/{id}/messages`, plans/E2E_ROADMAP_PLAN.md section 2.3). Used by the chat screen
 * (scrolling up), for the first page of a chat that appears while a cursor exists and for the
 * background load of every chat's whole history ([loadAllHistory]). Its own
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
    suspend fun loadOlderMessages(chatId: String, pageSize: Int = BACKFILL_PAGE_SIZE): EmptyDataResult<DataError> = loadLock.withLock {
        val ownId = SessionCache.requireLoggedIn()?.userId ?: return@withLock DataResult.Success(Unit)
        val edge = messageLocalDataSource.getHistoryEdge(chatId)
        if (edge == null || edge.complete) return@withLock DataResult.Success(Unit)

        messageRemoteDataSource.getChatMessages(chatId, beforeVersion = edge.edge, limit = pageSize)
            .trackConnectivity()
            .onSuccess { page ->
                messageHandler.applyHistoryPage(chatId, expectedEdge = edge.edge, page = page, limit = pageSize, ownId = ownId)
            }
            .asEmptyDataResult()
    }

    /**
     * Loads the whole history of every active chat, the chat with the newest message first, one
     * page per second (user, 2026-12-21). Stops as soon as [mayContinue] says no or a page fails;
     * each chat's edge is stored, so the next call goes on from there.
     * @return true when the history moved, so its pictures and voice messages may be missing
     */
    suspend fun loadAllHistory(mayContinue: () -> Boolean): Boolean {
        var loadedAny = false
        for (chatId in messageLocalDataSource.getChatsWithOpenHistory()) {
            var edge = messageLocalDataSource.getHistoryEdge(chatId)
            while (edge != null && !edge.complete) {
                if (!mayContinue()) return loadedAny
                if (loadOlderMessages(chatId, BACKGROUND_PAGE_SIZE) is DataResult.Error) return loadedAny
                val next = messageLocalDataSource.getHistoryEdge(chatId)
                // Unchanged: the page was not written (e.g. the chat restarted meanwhile), next chat
                if (next == edge) break
                loadedAny = true
                edge = next
                delay(BACKGROUND_PAGE_PAUSE_MS)
            }
        }
        return loadedAny
    }
}
