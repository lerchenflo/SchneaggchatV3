package org.lerchenflo.schneaggchatv3mp.chat.data.local

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.ChatHistoryEdgeEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.MessageEntity
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType

/**
 * Local (Room) storage for messages and their readers.
 */
interface MessageLocalDataSource {

    suspend fun upsertMessage(message: Message)

    /**
     * Upsert a whole batch of messages in one transaction. Preferred over looping [upsertMessage]
     * whenever more than one message lands at once (sync pages) - one transaction means one
     * invalidation instead of one per message.
     */
    suspend fun upsertMessages(messages: List<Message>)

    /** Batch counterpart of [deleteMessage], readers included, in one transaction per chunk. */
    suspend fun deleteMessages(ids: List<String>)

    suspend fun getMessageEntitiesByIds(ids: List<String>): List<MessageEntity>

    suspend fun getMessageEntitiesByClientMessageIds(clientMessageIds: List<String>): List<MessageEntity>

    /** Single-item lookup for MessageHandler - see [getMessageEntitiesByClientMessageIds]. */
    suspend fun getMessageByClientMessageId(clientMessageId: String): Message?

    suspend fun deleteMessage(lokalPk: Long)

    /** The stored `/messages/sync` cursor, 0 before the first page was written. */
    suspend fun getMessageSyncCursor(): Long

    /**
     * Writes one `/messages/sync` page and its cursor in one transaction: [messages] upserted
     * (deletions are tombstone rows), the cursor set to [newCursor]. A crash mid-page leaves the
     * old cursor, so the page is fetched again.
     */
    suspend fun applySyncPage(messages: List<Message>, newCursor: Long)

    /**
     * Writes the initial load (`/messages/initial`, empty database) in one transaction: the
     * messages, the first cursor and the loaded-history edge of every chat.
     */
    suspend fun applyInitialLoad(messages: List<Message>, cursor: Long, edges: List<ChatHistoryEdgeEntity>)

    suspend fun deleteMessagesForChat(chatId: String)

    // ─── Loaded history per chat (see ChatHistoryEdgeEntity) ───────────────────

    suspend fun getHistoryEdge(chatId: String): ChatHistoryEdgeEntity?

    /** True once nothing older is left to load; false while unknown (no edge yet). */
    fun isHistoryCompleteFlow(chatId: String): Flow<Boolean>

    /** Active chats with older history still to load, the chat with the newest message first. */
    suspend fun getChatsWithOpenHistory(): List<String>

    /** True when every active chat's history is fully loaded; a chat without an edge counts as not loaded. */
    suspend fun isEveryActiveHistoryComplete(): Boolean

    /** A chat that appears while a cursor exists (new or joined): its history starts at [edge]. */
    suspend fun startChatHistory(chatId: String, edge: Long)

    /**
     * A rejoin: the chat starts fresh at [edge]. Its server rows and their readers are deleted in
     * the same transaction; pending sends stay.
     */
    suspend fun restartChatHistory(chatId: String, edge: Long)

    /**
     * One page of older messages (backfill) and the chat's new edge in one transaction, only if the
     * stored edge is still [expectedEdge] (else a rejoin or delete happened while it loaded and the
     * page is dropped).
     * @return true when the page was written
     */
    suspend fun applyHistoryPage(chatId: String, expectedEdge: Long, messages: List<Message>, newEdge: Long, complete: Boolean): Boolean

    /** The newest [limit] shown messages of one chat, newest first, readers included. */
    fun getMessagesByChatIdFlow(chatId: String, limit: Int): Flow<List<Message>>

    /** Number of messages in one chat sent at or after [sinceMillis]. */
    suspend fun getMessageCountSince(chatId: String, sinceMillis: Long): Int

    /** Send date (epoch millis) of the oldest unread message in one chat, null when all are read. */
    suspend fun getOldestUnreadSendDate(chatId: String): Long?

    /** Every image shared in one chat, newest first, without readers. */
    fun getImageMessagesForChatFlow(chatId: String): Flow<List<Message>>

    /** Messages of one type in one chat, newest first, without readers. */
    fun getMessagesOfTypeForChatFlow(chatId: String, type: MessageType): Flow<List<Message>>

    /** Number of messages in one chat, all types. */
    fun getMessageCountForChatFlow(chatId: String): Flow<Int>

    /** Messages of one chat that might carry a url, newest first, without readers. */
    fun getLinkCandidateMessagesForChatFlow(chatId: String): Flow<List<Message>>

    suspend fun getUnsentMessages(): List<Message>

    /** True while at least one message is not sent yet. */
    fun hasUnsentMessagesFlow(): Flow<Boolean>

    /**
     * The messages of [type] the user can see, in the chats the own user is still in.
     * Keywords: messages, type, media, pictures, voice, files, shown
     */
    suspend fun getShownMessagesOfType(type: MessageType): List<Message>

    /** Ids of the picture, voice and file messages that are not deleted. */
    suspend fun getMediaMessageIds(): Set<String>

    /** Local numbers of every picture, voice and file message (an unsent one's file is named by it). */
    suspend fun getMediaMessageLocalPKs(): Set<Long>

    /** Every picture, voice and file message of one chat, whatever its state. */
    suspend fun getMediaMessagesOfChat(chatId: String): List<Message>

    /**
     * View-once messages with content nobody can open any more: sent before [sentBefore] (epoch ms), or received
     * in a group the own user left. Without readers.
     * Keywords: view once, unopened, old, left, group, expired
     */
    suspend fun getUnopenableViewOnceMessages(sentBefore: Long): List<Message>

    suspend fun getMessageById(id: String): Message?

    suspend fun getMessageById(id: Long): Message?

    /**
     * The picture, voice or sent file of the message is on this device now, under [fileName].
     * @return false when no message may have it any more: the row is gone, deleted or an opened view-once message
     * Keywords: media, file, path, name, link, store
     */
    suspend fun updateMediaPath(messageId: String, fileName: String): Boolean

    /**
     * The server deleted the message's media file: it is never downloaded again. Nothing of a view-once message
     * stays in the row, its file has to be deleted by the caller.
     * Keywords: media, expired, gone, view once, deleted
     */
    suspend fun markMediaExpired(messageId: String)

    /** Chats with at least one unread message, counted in SQL for the nav bar badge. */
    fun getUnreadChatCountFlow(): Flow<Int>

    fun getAllMessages(): Flow<List<Message>>

    /** The newest shown message of every chat, one row per chat, without readers. */
    fun getLastMessagePerChatFlow(): Flow<List<Message>>

}
