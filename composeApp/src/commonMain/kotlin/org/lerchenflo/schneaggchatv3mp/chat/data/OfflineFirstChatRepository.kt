package org.lerchenflo.schneaggchatv3mp.chat.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.asEmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.map
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.chat.data.local.ChatLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.ChatRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.ChatSettingsRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.ChatSyncResponse
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.toNetworkChatMemberAction
import org.lerchenflo.schneaggchatv3mp.chat.domain.Chat
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMember
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMemberAction
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.HistoryVisibility
import org.lerchenflo.schneaggchatv3mp.chat.domain.MembershipState
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.ChatResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.IdTimeStamp
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager

/**
 * [ChatRepository] on top of the local [ChatLocalDataSource] and the server via [ChatRemoteDataSource].
 * Every chat the server sends is written by [ChatResponseWriter]; a chat that starts its history
 * gets its first page through [ChatHistoryLoader].
 */
class OfflineFirstChatRepository(
    private val chatLocalDataSource: ChatLocalDataSource,
    private val chatRemoteDataSource: ChatRemoteDataSource,
    private val chatResponseWriter: ChatResponseWriter,
    private val chatHistoryLoader: ChatHistoryLoader,
    private val chatPictureDownloader: ChatPictureDownloader,
    private val pictureManager: PictureManager,
    private val loggingRepository: Logger,
) : ChatRepository {

    // ─── Reads ────────────────────────────────────────────────────────────────

    override fun getAllChatsFlow(): Flow<List<Chat>> =
        chatLocalDataSource.getAllChatsFlow()

    override fun getChatByIdFlow(chatId: String): Flow<Chat?> =
        chatLocalDataSource.getChatFlow(chatId)

    override suspend fun getChatById(chatId: String): Chat? =
        chatLocalDataSource.getChatById(chatId)

    override suspend fun getChatMembers(chatId: String): List<ChatMember> =
        chatLocalDataSource.getChatMembers(chatId)

    override suspend fun getCommonGroupChats(ownId: String, otherUserId: String): List<Chat> =
        chatLocalDataSource.getCommonGroupChats(ownId, otherUserId)

    override suspend fun getDirectChatIdForUser(userId: String): String? =
        chatLocalDataSource.getDirectChatIdForUser(userId)

    // ─── Chat sync ────────────────────────────────────────────────────────────

    /**
     * The chat writes below store their answers, and MessageHandler runs a [syncChats] for a message
     * of an unknown chat, all outside DataSyncCoordinator's dataSyncLock. This lock keeps a sync and
     * an answer from writing at the same time, so a sync answer that left the server before a change
     * can't undo it. Nothing inside the lock calls [syncChats] (a Mutex is not reentrant).
     */
    private val chatSyncLock = Mutex()

    /**
     * Updated chats are written, left ones kept read-only (LEFT), deleted ones removed. Pictures
     * and first history pages load after the lock is released.
     */
    override suspend fun syncChats(): DataResult<List<String>, DataError> {
        val ownId = SessionCache.requireLoggedIn()?.userId ?: return DataResult.Success(emptyList())
        var written = emptyMap<String, ChatWriteResult>()

        val result = chatSyncLock.withLock {
            // A LEFT chat is sent as never seen, so a rejoin always comes back in updatedChats
            val held = chatLocalDataSource.getAllChats().map { chat ->
                val timeStamp = if (chat.membershipState == MembershipState.LEFT) "0" else chat.updatedAt.toString()
                IdTimeStamp(chat.id, timeStamp)
            }

            val response = chatRemoteDataSource.chatIdSync(held).trackConnectivity()
            when (response) {
                is DataResult.Error<*> -> {
                    loggingRepository.logWarning("Chat sync error: ${response.error}")
                }
                is DataResult.Success<ChatSyncResponse> -> {
                    written = writeRows(response.data, ownId)
                }
            }
            response.map { it.deletedChats }
        }

        loadAfterWrite(written)
        return result
    }

    /**
     * Writes the chats of a sync or of a change's answer; call under [chatSyncLock]. Returns what
     * each written chat still has to load.
     */
    private suspend fun writeRows(rows: ChatSyncResponse, ownId: String): Map<String, ChatWriteResult> {
        val written = rows.updatedChats.associate { it.id to chatResponseWriter.write(it, ownId) }
        rows.leftChats.forEach { chatResponseWriter.markLeft(it) }
        rows.deletedChats.forEach { chatResponseWriter.delete(it) }
        return written
    }

    /** Pictures and first history pages of [written], after [chatSyncLock] is released. */
    private suspend fun loadAfterWrite(written: Map<String, ChatWriteResult>) {
        val pictureIds = written.filterValues { it.pictureChanged }.keys.toList()
        if (pictureIds.isNotEmpty()) getProfilePicturesForChatIds(pictureIds)
        written.filterValues { it.historyStarted }.keys.forEach { chatHistoryLoader.loadOlderMessages(it) }
    }

    override suspend fun getProfilePicturesForChatIds(chatIds: List<String>) =
        chatPictureDownloader.download(chatIds)

    /**
     * Downloads every stored GROUP chat's picture whose file is missing (on iOS after an update
     * installation, there are no more pictures). Part of the MEDIA job in DataSyncCoordinator.dataSync.
     */
    override suspend fun fetchMissingChatPictures() {
        val missingIds = chatLocalDataSource.getAllChats()
            .filter { it.type == ChatType.GROUP && !pictureManager.checkImageExists(it.profilePictureUrl) }
            .map { it.id }
        if (missingIds.isNotEmpty()) getProfilePicturesForChatIds(missingIds)
    }

    // ─── Writes ───────────────────────────────────────────────────────────────

    override suspend fun createGroup(
        name: String,
        description: String,
        memberIds: List<String>,
        profilePic: ByteArray,
        membersCanAdd: Boolean,
        historyVisibility: HistoryVisibility,
        forkedFromChatId: String?,
    ): DataResult<String, DataError> =
        chatRemoteDataSource.createGroup(
            name = name,
            description = description,
            memberIds = memberIds,
            profilePicBytes = profilePic,
            membersCanAdd = membersCanAdd,
            historyVisibility = historyVisibility,
            forkedFromChatId = forkedFromChatId,
        ).trackConnectivity()
            .onSuccess { created ->
                SessionCache.requireLoggedIn()?.userId?.let { ownId -> chatResponseWriter.writeAndLoad(created, ownId) }
            }
            .map { it.id }

    // The writes below store the chat the server answers with (the rows a chat sync would bring),
    // so the change shows without waiting for the socket chatchange.

    override suspend fun changeGroupProfilePic(chatId: String, newPic: ByteArray): EmptyDataResult<DataError> =
        chatRemoteDataSource.changeGroupProfilePic(newPic, chatId).trackConnectivity().storeChat()

    override suspend fun changeGroupMembers(action: ChatMemberAction, memberId: String, chatId: String): EmptyDataResult<DataError> =
        chatRemoteDataSource.changeGroupMembers(
            action = action.toNetworkChatMemberAction(),
            userId = memberId,
            chatId = chatId,
        ).trackConnectivity()
            .onSuccess { storeAnswer(it) }
            .asEmptyDataResult()

    override suspend fun changeGroupSettings(
        chatId: String,
        name: String?,
        description: String?,
        membersCanAdd: Boolean?,
    ): EmptyDataResult<DataError> = updateChatSettings(
        ChatSettingsRequest(chatId = chatId, name = name, description = description, membersCanAdd = membersCanAdd)
    )

    override suspend fun setMuted(chatId: String, muted: Boolean): EmptyDataResult<DataError> =
        updateChatSettings(ChatSettingsRequest(chatId = chatId, muted = muted))

    /** Pass null for [expiresAt] to clear the expiry (the group never auto-expires). */
    override suspend fun changeGroupExpiry(chatId: String, expiresAt: Long?): EmptyDataResult<DataError> = updateChatSettings(
        ChatSettingsRequest(chatId = chatId, expiresAt = expiresAt, clearExpiresAt = if (expiresAt == null) true else null)
    )

    private suspend fun updateChatSettings(request: ChatSettingsRequest): EmptyDataResult<DataError> =
        chatRemoteDataSource.updateChatSettings(request).trackConnectivity().storeChat()

    /**
     * The local delete is only an optimistic fast path (it also purges the chat's messages);
     * the server's chatchange and the next chat sync converge on the same result.
     */
    override suspend fun deleteGroup(chatId: String): EmptyDataResult<DataError> =
        chatRemoteDataSource.deleteGroup(chatId).trackConnectivity()
            .onSuccess { chatResponseWriter.delete(chatId) }
            .asEmptyDataResult()

    override suspend fun deleteLeftChat(chatId: String) {
        // Only a LEFT chat: an active one would come back with the next sync
        if (chatLocalDataSource.getChatById(chatId)?.membershipState != MembershipState.LEFT) return
        chatResponseWriter.delete(chatId)
    }

    // ─── Answers of chat changes ──────────────────────────────────────────────

    /** Stores what a change answered with: the rows a sync would bring, without a second request. */
    private suspend fun storeAnswer(rows: ChatSyncResponse) {
        val ownId = SessionCache.requireLoggedIn()?.userId ?: return
        val written = chatSyncLock.withLock { writeRows(rows, ownId) }
        loadAfterWrite(written)
    }

    /**
     * Stores the chat a picture or settings change answered with. A 404 only says that the group was
     * deleted at the same moment: one sync removes it here instead of an error.
     */
    private suspend fun DataResult<ChatResponse, DataError>.storeChat(): EmptyDataResult<DataError> {
        if (this is DataResult.Error && error is DataError.NotFound) {
            syncChats()
            return DataResult.Success(Unit)
        }
        return onSuccess { storeAnswer(ChatSyncResponse(updatedChats = listOf(it))) }.asEmptyDataResult()
    }
}
