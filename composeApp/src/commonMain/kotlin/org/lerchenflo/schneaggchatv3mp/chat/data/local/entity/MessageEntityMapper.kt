package org.lerchenflo.schneaggchatv3mp.chat.data.local.entity

import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.relations.MessageWithReaders
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageReader

fun MessageWithReaders.toMessage(): Message = this.messageEntity.toMessage(
    readers = this.readers.map { readerEntity ->
        readerEntity.toMessageReader()
    }
)

/**
 * Entity -> domain. [readers] defaults to empty for callers that read a message without its relation,
 * e.g. the chat selector's last message preview.
 * Keywords: message, entity, domain, map, convert, database, row
 */
fun MessageEntity.toMessage(readers: List<MessageReader> = emptyList()): Message = Message(
    localPK = this.localPK,
    id = this.id,
    msgType = this.msgType,
    content = this.content,
    poll = this.poll,
    systemEvent = this.systemEvent,
    file = this.file,
    mediaPath = this.mediaPath,
    senderId = this.senderId,
    chatId = this.chatId,
    sendDate = if (this.sendDate == 0L) "" else this.sendDate.toString(),
    changeDate = this.updatedAt,
    deleted = this.deleted,
    edited = this.edited,
    answerId = this.answerId,
    sent = this.sent,
    minimizeMessage = this.minimizeMessage,
    senderColor = this.senderColor,
    myMessage = this.myMessage,
    readByMe = this.readByMe,
    readers = readers,
    reactions = this.reactions,
    version = this.version,
    createdVersion = this.createdVersion,
    clientMessageId = this.clientMessageId,
    mediaExpired = this.mediaExpired,
    viewOnce = this.viewOnce,
)

/**
 * Domain -> entity, with a row per reader.
 * Keywords: message, domain, entity, map, convert, database, save
 */
fun Message.toEntity(): MessageWithReaders = MessageWithReaders(
    messageEntity = MessageEntity(
        localPK = this.localPK,
        id = this.id,
        msgType = this.msgType,
        content = this.content,
        poll = this.poll,
        systemEvent = this.systemEvent,
        file = this.file,
        mediaPath = this.mediaPath,
        senderId = this.senderId,
        chatId = this.chatId,
        // Empty or malformed becomes 0, the same value the old CAST(sendDate AS INTEGER) gave it.
        sendDate = this.sendDate.toLongOrNull() ?: 0L,
        updatedAt = this.changeDate,
        deleted = this.deleted,
        edited = this.edited,
        answerId = this.answerId,
        sent = this.sent,
        myMessage = this.myMessage,
        readByMe = this.readByMe,
        reactions = this.reactions,
        version = this.version,
        createdVersion = this.createdVersion,
        clientMessageId = this.clientMessageId,
        mediaExpired = this.mediaExpired,
        viewOnce = this.viewOnce,
    ),
    readers = this.readers.map { reader ->
        reader.toEntity()
    }
)

/**
 * Entity -> domain.
 * Keywords: reader, entity, domain, map, convert, read, opened
 */
fun MessageReaderEntity.toMessageReader(): MessageReader = MessageReader(
    readerEntryId = this.readerEntryId,
    messageId = this.messageId,
    readerId = this.readerID,
    readDate = this.readDate,
    openedAt = this.openedAt,
)

/**
 * Domain -> entity.
 * Keywords: reader, domain, entity, map, convert, read, opened
 */
fun MessageReader.toEntity(): MessageReaderEntity = MessageReaderEntity(
    readerEntryId = this.readerEntryId,
    messageId = this.messageId,
    readerID = this.readerId,
    readDate = this.readDate,
    openedAt = this.openedAt,
)
