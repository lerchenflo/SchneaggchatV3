package org.lerchenflo.schneaggchatv3mp.chat.data.local

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.ChatAggregate
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.MessageEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.MESSAGE_SYNC_CURSOR
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.MessageReaderEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.SyncCursorEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.relations.MessageWithReaders
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.toEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.toMessage
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.datasource.database.AppDatabase
import org.lerchenflo.schneaggchatv3mp.datasource.database.IdChangeDate
import org.lerchenflo.schneaggchatv3mp.utilities.annotations.ComboAnnotationTypes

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

    override suspend fun deleteMessage(id: String){
        deleteReadersForMessage(id)
        deleteMessageEntity(id)
    }

    override suspend fun deleteMessage(lokalPk: Long) {
        database.messageDao().deleteMessageEntityByPk(lokalPk)
    }

    override suspend fun getLastSyncedMessageVersion(): Long {
        return database.messageDao().getLastSyncedMessageVersion()
    }

    override suspend fun getMessageSyncCursor(): Long {
        return database.messageDao().getSyncCursor(MESSAGE_SYNC_CURSOR) ?: 0L
    }

    override suspend fun applySyncPage(deletedIds: List<String>, messages: List<Message>, newCursor: Long) {
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                deleteMessages(deletedIds)
                upsertMessages(messages)
                database.messageDao().upsertSyncCursor(SyncCursorEntity(MESSAGE_SYNC_CURSOR, newCursor))
            }
        }
    }

    override suspend fun deleteMessagesForGroup(groupId: String) {
        database.messageReaderDao().deleteReadersForGroupMessages(groupId)
        database.messageDao().deleteMessagesForGroup(groupId)
    }


    override fun getMessagesByUserIdFlow(userId: String, gruppe: Boolean, limit: Int): Flow<List<Message>> {
        return database.messageDao().getMessagesByUserIdFlow(userId, gruppe, limit).map { messages ->
            messages.map { it.toMessage() }
        }
    }

    override suspend fun getMessageCountSince(chatId: String, gruppe: Boolean, sinceMillis: Long): Int =
        database.messageDao().getMessageCountSince(chatId, gruppe, sinceMillis)

    override suspend fun getOldestUnreadSendDate(chatId: String, gruppe: Boolean): Long? =
        database.messageDao().getOldestUnreadSendDate(chatId, gruppe)

    override fun getImageMessagesForChatFlow(chatId: String, gruppe: Boolean): Flow<List<Message>> {
        return database.messageDao().getImageMessagesForChatFlow(chatId, gruppe).map { messages ->
            messages.map { it.toMessage() }
        }
    }

    override fun getMessagesOfTypeForChatFlow(chatId: String, gruppe: Boolean, type: MessageType): Flow<List<Message>> {
        return database.messageDao().getMessagesOfTypeForChatFlow(chatId, gruppe, type.name).map { messages ->
            messages.map { it.toMessage() }
        }
    }

    override fun getMessageCountForChatFlow(chatId: String, gruppe: Boolean): Flow<Int> =
        database.messageDao().getMessageCountForChatFlow(chatId, gruppe)

    override fun getLinkCandidateMessagesForChatFlow(chatId: String, gruppe: Boolean): Flow<List<Message>> {
        return database.messageDao().getLinkCandidateMessagesForChatFlow(chatId, gruppe).map { messages ->
            messages.map { it.toMessage() }
        }
    }

    override suspend fun getUnsentMessages() : List<Message> {
        return database.messageDao().getUnsentMessages().map {
            it.toMessage()
        }
    }

    override suspend fun getImageMessages(): List<Message> {
        return database.messageDao().getImageMessages().map {
            it.toMessage()
        }
    }

    override suspend fun getAudioMessages(): List<Message> {
        return database.messageDao().getAudioMessages().map {
            it.toMessage()
        }
    }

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

    override suspend fun updatePictureUrl(messageId: String, newUrl: String) {
        val dbMessage = database.messageDao().getMessageById(messageId)
        if (dbMessage != null) {
            database.messageDao().upsertMessageEntity(
                dbMessage.messageEntity.copy(
                    pictureUrl = newUrl
                )
            )
        }
    }

    override suspend fun markMediaExpired(messageId: String) {
        val dbMessage = database.messageDao().getMessageById(messageId)
        if (dbMessage != null) {
            database.messageDao().upsertMessageEntity(
                dbMessage.messageEntity.copy(
                    mediaExpired = true
                )
            )
        }
    }

    override suspend fun updateAudioPath(messageId: String, newPath: String) {
        val dbMessage = database.messageDao().getMessageById(messageId)
        if (dbMessage != null) {
            database.messageDao().upsertMessageEntity(
                dbMessage.messageEntity.copy(
                    audioPath = newPath
                )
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

    override fun getChatAggregatesFlow(ownId: String): Flow<List<ChatAggregate>> =
        database.messageDao().getChatAggregatesFlow(ownId)

    override fun getGroupIdsWithUnreadMentionFlow(ownId: String): Flow<Set<String>> =
        database.messageDao()
            .getGroupIdsWithUnreadMentionFlow(ownId, mentionPattern = "%" + ComboAnnotationTypes.USER.build(ownId) + "%")
            .map { it.toSet() }

    override fun getLastMessagePerChatFlow(ownId: String): Flow<List<Message>> =
        database.messageDao().getLastMessagePerChatFlow(ownId).map { entities ->
            entities.map { it.toMessage() }
        }

    override suspend fun getmessagechangeid(): List<IdChangeDate>{
        return database.messageDao().getMessageIdsWithChangeDates()
    }


    private suspend fun deleteMessageEntity(messageId: String) {
        database.messageDao().deleteMessageEntityById(messageId)
    }

    private suspend fun deleteMessageEntity(localpk: Long) {
        database.messageDao().deleteMessageEntityByPk(localpk)
    }




}