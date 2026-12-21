package org.lerchenflo.schneaggchatv3mp.chat.data.local.entity

import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.relations.MessageWithReaders
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageReader
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType

fun MessageWithReaders.toMessage(): Message = this.messageEntity.toMessage(
    readers = this.readers.map { readerEntity ->
        readerEntity.toMessageReader()
    }
)

/**
 * Entity -> domain. [readers] defaults to empty for callers that read a message without its relation,
 * e.g. the chat selector's last message preview.
 */
fun MessageEntity.toMessage(readers: List<MessageReader> = emptyList()): Message = Message(
    localPK = this.localPK,
    id = this.id,
    msgType = this.msgType,
    content = this.content,
    poll = this.poll,
    systemEvent = this.systemEvent,
    pictureUrl = this.mediaPath.takeIf { this.msgType == MessageType.IMAGE },
    audioPath = this.mediaPath.takeIf { this.msgType == MessageType.AUDIO },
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
)

/** Domain -> entity */
fun Message.toEntity(): MessageWithReaders = MessageWithReaders(
    messageEntity = MessageEntity(
        localPK = this.localPK,
        id = this.id,
        msgType = this.msgType,
        content = this.content,
        poll = this.poll,
        systemEvent = this.systemEvent,
        mediaPath = if (this.msgType == MessageType.AUDIO) this.audioPath else this.pictureUrl,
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
    ),
    readers = this.readers.map { reader ->
        reader.toEntity()
    }
)



fun MessageReaderEntity.toMessageReader(): MessageReader = MessageReader(
    readerEntryId = this.readerEntryId,
    messageId = this.messageId,
    readerId = this.readerID,
    readDate = this.readDate
)

/** Domain -> entity */
fun MessageReader.toEntity(): MessageReaderEntity = MessageReaderEntity(
    readerEntryId = this.readerEntryId,
    messageId = this.messageId,
    readerID = this.readerId,
    readDate = this.readDate
)
