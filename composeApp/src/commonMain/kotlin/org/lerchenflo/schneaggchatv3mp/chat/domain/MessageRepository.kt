package org.lerchenflo.schneaggchatv3mp.chat.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.io.RawSource
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.DecodedNotification

/** Largest file a message can carry, in bytes; the server answers 413 above it. */
const val MAX_SENT_FILE_BYTES = 25L * 1024 * 1024

/**
 * Messages: reads come from the local database, edits, deletes, reactions and poll votes go to
 * the server first. Sends are stored locally first and queued while they can't be delivered.
 * Write calls return their error, the caller maps it to UI.
 */
interface MessageRepository {

    // ─── Reads (local database) ───────────────────────────────────────────────

    /**
     * The newest [limit] shown messages of one chat, newest first, readers included. Shown = not
     * deleted and inside the loaded history (see [loadOlderMessages]), plus local rows.
     */
    fun getMessagesByChatIdFlow(chatId: String, limit: Int): Flow<List<Message>>

    /** Number of messages in one chat sent at or after [sinceMillis]. */
    suspend fun getMessageCountSince(chatId: String, sinceMillis: Long): Int

    /** Send date (epoch millis) of the oldest unread message in one chat, null when all are read. */
    suspend fun getOldestUnreadSendDate(chatId: String): Long?

    suspend fun getMessageById(id: String): Message?

    /** The stored messages with these server ids, without readers. Unknown ids are skipped. */
    suspend fun getMessagesByIds(ids: List<String>): List<Message>

    /** Every image shared in one chat, newest first, without readers. */
    fun getImageMessagesForChatFlow(chatId: String): Flow<List<Message>>

    /** Messages of one type in one chat, newest first, without readers. */
    fun getMessagesOfTypeForChatFlow(chatId: String, type: MessageType): Flow<List<Message>>

    /** Number of messages in one chat, all types. */
    fun getMessageCountForChatFlow(chatId: String): Flow<Int>

    /** Messages of one chat that might carry a url, newest first, without readers and without view-once ones. */
    fun getLinkCandidateMessagesForChatFlow(chatId: String): Flow<List<Message>>

    // ─── Media ────────────────────────────────────────────────────────────────

    /** Downloads the pictures of these image messages and stores their local paths. */
    suspend fun getPicturesForMessageIds(ids: List<String>)

    /** Downloads the voice recordings of these audio messages and stores their file names. */
    suspend fun getAudiosForMessageIds(ids: List<String>)

    /**
     * Downloads the files of these file messages, one after the other, and stores their file names. Can
     * take minutes: call it where nothing waits for it.
     * Keywords: download, files, messages, storage, media
     */
    suspend fun getFilesForMessageIds(ids: List<String>)

    /**
     * The files uploading or downloading right now, with the finished part from 0 to 1 in steps of a percent.
     * The key is the message's id, for an unsent message its [Message.mediaPath].
     */
    val fileProgress: StateFlow<Map<String, Float>>

    /**
     * Downloads the file of every stored image, voice and file message that is missing on this device. Returns
     * without waiting for the files of file messages, they can take minutes.
     * Keywords: missing, media, download, pictures, voice, files
     */
    suspend fun fetchMissingMessageMedia()

    // ─── View once ────────────────────────────────────────────────────────────

    /**
     * Opens a [Message.viewOnce] message of somebody else: loads its file if it is missing, tells the server,
     * and only then gives its content out. Needs a connection; on an error it stays unopened. From then on the
     * stored message is empty on every own device, so only the returned copy still has the text and the file:
     * hand it to [closeViewOnce] when it is no longer shown.
     * @param stillWanted asked right before the server is told, loading can take long: false leaves the message unopened
     * @return the message with its content, null when it was opened or deleted already or is not [stillWanted]
     * Keywords: open, view once, content, show, picture, voice, text
     */
    suspend fun openViewOnce(messageId: String, stillWanted: () -> Boolean): DataResult<Message?, DataError>

    /**
     * Deletes the files of [opened] messages that [openViewOnce] returned. Returns at once, runs in the app
     * scope, so a closing screen can call it.
     * Keywords: close, view once, delete, file, vanish
     */
    fun closeViewOnce(opened: Collection<Message>)

    /**
     * Turns the opened view-once picture [messageId] of somebody else into a normal picture for everybody in the
     * chat, and loads it again. Needs a connection.
     * @return false when it can't be kept any more: deleted, or opened more than an hour ago
     * Keywords: keep, view once, picture, chat, save, normal
     */
    suspend fun keepViewOncePicture(messageId: String): DataResult<Boolean, DataError>

    /**
     * Notes that the own user heard the voice message [messageId] to its end, also offline. Does nothing for any
     * other message: an own or view-once one, one heard before, or an id that is not in the database.
     * Keywords: voice, audio, heard, played, finished, mark, offline
     */
    suspend fun markHeard(messageId: String)

    // ─── Cleanup ──────────────────────────────────────────────────────────────

    /** Deletes the stored messages of these chats (e.g. chats deleted during a sync). */
    suspend fun deleteMessagesForChats(chatIds: List<String>)

    // ─── Loaded history (load on scroll) ──────────────────────────────────────

    /**
     * Loads the next page of older messages of one chat from the server, below the oldest loaded
     * one. Does nothing when the history is complete. A page is dropped when the chat was rejoined
     * or deleted while it loaded.
     */
    suspend fun loadOlderMessages(chatId: String): EmptyDataResult<DataError>

    /** True once every older message of the chat is loaded (nothing left to load on scroll). */
    fun isChatHistoryCompleteFlow(chatId: String): Flow<Boolean>

    /**
     * Loads the whole history of every active chat, then links or downloads the pictures and
     * voice messages it brought. Stops as soon as [mayContinue] says no; the next call goes on
     * where it stopped.
     */
    suspend fun loadFullHistory(mayContinue: () -> Boolean)

    // ─── Writes ───────────────────────────────────────────────────────────────

    /**
     * Edits a message. A message that was never sent is only changed locally. A sent message goes
     * through the offline queue: it shows the new text at once and is sent when the connection is back.
     */
    suspend fun editMessage(message: Message, newContent: String): EmptyDataResult<DataError>

    /** Deletes a message that was never sent, by its local primary key (local only). */
    suspend fun deleteLocalMessage(localpk: Long)

    /** Deletes a sent message through the offline queue: hidden at once, sent when the connection is back. */
    suspend fun deleteMessage(messageId: String): EmptyDataResult<DataError>

    /**
     * Puts the own reaction [content] on, or takes it off when it is there; through the offline queue,
     * so it shows at once.
     */
    suspend fun reactToMessage(messageId: String, content: String): EmptyDataResult<DataError>

    /** Votes in a poll (offline queue), or adds a custom option ([PollVote.id] null, online only). */
    suspend fun votePoll(ownId: String, pollVote: PollVote): EmptyDataResult<DataError>

    suspend fun deletePollOption(ownId: String, messageId: String, optionId: String): EmptyDataResult<DataError>

    /**
     * Saves the creator's [edited] version of a sent poll, online only: on an error the stored poll
     * stays as it is. [original] is the poll the edit started from, the server deletes the options
     * that are gone compared to it.
     */
    suspend fun editPoll(ownId: String, messageId: String, original: PollMessage, edited: NewPoll): EmptyDataResult<DataError>

    // ─── Send / offline queue / sync ──────────────────────────────────────────

    /**
     * Sends a message: stores it as an unsent row, sends it to the server, then writes the
     * server's copy onto that row. A failed send stays queued for [sendOfflineMessages], except
     * when the server rejects it (bad request, conflict), which deletes the row.
     *
     * Runs in the app-wide scope: the send finishes even when the caller (e.g. a closed chat
     * screen) is cancelled while it is in flight.
     *
     * @return the send's outcome. After a [DataError.isTransient] error the message stays queued
     * and is retried, so the caller shows no popup for it: every retry would repeat it.
     * @param localpk Local pk, only pass if already in db
     * @param clientMessageId Send idempotency key of an already-queued message. REQUIRED when
     * [localpk] is non-zero (a resend). Never pass this for a brand-new message.
     */
    suspend fun sendMessage(
        ownId: String,
        messageId: String?,
        chatId: String,
        content: MessageContent,
        answerid: String?,
        localpk: Long = 0,
        clientMessageId: String? = null,
    ): EmptyDataResult<DataError>

    /**
     * [sendMessage] for a file of any type with its caption [text] ("" = none): reads it piece by piece
     * from [open] into the app's storage, inside the app-wide scope, so a closed chat screen can't stop it.
     * Nothing is stored or sent when it is empty ([DataError.BadRequest]), larger than
     * [MAX_SENT_FILE_BYTES] ([DataError.PayloadTooLarge]) or not readable ([DataError.Unknown]).
     * @param fileName name with its ending, as the others see it
     * Keywords: send, file, document, attachment, caption, upload
     */
    suspend fun sendFile(
        ownId: String,
        chatId: String,
        fileName: String,
        text: String,
        answerid: String?,
        viewOnce: Boolean,
        open: () -> RawSource,
    ): EmptyDataResult<DataError>

    /**
     * [sendMessage] for a recorded voice message: reads the recording at [recordingPath] off the
     * main thread, inside the app-wide scope, so a closed chat screen can't drop it either. The
     * recording is deleted once the message is stored with its own copy.
     * @param viewOnce see [Message.viewOnce]
     * Keywords: send, voice, audio, recording, view once
     */
    suspend fun sendVoiceMessage(
        ownId: String,
        chatId: String,
        recordingPath: String,
        answerid: String?,
        viewOnce: Boolean,
    ): EmptyDataResult<DataError>

    /**
     * Resends the unsent messages one by one, oldest first, and stops at the first one that is
     * still unsent after its attempt. Waits for a send in flight before picking the next row.
     * A [DataError.isTransient] error stops the run. A message the server rejects for good is
     * dropped and its error goes to [onError], so the user learns it is gone. Any other failure
     * stays queued without a report, because every later run would repeat it.
     *
     * Files go after the other messages, in the app scope.
     * @param waitForFiles whether to return only when they are through too: for a background job, the
     * system may stop the app once it is done.
     * Keywords: offline, queue, send, unsent, messages, files, resend
     */
    suspend fun sendOfflineMessages(ownId: String, waitForFiles: Boolean = false, onError: suspend (DataError) -> Unit)

    /**
     * Pulls every message change since the stored cursor from the server. Without a cursor (fresh
     * install, login, database reset) it loads the newest messages of every chat first.
     *
     * @param fetchMedia whether to download the images/audios of the synced messages right away.
     * The full data sync passes false and downloads them in its own media step.
     * @return the error that stopped the sync; the pages before it are stored, the next sync goes on there.
     */
    suspend fun syncMessages(fetchMedia: Boolean = true): EmptyDataResult<DataError>

    // ─── Push apply / mark read ───────────────────────────────────────────────

    /**
     * Stores a message delivered by push (FCM/APNs) as a provisional row, so an open chat shows
     * it before the next sync; a reaction push updates the stored message. Never overwrites an
     * existing row and never advances the sync cursor - follow up with [syncMessages].
     */
    suspend fun applyPushMessage(decoded: DecodedNotification.Message)

    /**
     * Marks a whole chat read on the server, then pulls the result back through [syncMessages].
     * Nothing is written locally before that.
     *
     * Runs in the app-wide scope: the request and the sync finish even when the caller is
     * cancelled while they are in flight.
     *
     * @return true when the server accepted the read. False (offline, error) means nothing
     * changed anywhere and the caller is expected to try again later.
     */
    suspend fun setAllChatMessagesRead(chatId: String, timestamp: String): Boolean

    /**
     * Fire-and-forget [setAllChatMessagesRead] for a chat screen that may close right away.
     * Returns at once; the request runs in the app-wide scope, including the wait behind a
     * request of the same [guard] that is still in flight.
     *
     * Requests of one [guard] run one after another. Each one calls [readNewestMessageId] once it
     * holds the lock and is skipped when [MarkReadGuard.lastMarkedReadMessageId] already covers
     * it; that id only advances when the server accepted the read (reset to null otherwise).
     */
    fun markChatReadInBackground(
        chatId: String,
        guard: MarkReadGuard,
        readNewestMessageId: () -> String?,
    )
}
