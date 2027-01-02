package org.lerchenflo.schneaggchatv3mp.chat.data.remote

import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.InitialMessagesResponse
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.MessageSyncResponse
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.PollCreateRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.PollEditRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.PollOptionDeleteRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.PollVoteRequest
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.MessageResponse

/** Server calls for messages: send, sync, read state, edit/delete/react, polls and media. */
interface MessageRemoteDataSource {

    suspend fun votePoll(pollVoteRequest: PollVoteRequest) : DataResult<MessageResponse, DataError>

    suspend fun deletePollOption(request: PollOptionDeleteRequest) : DataResult<MessageResponse, DataError>

    suspend fun editPoll(request: PollEditRequest) : DataResult<MessageResponse, DataError>

    /**
     * Sends a new text message. [viewOnce]: see `Message.viewOnce`.
     * Keywords: send, text, message, view once
     */
    suspend fun sendTextMessageToServer(
        messageId: String?,
        chatId: String,
        content: String,
        answerid: String?,
        clientMessageId: String,
        viewOnce: Boolean,
    ): DataResult<MessageResponse, DataError>

    /**
     * Uploads a picture with the caption [text] ("" = none). [viewOnce]: see `Message.viewOnce`.
     * Keywords: send, upload, picture, image, message, caption, view once
     */
    suspend fun sendImageMessageToServer(
        chatId: String,
        image: ByteArray,
        text: String,
        answerid: String?,
        clientMessageId: String,
        viewOnce: Boolean,
    ): DataResult<MessageResponse, DataError>

    /**
     * Uploads a voice recording (m4a). [viewOnce]: see `Message.viewOnce`.
     * Keywords: send, upload, voice, audio, message, view once
     */
    suspend fun sendAudioMessageToServer(
        chatId: String,
        audio: ByteArray,
        answerid: String?,
        clientMessageId: String,
        viewOnce: Boolean,
    ): DataResult<MessageResponse, DataError>

    /**
     * Uploads the file at [path] (up to 25 MB, read piece by piece) as [fileName], with the caption [text]
     * ("" = none). [onProgress] gets the sent part, 0 to 1.
     * Keywords: send, upload, file, message, caption, progress, view once
     */
    suspend fun sendFileMessageToServer(
        chatId: String,
        path: String,
        fileName: String,
        text: String,
        answerid: String?,
        clientMessageId: String,
        viewOnce: Boolean,
        onProgress: (Float) -> Unit,
    ): DataResult<MessageResponse, DataError>

    suspend fun sendPollMessageToServer(chatId: String, content: PollCreateRequest, answerid: String?, clientMessageId: String) : DataResult<MessageResponse, DataError>

    suspend fun messageSync(since: Long) : DataResult<MessageSyncResponse, DataError>

    /** Empty database: the newest messages of every chat and the first sync cursor. */
    suspend fun initialMessages(): DataResult<InitialMessagesResponse, DataError>

    /**
     * One page of older messages of a chat, newest first by `createdVersion`, all below
     * [beforeVersion] (exclusive; null = from the newest), tombstones left out. Fewer than [limit]
     * = start of the history. Server limit 1..200.
     */
    suspend fun getChatMessages(chatId: String, beforeVersion: Long?, limit: Int): DataResult<List<MessageResponse>, DataError>

    suspend fun setMessagesRead(chatId: String, timeStamp: Long) : DataResult<String, DataError>

    suspend fun editMessage(messageId: String, newContent: String): DataResult<MessageResponse, DataError>

    /** The answer is the tombstone row of the deleted message. */
    suspend fun deleteMessage(messageId: String): DataResult<MessageResponse, DataError>

    suspend fun reactToMessage(messageId: String, content: String, add: Boolean): DataResult<MessageResponse, DataError>

    /**
     * Notes on the server that the own user opened a view-once message of somebody else; a repeat changes
     * nothing. The answer is the message with the own `openedAt`. HTTP 410: already deleted there.
     * Keywords: open, view once, message, opened
     */
    suspend fun openMessage(messageId: String): DataResult<MessageResponse, DataError>

    /**
     * Turns an opened view-once picture of somebody else into a normal picture for everybody in the chat; a
     * repeat changes nothing. The answer is the message, no longer view once. HTTP 410: deleted there, or the own
     * user opened it more than an hour ago.
     * Keywords: keep, view once, picture, chat, save
     */
    suspend fun keepMessage(messageId: String): DataResult<MessageResponse, DataError>

    suspend fun getImageForImageMessage(messageId: String) : DataResult<ByteArray, DataError>

    suspend fun getAudioForAudioMessage(messageId: String) : DataResult<ByteArray, DataError>

    /**
     * Downloads the file of a FILE message (up to 25 MB) straight into [fileName] in [directory], which
     * only exists once it is complete. [onProgress] gets the loaded part, 0 to 1.
     * Keywords: download, file, message, save, storage, progress
     */
    suspend fun downloadFileOfFileMessage(
        messageId: String,
        directory: String,
        fileName: String,
        onProgress: (Float) -> Unit,
    ): DataResult<Unit, DataError>
}
