package org.lerchenflo.schneaggchatv3mp.chat.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lerchenflo.schneaggchatv3mp.chat.data.local.MessageLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.toMessage
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.MessageSyncResponse
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.toDomainMessage
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.Reaction
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.MessageResponse
import org.lerchenflo.schneaggchatv3mp.utilities.format.getCurrentTimeMillisLong
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.DecodedNotification

/**
 * @param message the message as it is stored now (or as it would be, when [applied] is false)
 * @param previous the stored message before this change, null when there was none
 * @param applied false when nothing was written (the stored copy is as new or newer, or there was no row to update)
 */
data class InboundResult(val message: Message, val previous: Message?, val applied: Boolean)

/**
 * What [MessageHandler.applyPush] found, for the push banner.
 * @param alreadyStored the message (for a reaction: the message reacted to) was stored before this push
 * @param text the decoded text of a TEXT push; null for other types, for reactions and when the message was stored already
 */
data class PushResult(val alreadyStored: Boolean, val text: String?)

/**
 * The one door for message data in both directions: every server message or push is stored here,
 * and every outgoing text is encoded here. The only caller of [MessageContentCodec].
 *
 * Every server message goes through one merge rule: find the stored row (server id, then
 * `clientMessageId`), keep the stored row when its `version` is as new or newer, else build the
 * row with [toDomainMessage], the real `version` and the text from [codec]. Lookup and write run
 * under one lock, so sync pages, socket frames and HTTP answers never interleave between them.
 * Rows that never came from the server (pending send, push row) have version 0 and always lose.
 */
class MessageHandler(
    private val messageLocalDataSource: MessageLocalDataSource,
    private val codec: MessageContentCodec,
) {
    private val writeLock = Mutex()

    /** The text that leaves the client in a send, an edit or a stuck-edit retry. */
    suspend fun encodeOutgoing(text: String, receiverId: String, isGroup: Boolean): String =
        codec.encode(text, receiverId, isGroup)

    /**
     * One page of `/messages/sync`: deletions, updates and the new cursor in one transaction.
     * The rows are looked up in two batch queries, so `previous` carries no readers here.
     */
    suspend fun applySyncPage(page: MessageSyncResponse, ownId: String): List<InboundResult> = writeLock.withLock {
        val updates = page.updatedMessages.sortedBy { it.version }
        val storedById = messageLocalDataSource
            .getMessageEntitiesByIds(updates.map { it.messageId })
            .associateBy { it.id }
        // An own message can arrive here before the send's own answer: merge onto the pending row
        val storedByClientMessageId = messageLocalDataSource
            .getMessageEntitiesByClientMessageIds(
                updates.filter { storedById[it.messageId] == null }.mapNotNull { it.clientMessageId }
            )
            .associateBy { it.clientMessageId }

        val results = updates.map { response ->
            val stored = storedById[response.messageId]
                ?: response.clientMessageId?.let { storedByClientMessageId[it] }
            merge(response, stored?.toMessage(), ownId)
        }
        messageLocalDataSource.applySyncPage(
            deletedIds = page.deletedMessages,
            messages = results.filter { it.applied }.map { it.message },
            newCursor = page.newVersion,
        )
        results
    }

    /** A message that arrived on the socket. */
    suspend fun applySocket(response: MessageResponse, ownId: String): InboundResult = writeLock.withLock {
        merge(response, findStored(response), ownId).also { store(it) }
    }

    /**
     * The server's answer to a send. [pendingLocalPK] is the row that was sent; it is the stored
     * row when neither the server id nor the `clientMessageId` is stored yet.
     */
    suspend fun applySendResponse(response: MessageResponse, ownId: String, pendingLocalPK: Long): InboundResult = writeLock.withLock {
        val stored = findStored(response) ?: messageLocalDataSource.getMessageById(pendingLocalPK)
        val merged = merge(response, stored, ownId)
        val result = if (merged.message.clientMessageId == null) {
            merged.copy(message = merged.message.copy(clientMessageId = response.clientMessageId))
        } else {
            merged
        }
        result.also { store(it) }
    }

    /**
     * The server's answer to an edit, a reaction or a poll change. Never creates a row: a message
     * deleted in the meantime must not come back through the answer to an own change.
     */
    suspend fun applyWriteResponse(response: MessageResponse, ownId: String): InboundResult = writeLock.withLock {
        val stored = findStored(response)
            ?: return@withLock InboundResult(build(response, null, ownId), previous = null, applied = false)
        merge(response, stored, ownId).also { store(it) }
    }

    suspend fun delete(messageIds: List<String>) = writeLock.withLock {
        messageLocalDataSource.deleteMessages(messageIds)
    }

    /**
     * Stores a provisional row for a pushed TEXT message, or applies a pushed reaction to a stored
     * message. Never overwrites a stored row; the next sync replaces the provisional row with the
     * real one (readers, reactions, version).
     */
    suspend fun applyPush(push: DecodedNotification.Message): PushResult = writeLock.withLock {
        val stored = messageLocalDataSource.getMessageById(push.msgId)
        if (push.reaction) {
            if (stored != null) applyPushReaction(stored, push)
            return@withLock PushResult(alreadyStored = stored != null, text = null)
        }
        if (stored != null) return@withLock PushResult(alreadyStored = true, text = null)

        // Only TEXT pushes carry enough for a useful row - IMAGE/AUDIO/POLL wait for the sync and
        // the media fetch instead of flashing an empty bubble.
        val text = if (push.messageType == MessageType.TEXT) codec.decodePush(push) else null
        if (text != null) messageLocalDataSource.upsertMessage(provisionalMessage(push, text))
        PushResult(alreadyStored = false, text = text)
    }

    private fun provisionalMessage(push: DecodedNotification.Message, text: String): Message {
        val sendDate = (push.sendDate.takeIf { it > 0L } ?: getCurrentTimeMillisLong()).toString()
        return Message(
            id = push.msgId,
            msgType = MessageType.TEXT,
            content = text,
            senderId = push.senderId,
            // A group chat is identified by groupId, not the push's receiverId (the recipient user)
            receiverId = if (push.groupMessage) push.groupId else push.receiverId,
            groupMessage = push.groupMessage,
            answerId = push.answerId.ifBlank { null },
            sendDate = sendDate,
            changeDate = sendDate,
            sent = true,
            myMessage = false,
            readByMe = false,
            readers = emptyList(),
            reactions = emptyList(),
            version = 0L,
        )
    }

    /** A pushed reaction changes a stored message only, it never creates one. */
    private suspend fun applyPushReaction(stored: Message, push: DecodedNotification.Message) {
        val emoji = push.content.ifBlank { return }

        messageLocalDataSource.upsertMessage(
            stored.copy(
                reactions = stored.reactions.filterNot { it.userId == push.senderId } +
                    Reaction(userId = push.senderId, content = emoji, reactedAt = getCurrentTimeMillisLong())
            )
        )
    }

    private suspend fun findStored(response: MessageResponse): Message? =
        messageLocalDataSource.getMessageById(response.messageId)
            ?: response.clientMessageId?.let { messageLocalDataSource.getMessageByClientMessageId(it) }

    /** The merge rule: the stored row wins when its version is as new or newer. */
    private suspend fun merge(response: MessageResponse, stored: Message?, ownId: String): InboundResult {
        if (stored != null && stored.version > 0 && stored.version >= response.version) {
            return InboundResult(message = stored, previous = stored, applied = false)
        }
        return InboundResult(build(response, stored, ownId), previous = stored, applied = true)
    }

    private suspend fun build(response: MessageResponse, stored: Message?, ownId: String): Message =
        response.toDomainMessage(
            ownId = ownId,
            existingLocalPK = stored?.localPK ?: 0L,
            existingPictureUrl = stored?.pictureUrl,
            existingAudioPath = stored?.audioPath,
            existingClientMessageId = stored?.clientMessageId,
            version = response.version,
            content = codec.decode(response, stored),
        )

    private suspend fun store(result: InboundResult) {
        if (result.applied) messageLocalDataSource.upsertMessage(result.message)
    }
}
