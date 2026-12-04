package org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto

import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageReader
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.Reaction
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.MessageResponse

fun MessageResponse.toDomainMessage(
    ownId: String,
    existingLocalPK: Long = 0L,
    existingPictureUrl: String? = null,
    existingAudioPath: String? = null,
    existingClientMessageId: String? = null,
    version: Long = 0L,
    // The stored text: MessageHandler passes what MessageContentCodec decoded
    content: String = this.content,
): Message = Message(
    localPK = existingLocalPK,
    id = messageId,
    msgType = msgType,
    content = content,
    pictureUrl = if (msgType == MessageType.IMAGE) existingPictureUrl else null,
    audioPath = if (msgType == MessageType.AUDIO) existingAudioPath else null,
    poll = pollResponse?.toPollMessage(ownId),
    systemEvent = systemEventResponse?.toSystemEventMessage(),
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
            readDate = it.readAt.toString()
        )
    },
    reactions = reactions.map { Reaction(userId = it.userId, content = it.content, reactedAt = it.reactedAt) },
    version = version,
    createdVersion = createdVersion,
    clientMessageId = existingClientMessageId,
    mediaExpired = mediaExpired
)
