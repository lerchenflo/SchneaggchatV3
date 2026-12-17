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
     * The chat writes below run their own [syncChats] outside DataSyncCoordinator's dataSyncLock,
     * and MessageHandler runs one for a message of an unknown chat, so two syncs could otherwise
     * run `/chats/sync` at the same time. This lock makes the second one wait. Nothing inside
     * [syncChats] calls [syncChats] again (a Mutex is not reentrant).
     */
    private val chatSyncLock = Mutex()

    /**
     * Updated chats are written, left ones kept read-only (LEFT), deleted ones removed. Pictures
     * and first history pages load after the lock is released.
     */
    override suspend fun syncChats(): DataResult<List<String>, DataError> {
        val ownId = SessionCache.requireLoggedIn()?.userId ?: return DataResult.Success(emptyList())
        val pictureIds = mutableListOf<String>()
        val startedIds = mutableListOf<String>()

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
                    response.data.updatedChats.forEach { chatResponse ->
                        val written = chatResponseWriter.write(chatResponse, ownId)
                        if (written.pictureChanged) pictureIds += chatResponse.id
                        if (written.historyStarted) startedIds += chatResponse.id
                    }
                    response.data.leftChats.forEach { chatResponseWriter.markLeft(it) }
                    response.data.deletedChats.forEach { chatResponseWriter.delete(it) }
                }
            }
            response.map { it.deletedChats }
        }

        if (pictureIds.isNotEmpty()) getProfilePicturesForChatIds(pictureIds)
        startedIds.forEach { chatHistoryLoader.loadOlderMessages(it) }
        return result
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

    // The writes below run their own syncChats instead of a full dataSync; the socket chatchange
    // brings the same result, the sync only makes it visible without waiting for it.

    override suspend fun changeGroupProfilePic(chatId: String, newPic: ByteArray): EmptyDataResult<DataError> =
        chatRemoteDataSource.changeGroupProfilePic(newPic, chatId).trackConnectivity()
            .onSuccess { syncChats() }
            .asEmptyDataResult()

    override suspend fun changeGroupMembers(action: ChatMemberAction, memberId: String, chatId: String): EmptyDataResult<DataError> =
        chatRemoteDataSource.changeGroupMembers(
            action = action.toNetworkChatMemberAction(),
            userId = memberId,
            chatId = chatId,
        ).trackConnectivity()
            .onSuccess { syncChats() }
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
        chatRemoteDataSource.updateChatSettings(request).trackConnectivity()
            .onSuccess { syncChats() }
            .asEmptyDataResult()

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
}
