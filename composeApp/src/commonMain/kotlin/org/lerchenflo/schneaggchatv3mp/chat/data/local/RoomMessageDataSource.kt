package org.lerchenflo.schneaggchatv3mp.chat.data.local

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.ChatHistoryEdgeEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.MessageEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.MessageReaderEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.relations.MessageWithReaders
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.toEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.toMessage
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.datasource.database.AppDatabase
import org.lerchenflo.schneaggchatv3mp.datasource.database.MESSAGE_SYNC_CURSOR
import org.lerchenflo.schneaggchatv3mp.datasource.database.SyncCursorEntity

/** Keeps `IN (:ids)` queries well under SQLite's bound-parameter limit. */
private const val SQL_ID_CHUNK_SIZE = 500

class RoomMessageDataSource(
    private val database: AppDatabase,
) : MessageLocalDataSource {

    override suspend fun upsertMessage(message: Message){
        val messageWithReaders = message.toEntity()
        upsertMessageWithReaders(messageWithReaders)
    }

    override suspend fun upsertMessages(messages: List<Message>) {
        messages.chunked(SQL_ID_CHUNK_SIZE).forEach { chunk ->
            database.messageDao().upsertMessagesWithReaders(chunk.map { it.toEntity() })
        }
    }

    override suspend fun deleteMessages(ids: List<String>) {
        ids.chunked(SQL_ID_CHUNK_SIZE).forEach { chunk ->
            database.messageDao().deleteMessagesByIds(chunk)
        }
    }

    override suspend fun getMessageEntitiesByIds(ids: List<String>): List<MessageEntity> {
        return ids.chunked(SQL_ID_CHUNK_SIZE).flatMap { chunk ->
            database.messageDao().getMessageEntitiesByIds(chunk)
        }
    }

    override suspend fun getMessageEntitiesByClientMessageIds(clientMessageIds: List<String>): List<MessageEntity> {
        return clientMessageIds.chunked(SQL_ID_CHUNK_SIZE).flatMap { chunk ->
            database.messageDao().getMessageEntitiesByClientMessageIds(chunk)
        }
    }

    override suspend fun getMessageByClientMessageId(clientMessageId: String): Message? {
        return database.messageDao().getMessageEntitiesByClientMessageIds(listOf(clientMessageId))
            .firstOrNull()
            ?.toMessage()
    }

    override suspend fun deleteMessage(lokalPk: Long) {
        database.messageDao().deleteMessageEntityByPk(lokalPk)
    }

    override suspend fun getMessageSyncCursor(): Long {
        return database.syncCursorDao().getSyncCursor(MESSAGE_SYNC_CURSOR) ?: 0L
    }

    override suspend fun applySyncPage(messages: List<Message>, newCursor: Long) {
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                upsertMessages(messages)
                database.syncCursorDao().upsertSyncCursor(SyncCursorEntity(MESSAGE_SYNC_CURSOR, newCursor))
            }
        }
    }

    override suspend fun applyInitialLoad(messages: List<Message>, cursor: Long, edges: List<ChatHistoryEdgeEntity>) {
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                upsertMessages(messages)
                database.messageDao().upsertHistoryEdges(edges)
                database.syncCursorDao().upsertSyncCursor(SyncCursorEntity(MESSAGE_SYNC_CURSOR, cursor))
            }
        }
    }

    override suspend fun deleteMessagesForChat(chatId: String) {
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                database.messageReaderDao().deleteReadersForChatMessages(chatId)
                database.messageDao().deleteMessagesForChat(chatId)
            }
        }
    }

    override suspend fun getHistoryEdge(chatId: String): ChatHistoryEdgeEntity? =
        database.messageDao().getHistoryEdge(chatId)

    override fun isHistoryCompleteFlow(chatId: String): Flow<Boolean> =
        database.messageDao().isHistoryCompleteFlow(chatId).map { it == true }

    override suspend fun getChatsWithOpenHistory(): List<String> =
        database.messageDao().getChatsWithOpenHistory()

    override suspend fun isEveryActiveHistoryComplete(): Boolean =
        database.messageDao().isEveryActiveHistoryComplete()

    override suspend fun startChatHistory(chatId: String, edge: Long) {
        database.messageDao().upsertHistoryEdges(listOf(ChatHistoryEdgeEntity(chatId, edge, complete = false)))
    }

    override suspend fun restartChatHistory(chatId: String, edge: Long) {
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                database.messageReaderDao().deleteReadersForSentChatMessages(chatId)
                database.messageDao().deleteSentMessagesForChat(chatId)
                database.messageDao().upsertHistoryEdges(listOf(ChatHistoryEdgeEntity(chatId, edge, complete = false)))
            }
        }
    }

    override suspend fun applyHistoryPage(
        chatId: String,
        expectedEdge: Long,
        messages: List<Message>,
        newEdge: Long,
        complete: Boolean,
    ): Boolean = database.useWriterConnection { transactor ->
        transactor.immediateTransaction {
            if (database.messageDao().getHistoryEdge(chatId)?.edge != expectedEdge) return@immediateTransaction false
            upsertMessages(messages)
            database.messageDao().upsertHistoryEdges(listOf(ChatHistoryEdgeEntity(chatId, newEdge, complete)))
            true
        }
    }

    override fun getMessagesByChatIdFlow(chatId: String, limit: Int): Flow<List<Message>> =
        database.messageDao().getMessagesByChatIdFlow(chatId, limit).map { messages ->
            messages.map { it.toMessage() }
        }

    override suspend fun getMessageCountSince(chatId: String, sinceMillis: Long): Int =
        database.messageDao().getMessageCountSince(chatId, sinceMillis)

    override suspend fun getOldestUnreadSendDate(chatId: String): Long? =
        database.messageDao().getOldestUnreadSendDate(chatId)

    override fun getImageMessagesForChatFlow(chatId: String): Flow<List<Message>> =
        database.messageDao().getImageMessagesForChatFlow(chatId).map { messages ->
            messages.map { it.toMessage() }
        }

    override fun getMessagesOfTypeForChatFlow(chatId: String, type: MessageType): Flow<List<Message>> =
        database.messageDao().getMessagesOfTypeForChatFlow(chatId, type.name).map { messages ->
            messages.map { it.toMessage() }
        }

    override fun getMessageCountForChatFlow(chatId: String): Flow<Int> =
        database.messageDao().getMessageCountForChatFlow(chatId)

    override fun getLinkCandidateMessagesForChatFlow(chatId: String): Flow<List<Message>> =
        database.messageDao().getLinkCandidateMessagesForChatFlow(chatId).map { messages ->
            messages.map { it.toMessage() }
        }

    override suspend fun getUnsentMessages() : List<Message> {
        return database.messageDao().getUnsentMessages().map {
            it.toMessage()
        }
    }

    // Room asks again after every change of the table, most of them don't change the answer
    override fun hasUnsentMessagesFlow(): Flow<Boolean> =
        database.messageDao().hasUnsentMessagesFlow().distinctUntilChanged()

    override suspend fun getShownMessagesOfType(type: MessageType): List<Message> =
        database.messageDao().getShownMessagesOfType(type.name).map { it.toMessage() }

    override suspend fun getMediaMessageIds(): Set<String> = database.messageDao().getMediaMessageIds().toSet()

    override suspend fun getMediaMessageLocalPKs(): Set<Long> = database.messageDao().getMediaMessageLocalPKs().toSet()

    override suspend fun getMediaMessagesOfChat(chatId: String): List<Message> =
        database.messageDao().getMediaMessagesOfChat(chatId).map { it.toMessage() }

    override suspend fun getMessageById(id: String) : Message? {
        return database.messageDao().getMessageById(id)?.toMessage()
    }

    override suspend fun getMessageById(id: Long) : Message? {
        return database.messageDao().getMessageById(id)?.toMessage()
    }


    /**
     * Update a message in the database
     */
    private suspend fun upsertMessageWithReaders(message: MessageWithReaders) {
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                //Upsert the message entity without readers
                val upserted = database.messageDao().upsertMessageEntity(message.messageEntity)

                //if the readers are not empty, remove all existing an re - insert
                if (message.readers.isNotEmpty() && upserted.id != null){
                    deleteReadersForMessage(upserted.id!!)

                    val readers = message.readers.map { it.copy(messageId = upserted.id!!) }
                    insertReaders(readers)
                }
            }
        }
    }

    /**
     * Delete all readers of a message
     */
    private suspend fun deleteReadersForMessage(messageId: String){
        database.messageReaderDao().deleteReadersForMessage(messageId)
    }

    /**
     * Insert new readers for a message
     */
    private suspend fun insertReaders(readers: List<MessageReaderEntity>){
        database.messageReaderDao().upsertReaders(readers)
    }

    override suspend fun updateMediaPath(messageId: String, fileName: String) {
        val dbMessage = database.messageDao().getMessageById(messageId)
        if (dbMessage != null) {
            database.messageDao().upsertMessageEntity(
                dbMessage.messageEntity.copy(
                    mediaPath = fileName
                )
            )
        }
    }

    override suspend fun markMediaExpired(messageId: String) {
        val dbMessage = database.messageDao().getMessageById(messageId)
        if (dbMessage != null) {
            database.messageDao().upsertMessageEntity(
                // Nothing of a view-once message stays, a normal one keeps its caption
                if (dbMessage.messageEntity.viewOnce) {
                    dbMessage.messageEntity.copy(mediaExpired = true, content = "", mediaPath = null)
                } else {
                    dbMessage.messageEntity.copy(mediaExpired = true)
                }
            )
        }
    }

    override fun getUnreadChatCountFlow(): Flow<Int> = database.messageDao().getUnreadChatCountFlow()

    override fun getAllMessages(): Flow<List<Message>>{
        return database.messageDao().getAllMessagesWithReadersFlow().map { messagesWithReaders ->
            messagesWithReaders.map {
                it.toMessage()
            }
        }
    }

    override fun getLastMessagePerChatFlow(): Flow<List<Message>> =
        database.messageDao().getLastMessagePerChatFlow().map { entities ->
            entities.map { it.toMessage() }
        }





}