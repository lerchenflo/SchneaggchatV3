package org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto

import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageReader
import org.lerchenflo.schneaggchatv3mp.chat.domain.Reaction
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.MessageResponse

/**
 * Server answer -> domain, keeping what only this device knows (the `existing...` values of the stored row).
 * Keywords: message, response, server, domain, map, convert, sync
 */
fun MessageResponse.toDomainMessage(
    ownId: String,
    existingLocalPK: Long = 0L,
    existingMediaPath: String? = null,
    existingClientMessageId: String? = null,
    version: Long = 0L,
    // The stored text: MessageHandler passes what MessageContentCodec decoded
    content: String = this.content,
): Message = Message(
    localPK = existingLocalPK,
    id = messageId,
    msgType = msgType,
    content = content,
    mediaPath = existingMediaPath,
    poll = pollResponse?.toPollMessage(ownId),
    systemEvent = systemEventResponse?.toSystemEventMessage(),
    file = file,
    senderId = senderId,
    chatId = chatId,
    sendDate = sendDate.toString(),
    changeDate = lastChanged.toString(),
    deleted = deleted,
    edited = edited,
    answerId = answerId,
    sent = true,
    // A SYSTEM message (no sender) is never mine
    myMessage = senderId != null && senderId == ownId,
    // My own messages are always read, as on the pending row
    readByMe = (senderId != null && senderId == ownId) || readers.any { it.userId == ownId },
    readers = readers.map {
        MessageReader(
            readerEntryId = 0L,
            messageId = this.messageId,
            readerId = it.userId,
            readDate = it.readAt.toString(),
            openedAt = it.openedAt,
        )
    },
    reactions = reactions.map { Reaction(userId = it.userId, content = it.content, reactedAt = it.reactedAt) },
    version = version,
    createdVersion = createdVersion,
    clientMessageId = existingClientMessageId,
    mediaExpired = mediaExpired,
    viewOnce = viewOnce,
)
