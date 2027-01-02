package org.lerchenflo.schneaggchatv3mp.chat.data

import io.github.lerchenflo.voicemessages.VoiceMessageFiles
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lerchenflo.schneaggchatv3mp.PICTURE_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.SENTFILE_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.VOICEMSG_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.chat.data.local.ChatLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.MessageLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.ChatHistoryEdgeEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.toMessage
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.InitialMessagesResponse
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.MessageSyncResponse
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.toDomainMessage
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.MembershipState
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.Reaction
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.MessageResponse
import org.lerchenflo.schneaggchatv3mp.utilities.format.getCurrentTimeMillisLong
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.DecodedNotification
import kotlin.random.Random
import kotlin.time.Duration.Companion.days

/**
 * @param message the message as it is stored now (or as it would be, when [applied] is false)
 * @param previous the stored message before this change, null when there was none
 * @param applied false when nothing was written (the stored copy is as new or newer, or there was no row to update)
 */
data class InboundResult(val message: Message, val previous: Message?, val applied: Boolean) {
    /**
     * This change turned a view-once picture into a normal one and its file is not here any more: it has to be
     * loaded again, on every device that opened it.
     */
    val isKeptPictureToLoad: Boolean
        get() = applied && previous?.viewOnce == true && !message.viewOnce && message.isPicture() &&
            !message.deleted && message.mediaPath.isNullOrEmpty()
}

/**
 * What [MessageHandler.applyPush] found, for the push banner.
 * @param alreadyStored the message (for a reaction: the message reacted to) was stored before this push
 * @param text the decoded text or caption of the push; null without one, for reactions and when the message was stored already
 */
data class PushResult(val alreadyStored: Boolean, val text: String?)

/** Messages per chat in `/messages/initial` (server value); fewer for a chat = its whole history. */
private const val INITIAL_MESSAGES_PER_CHAT = 100

/**
 * The one door for message data in both directions: every server message or push is stored here,
 * and every outgoing text is encoded here. The only caller of [MessageContentCodec].
 *
 * Every server message goes through one merge rule: find the stored row (server id, then
 * `clientMessageId`), keep the stored row when its `version` is as new or newer, else build the
 * row with [toDomainMessage], the real `version` and the text from [codec]. Lookup and write run
 * under one lock, so sync pages, socket frames and HTTP answers never interleave between them.
 * Rows that never came from the server (pending send, push row) have version 0 and always lose.
 * A deleted message is a tombstone row (stored hidden, its media file deleted), so an older copy
 * can never bring it back. A view-once message loses its text and file here once it was opened.
 *
 * Rows of a chat this device does not know trigger one `/chats/sync` first (outside the lock: the
 * chat sync writes history edges through this handler); rows of a chat still unknown are dropped,
 * the chat's backfill brings them once it appears. History edges (plans/E2E_ROADMAP_PLAN.md
 * section 2.3) are written under the same lock, so no sync page lands between reading the cursor
 * and setting an edge.
 *
 * @param chatRepository lazy: the chat sync itself writes through this handler
 */
class MessageHandler(
    private val messageLocalDataSource: MessageLocalDataSource,
    private val chatLocalDataSource: ChatLocalDataSource,
    private val codec: MessageContentCodec,
    private val pictureManager: PictureManager,
    private val voiceFiles: VoiceMessageFiles,
    private val chatRepository: Lazy<ChatRepository>,
) {
    private val writeLock = Mutex()

    /** The text that leaves the client in a send, an edit or a stuck-edit retry. */
    suspend fun encodeOutgoing(text: String, chatId: String): String =
        codec.encode(text, chatId)

    /**
     * The text or caption in the server's answer to opening a view-once message. It is never stored, see [build].
     * Empty when there is none, or when the own user opened the message more than an hour ago.
     * Keywords: view once, opened, text, caption, decode, answer
     */
    suspend fun openedText(response: MessageResponse): String = codec.decode(response, stored = null)

    // ─── Server rows ──────────────────────────────────────────────────────────

    /**
     * One page of `/messages/sync`: the rows and the new cursor in one transaction.
     * The rows are looked up in two batch queries, so `previous` carries no readers here.
     * Keywords: sync, page, messages, rows, cursor, store
     */
    suspend fun applySyncPage(page: MessageSyncResponse, ownId: String): List<InboundResult> {
        val known = knownChatIds(page.updatedMessages.map { it.chatId })
        emptyUnopenableViewOnce()
        return writeLock.withLock {
            val results = mergeAll(page.updatedMessages.filter { it.chatId in known }, ownId)
            val applied = results.filter { it.applied }.map { it.message }
            messageLocalDataSource.applySyncPage(applied, newCursor = page.newVersion)
            deleteMediaOfGoneMessages(applied)
            results
        }
    }

    /**
     * `/messages/initial` (empty database): the rows, the first cursor and the history edge of
     * every ACTIVE chat in one transaction. A chat with fewer rows than the server sends per chat
     * has its whole history here. A chat without rows starts above the cursor like a chat that
     * appears later ([startChatHistory]): it may have been written between the server building
     * the answer and this call (chat sync, `chatchange`), or joined after the server read the
     * cursor, so its older messages still come from the backfill (an empty page marks it complete).
     */
    suspend fun applyInitialLoad(response: InitialMessagesResponse, ownId: String) {
        val known = knownChatIds(response.messages.map { it.chatId })
        writeLock.withLock {
            val rows = response.messages.filter { it.chatId in known }
            val applied = mergeAll(rows, ownId).filter { it.applied }.map { it.message }
            val rowsByChat = rows.groupBy { it.chatId }
            val edges = chatLocalDataSource.getAllChats()
                .filter { it.membershipState == MembershipState.ACTIVE }
                .map { chat ->
                    val chatRows = rowsByChat[chat.id].orEmpty()
                    if (chatRows.isEmpty()) {
                        ChatHistoryEdgeEntity(chatId = chat.id, edge = response.cursor + 1, complete = false)
                    } else {
                        ChatHistoryEdgeEntity(
                            chatId = chat.id,
                            edge = chatRows.minOf { it.createdVersion },
                            complete = chatRows.size < INITIAL_MESSAGES_PER_CHAT,
                        )
                    }
                }
            messageLocalDataSource.applyInitialLoad(applied, cursor = response.cursor, edges = edges)
        }
    }

    /**
     * One backfill page of [chatId] (`GET /chats/{id}/messages`), requested below [expectedEdge]
     * with [limit]. Written only if the stored edge is still [expectedEdge] (else a rejoin or delete
     * happened while it loaded).
     * @return true when the page was written
     */
    suspend fun applyHistoryPage(
        chatId: String,
        expectedEdge: Long,
        page: List<MessageResponse>,
        limit: Int,
        ownId: String,
    ): Boolean = writeLock.withLock {
        val rows = page.filter { it.chatId == chatId }
        val applied = mergeAll(rows, ownId).filter { it.applied }.map { it.message }
        val written = messageLocalDataSource.applyHistoryPage(
            chatId = chatId,
            expectedEdge = expectedEdge,
            messages = applied,
            newEdge = rows.minOfOrNull { it.createdVersion } ?: expectedEdge,
            complete = page.size < limit,
        )
        if (written) deleteMediaOfGoneMessages(applied)
        written
    }

    /**
     * A message that arrived on the socket.
     * @return null when its chat is unknown even after a chat sync (the row is dropped)
     */
    suspend fun applySocket(response: MessageResponse, ownId: String): InboundResult? {
        if (response.chatId !in knownChatIds(listOf(response.chatId))) return null
        return writeLock.withLock {
            merge(response, findStored(response), ownId).also { store(it) }
        }
    }

    /**
     * Many rows from the socket at once (`messageschange`: read receipts, tombstones, kept pictures).
     * @return only the rows that changed something
     * Keywords: socket, batch, messages, apply, store, changes
     */
    suspend fun applySocketBatch(responses: List<MessageResponse>, ownId: String): List<InboundResult> {
        val known = knownChatIds(responses.map { it.chatId })
        return writeLock.withLock {
            val results = mergeAll(responses.filter { it.chatId in known }, ownId).filter { it.applied }
            val applied = results.map { it.message }
            messageLocalDataSource.upsertMessages(applied)
            deleteMediaOfGoneMessages(applied)
            results
        }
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
     * The server's answer to an edit, a delete (the tombstone), a reaction or a poll change. Never
     * creates a row: a message deleted in the meantime must not come back through the answer to an
     * own change.
     */
    suspend fun applyWriteResponse(response: MessageResponse, ownId: String): InboundResult = writeLock.withLock {
        val stored = findStored(response)
            ?: return@withLock InboundResult(build(response, null, ownId), previous = null, applied = false)
        merge(response, stored, ownId).also { store(it) }
    }

    // ─── History edges ────────────────────────────────────────────────────────

    /**
     * A chat that appears while a cursor exists (new or joined): its history starts above the
     * cursor, everything newer comes from the sync.
     * @return true when its first backfill page should load now; false before the initial load
     * (that one sets every edge)
     */
    suspend fun startChatHistory(chatId: String): Boolean = writeLock.withLock {
        val cursor = messageLocalDataSource.getMessageSyncCursor()
        if (cursor == 0L) return@withLock false
        messageLocalDataSource.startChatHistory(chatId, edge = cursor + 1)
        true
    }

    /**
     * A rejoin: the chat starts fresh like a new one. Its server rows are deleted, pending sends stay.
     * @return true when its first backfill page should load now
     */
    suspend fun restartChatHistory(chatId: String): Boolean = writeLock.withLock {
        val cursor = messageLocalDataSource.getMessageSyncCursor()
        messageLocalDataSource.restartChatHistory(chatId, edge = cursor + 1)
        cursor != 0L
    }

    // ─── Push ─────────────────────────────────────────────────────────────────

    /**
     * Stores a provisional row for a pushed TEXT message, or applies a pushed reaction to a stored
     * message. Never overwrites a stored row; the next sync replaces the provisional row with the
     * real one (readers, reactions, version). A push of a chat this device does not know yet stores
     * nothing (no chat sync here, the banner must not wait); the text is still decoded for it.
     * Keywords: push, apply, message, reaction, store, provisional, banner
     */
    suspend fun applyPush(push: DecodedNotification.Message): PushResult = writeLock.withLock {
        val stored = messageLocalDataSource.getMessageById(push.msgId)
        if (push.reaction) {
            if (stored != null) applyPushReaction(stored, push)
            return@withLock PushResult(alreadyStored = stored != null, text = null)
        }
        if (stored != null) return@withLock PushResult(alreadyStored = true, text = null)

        val text = codec.decodePush(push)
        val knownChatId = push.chatId?.takeIf { chatLocalDataSource.getChatById(it) != null }
        // Only TEXT pushes carry enough for a useful row - the other types wait for the sync and the
        // media fetch instead of flashing an empty bubble.
        if (push.messageType == MessageType.TEXT && text != null && knownChatId != null) messageLocalDataSource.upsertMessage(provisionalMessage(push, knownChatId, text))
        PushResult(alreadyStored = false, text = text)
    }

    private fun provisionalMessage(push: DecodedNotification.Message, chatId: String, text: String): Message {
        val sendDate = (push.sendDate.takeIf { it > 0L } ?: getCurrentTimeMillisLong()).toString()
        return Message(
            id = push.msgId,
            msgType = MessageType.TEXT,
            content = text,
            senderId = push.senderId,
            chatId = chatId,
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

    // ─── Merge ────────────────────────────────────────────────────────────────

    /** The ids among [chatIds] this device knows; unknown ones trigger one `/chats/sync` first. Never under [writeLock]. */
    private suspend fun knownChatIds(chatIds: Collection<String>): Set<String> {
        val ids = chatIds.toSet()
        if (chatLocalDataSource.getUnknownChatIds(ids).isEmpty()) return ids
        chatRepository.value.syncChats()
        return ids - chatLocalDataSource.getUnknownChatIds(ids)
    }

    /** [merge] for many rows, oldest version first, with two batch lookups. */
    private suspend fun mergeAll(responses: List<MessageResponse>, ownId: String): List<InboundResult> {
        val updates = responses.sortedBy { it.version }
        val storedById = messageLocalDataSource
            .getMessageEntitiesByIds(updates.map { it.messageId })
            .associateBy { it.id }
        // An own message can arrive here before the send's own answer: merge onto the pending row
        val storedByClientMessageId = messageLocalDataSource
            .getMessageEntitiesByClientMessageIds(
                updates.filter { storedById[it.messageId] == null }.mapNotNull { it.clientMessageId }
            )
            .associateBy { it.clientMessageId }

        return updates.map { response ->
            val stored = storedById[response.messageId]
                ?: response.clientMessageId?.let { storedByClientMessageId[it] }
            merge(response, stored?.toMessage(), ownId)
        }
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

    /**
     * The row to store for [response]. A tombstone keeps no text and no media path, and neither does a
     * view-once message the own user opened (on any device) or the server deleted. The text of somebody else's
     * view-once message is not stored before it is opened either: it would be in a backup of this device
     * (user, 2027-01-02). It comes with the answer to opening it, see [openedText].
     * Keywords: message, build, row, tombstone, view once, opened, text, backup
     */
    private suspend fun build(response: MessageResponse, stored: Message?, ownId: String): Message {
        val openedByMe = response.viewOnce && response.readers.any { it.userId == ownId && it.openedAt != null }
        val gone = response.deleted || openedByMe || (response.viewOnce && response.mediaExpired)
        val textHidden = response.viewOnce && response.senderId != ownId
        return response.toDomainMessage(
            ownId = ownId,
            existingLocalPK = stored?.localPK ?: 0L,
            existingMediaPath = if (gone) null else stored?.mediaPath ?: mediaFileOnDevice(response.messageId, response.msgType),
            existingClientMessageId = stored?.clientMessageId,
            version = response.version,
            content = if (gone || textHidden) "" else codec.decode(response, stored),
        ).apply { if (openedByMe) mediaExpired = true }
    }

    private suspend fun store(result: InboundResult) {
        if (!result.applied) return
        messageLocalDataSource.upsertMessage(result.message)
        deleteMediaOfGoneMessages(listOf(result.message))
    }

    /**
     * The picture, voice or sent file of message [messageId] when it is on this device under the message's
     * own name, else null. A message whose link was lost (an older app update wiped the database, the
     * message was loaded again) gets its file back this way, without a download and without a
     * second gallery copy.
     * Keywords: media, file, picture, voice, stored, exists, link, device
     */
    fun mediaFileOnDevice(messageId: String, type: MessageType): String? = when (type) {
        MessageType.IMAGE -> (messageId + PICTURE_FILE_NAME).takeIf { pictureManager.checkImageExists(it) }
        MessageType.AUDIO -> (messageId + VOICEMSG_FILE_NAME).takeIf { voiceFiles.exists(it) }
        MessageType.FILE -> (messageId + SENTFILE_FILE_NAME).takeIf { voiceFiles.exists(it) }
        else -> null
    }

    /**
     * Deletes the picture, voice and sent files no message on this device uses any more (user,
     * 2026-12-21): left by an older wipe, a rejoin, a deleted message or an app killed mid-write.
     * Only when every active chat's history is loaded, else the file of a message still to load
     * would go. Files are listed before the messages are read: a message gets its row (and id)
     * before its file, so a file that is just arriving always finds its message. A sent file can load
     * for minutes: its `unfinished_` part stays as long as its message exists, the next try replaces it.
     * @return the number of deleted files
     * Keywords: sweep, stray, unused, media, files, delete, cleanup, storage
     */
    suspend fun deleteStrayMediaFiles(): Int = writeLock.withLock {
        val pictures = pictureManager.storedPictureNames()
        val voiceMessages = voiceFiles.fileNames()
        val sentFiles = voiceFiles.forSentFiles().fileNames()
        val ids = messageLocalDataSource.getMediaMessageIds()
        val localPKs = messageLocalDataSource.getMediaMessageLocalPKs()
        pictures.filter { isStrayMediaFile(it, PICTURE_FILE_NAME, ids, localPKs) }.count { pictureManager.deletePicture(it) } +
            voiceMessages.filter { isStrayMediaFile(it, VOICEMSG_FILE_NAME, ids, localPKs) }.count { voiceFiles.delete(it) } +
            sentFiles.filter { isStrayMediaFile(it.removePrefix(UNFINISHED_PREFIX), SENTFILE_FILE_NAME, ids, localPKs) }.count { voiceFiles.delete(it) }
    }

    /**
     * Empties the view-once messages nobody can open any more and deletes their files: older than
     * [VIEW_ONCE_KEPT], or received in a group the own user left. Normally the server tells that they are gone,
     * but it sends nothing for a left group.
     * Keywords: view once, unopened, empty, expired, left, group, delete, files
     */
    suspend fun emptyUnopenableViewOnce() = writeLock.withLock {
        val sentBefore = getCurrentTimeMillisLong() - VIEW_ONCE_KEPT.inWholeMilliseconds
        val messages = messageLocalDataSource.getUnopenableViewOnceMessages(sentBefore)
        messages.forEach { message -> message.id?.let { messageLocalDataSource.markMediaExpired(it) } }
        deleteMediaFiles(messages)
    }

    /** A chat's picture, voice and file messages: read before the chat is deleted, for [deleteMediaFiles] after it. */
    suspend fun mediaMessagesOfChat(chatId: String): List<Message> = messageLocalDataSource.getMediaMessagesOfChat(chatId)

    /**
     * The picture, voice or sent file of a deleted message leaves the device with it, as does that of a
     * view-once message once it was opened.
     * Keywords: delete, media, file, tombstone, view once, opened
     */
    private suspend fun deleteMediaOfGoneMessages(messages: List<Message>) =
        deleteMediaFiles(messages.filter { it.deleted || it.isViewOnceGone })

    /**
     * The picture, voice and sent files of these sent messages leave the device: the one stored under the
     * message's id, and the one it had while it was unsent, when the app was killed before that was renamed.
     * Keywords: delete, media, files, picture, voice, message, storage
     */
    suspend fun deleteMediaFiles(messages: List<Message>) {
        messages.forEach { message ->
            val id = message.id ?: return@forEach
            listOf(id, "$UNSENT_MEDIA_PREFIX${message.localPK}").forEach { name ->
                when (message.msgType) {
                    MessageType.IMAGE -> pictureManager.deletePicture(name + PICTURE_FILE_NAME)
                    MessageType.AUDIO -> voiceFiles.delete(name + VOICEMSG_FILE_NAME)
                    MessageType.FILE -> voiceFiles.delete(name + SENTFILE_FILE_NAME)
                    else -> Unit
                }
            }
        }
    }

    /**
     * Deletes the files of opened view-once messages that an app killed while showing them left behind. Unlike
     * [deleteStrayMediaFiles] it needs no message, so it runs at every app start.
     * Keywords: delete, leftover, opened, view once, files, app start, crash
     */
    suspend fun deleteLeftoverOpenedFiles() {
        pictureManager.storedPictureNames().filter(::isLeftoverOpenedFile).forEach { pictureManager.deletePicture(it) }
        (voiceFiles.fileNames() + voiceFiles.forSentFiles().fileNames()).filter(::isLeftoverOpenedFile).forEach { voiceFiles.delete(it) }
    }
}

/**
 * The same folder as the voice messages, but listing and clearing only the sent files in it. Saving,
 * finding and deleting one file by its name works with either of the two.
 * Keywords: sent file, files, storage, folder, list, delete all
 */
internal fun VoiceMessageFiles.forSentFiles(): VoiceMessageFiles = VoiceMessageFiles(directory, SENTFILE_FILE_NAME)

/** The server deletes an unopened view-once message after 5 days; one day more for a clock that is a bit off. */
private val VIEW_ONCE_KEPT = 6.days

/** Name start of an unsent message's file, followed by its local number (OfflineFirstMessageRepository). */
internal const val UNSENT_MEDIA_PREFIX = "unsent_"

/** Name start of a picked file's copy until its message takes it over, see [PICKED_MEDIA_PREFIX]. */
private const val PICKED_PREFIX = "picked_"

/**
 * [PICKED_PREFIX] plus a number that is new at every app start: a copy with another number was left by an
 * app killed between copying and sending, so the sweep may delete it.
 */
internal val PICKED_MEDIA_PREFIX = "$PICKED_PREFIX${Random.nextLong().toULong()}_"

/** Name start of an opened view-once message's file while it is shown, see [OPENED_MEDIA_PREFIX]. */
private const val OPENED_PREFIX = "opened_"

/**
 * [OPENED_PREFIX] plus a number that is new at every app start: a file with another number was left by an
 * app killed while it was shown, so the sweep may delete it.
 */
internal val OPENED_MEDIA_PREFIX = "$OPENED_PREFIX${Random.nextLong().toULong()}_"

/** Name start of a file still being written (PictureManager, VoiceMessageFiles); left over by an app kill. */
private const val UNFINISHED_PREFIX = "unfinished_"

/** Server message ids are MongoDB ObjectIds, 24 hex digits; a recording (`<epoch ms>_voicemsg.m4a`) never matches. */
private val SERVER_MESSAGE_ID = Regex("[0-9a-fA-F]{24}")

/**
 * Whether the stored file [name] belongs to no message any more: a half-written `unfinished_` file,
 * `<server id>[suffix]` without a not-deleted message of that id, `unsent_<local number>[suffix]`
 * without a message of that number, or from before this app start a picked file's copy or the file of an
 * opened view-once message. Every other name
 * (recording, profile picture) stays.
 * Keywords: stray, leftover, file, media, sweep, unused, message
 */
internal fun isStrayMediaFile(name: String, suffix: String, messageIds: Set<String>, localPKs: Set<Long>): Boolean {
    if (name.startsWith(UNFINISHED_PREFIX)) return true
    if (!name.endsWith(suffix)) return false
    val key = name.removeSuffix(suffix)
    return when {
        key.startsWith(UNSENT_MEDIA_PREFIX) -> key.removePrefix(UNSENT_MEDIA_PREFIX).toLongOrNull()?.let { it !in localPKs } ?: false
        key.startsWith(PICKED_PREFIX) -> !key.startsWith(PICKED_MEDIA_PREFIX)
        key.startsWith(OPENED_PREFIX) -> isLeftoverOpenedFile(key)
        SERVER_MESSAGE_ID.matches(key) -> key !in messageIds
        else -> false
    }
}

/**
 * Whether [name] is the file of a view-once message opened before this app start, also a half-written one.
 * Keywords: leftover, opened, view once, file, stray, name
 */
private fun isLeftoverOpenedFile(name: String): Boolean =
    name.removePrefix(UNFINISHED_PREFIX).let { it.startsWith(OPENED_PREFIX) && !it.startsWith(OPENED_MEDIA_PREFIX) }
