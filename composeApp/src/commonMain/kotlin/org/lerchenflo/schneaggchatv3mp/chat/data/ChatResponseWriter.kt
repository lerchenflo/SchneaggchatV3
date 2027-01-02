package org.lerchenflo.schneaggchatv3mp.chat.data

import org.lerchenflo.schneaggchatv3mp.chat.data.local.ChatLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.toChat
import org.lerchenflo.schneaggchatv3mp.chat.domain.Chat
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.MembershipState
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.ChatResponse

/**
 * What [ChatResponseWriter.write] changed that the caller has to follow up on.
 * @param pictureChanged a GROUP chat that is new or has a newer picture: download it
 * @param historyStarted a chat that is new or rejoined while a cursor exists: load its first page
 */
data class ChatWriteResult(val pictureChanged: Boolean, val historyStarted: Boolean)

/**
 * Writes the chats the server sends (`/chats/sync`, socket `chatchange`, group create, event join)
 * into the local database, so every path stores the same thing. A chat that is new here or that the
 * own user rejoined starts with an empty history (plans/E2E_ROADMAP_PLAN.md section 2.3).
 */
class ChatResponseWriter(
    private val chatLocalDataSource: ChatLocalDataSource,
    private val messageHandler: MessageHandler,
    private val userIdentityRepository: UserIdentityRepository,
    private val chatPictureDownloader: ChatPictureDownloader,
    private val chatHistoryLoader: ChatHistoryLoader,
) {

    /** [write] plus its follow-ups (picture, first history page), for a single chat (socket, create, event join). */
    suspend fun writeAndLoad(response: ChatResponse, ownId: String) {
        val written = write(response, ownId)
        if (written.pictureChanged) chatPictureDownloader.download(listOf(response.id))
        if (written.historyStarted) chatHistoryLoader.loadOlderMessages(response.id)
    }

    /**
     * Stores [response], a chat [ownId] is an ACTIVE member of. The caller follows up on the
     * result ([writeAndLoad] does it for a single chat).
     */
    suspend fun write(response: ChatResponse, ownId: String): ChatWriteResult {
        val existing = chatLocalDataSource.getChatById(response.id)
        val chat = response.toChat(ownId, existing)

        // Before the upsert: a rejoined chat must not show its old rows as ACTIVE
        val historyStarted = when {
            existing == null -> messageHandler.startChatHistory(chat.id)
            isRejoin(existing, chat, ownId) -> messageHandler.restartChatHistory(chat.id)
            else -> false
        }
        chatLocalDataSource.upsertChat(chat)
        userIdentityRepository.prefetch(chat.members.map { it.userId })

        val pictureChanged = chat.type == ChatType.GROUP &&
            (existing == null || existing.profilePicUpdatedAt < chat.profilePicUpdatedAt)
        return ChatWriteResult(pictureChanged = pictureChanged, historyStarted = historyStarted)
    }

    /**
     * The own user left or was removed: the chat stays with its history, read-only. Its unopened view-once
     * messages are emptied, the server lets nobody outside open them (user, 2027-01-02).
     * Keywords: leave, left, removed, group, read only, view once
     */
    suspend fun markLeft(chatId: String) {
        chatLocalDataSource.markChatLeft(chatId)
        messageHandler.emptyUnopenableViewOnce()
    }

    /**
     * The chat is gone for everyone (or the own user deleted the left chat): deleted with its
     * messages, edge and chat extensions, then their picture and voice files (user, 2026-12-21).
     */
    suspend fun delete(chatId: String) {
        val mediaMessages = messageHandler.mediaMessagesOfChat(chatId)
        chatLocalDataSource.deleteChat(chatId)
        messageHandler.deleteMediaFiles(mediaMessages)
    }

    /** Back after leaving (also while offline): the own join date changed, or the chat was LEFT. */
    private fun isRejoin(existing: Chat, chat: Chat, ownId: String): Boolean =
        existing.membershipState == MembershipState.LEFT ||
            existing.ownJoinDate(ownId) != chat.ownJoinDate(ownId)

    private fun Chat.ownJoinDate(ownId: String): Long? = members.firstOrNull { it.userId == ownId }?.joinDate
}
