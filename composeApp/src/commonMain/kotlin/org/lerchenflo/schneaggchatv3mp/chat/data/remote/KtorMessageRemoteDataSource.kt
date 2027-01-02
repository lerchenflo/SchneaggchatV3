package org.lerchenflo.schneaggchatv3mp.chat.data.remote

import io.ktor.client.HttpClient
import io.ktor.http.ContentType
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.AudioMessageRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.EditMessageRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.ImageMessageRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.InitialMessagesResponse
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.MessageRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.MessageSyncResponse
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.OpenMessageRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.PollCreateRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.PollEditRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.PollMessageRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.PollOptionDeleteRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.PollVoteRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.ReactionRequest
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.datasource.network.ServerClient
import org.lerchenflo.schneaggchatv3mp.datasource.network.appendFile
import org.lerchenflo.schneaggchatv3mp.datasource.network.appendJsonPart
import org.lerchenflo.schneaggchatv3mp.datasource.network.appendStoredFile
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.MessageResponse
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Preferencemanager
import org.lerchenflo.schneaggchatv3mp.utilities.media.ImageFileFormat

private const val INITIAL_LOAD_TIMEOUT_MILLIS = 120_000L

/** Enough for 25 MB at about 0.4 Mbit/s. A connection without any data ends much earlier (socket timeout). */
private const val FILE_TRANSFER_TIMEOUT_MILLIS = 600_000L

/** [MessageRemoteDataSource] over Ktor, against the server URL from [Preferencemanager]. */
class KtorMessageRemoteDataSource(
    httpClient: HttpClient,
    preferenceManager: Preferencemanager,
    loggingRepository: Logger,
) : MessageRemoteDataSource {

    private val server = ServerClient(httpClient, preferenceManager, loggingRepository)

    override suspend fun votePoll(pollVoteRequest: PollVoteRequest) : DataResult<MessageResponse, DataError>{
        return server.safePost(
            endpoint = "/messages/pollvote",
            body = pollVoteRequest,
        )
    }

    override suspend fun editPoll(request: PollEditRequest) : DataResult<MessageResponse, DataError> {
        return server.safePost(
            endpoint = "/messages/edit/poll",
            body = request,
        )
    }

    override suspend fun deletePollOption(request: PollOptionDeleteRequest) : DataResult<MessageResponse, DataError> {
        return server.safePost(
            endpoint = "/messages/polloption/delete",
            body = request,
        )
    }

    override suspend fun sendTextMessageToServer(
        messageId: String?,
        chatId: String,
        content: String,
        answerid: String?,
        clientMessageId: String,
        viewOnce: Boolean,
    ): DataResult<MessageResponse, DataError> {
        val messageRequest = MessageRequest(
            messageId = messageId,
            chatId = chatId,
            msgType = MessageType.TEXT,
            content = content,
            answerId = answerid,
            clientMessageId = clientMessageId,
            viewOnce = viewOnce,
        )

        return server.safePost(
            endpoint = "/messages/send/text",
            body = messageRequest
        )
    }

    override suspend fun sendImageMessageToServer(
        chatId: String,
        image: ByteArray,
        text: String,
        answerid: String?,
        clientMessageId: String,
        viewOnce: Boolean,
    ): DataResult<MessageResponse, DataError> {

        val messageRequest = ImageMessageRequest(
            messageId = null,
            chatId = chatId,
            msgType = MessageType.IMAGE,
            content = text,
            answerId = answerid,
            clientMessageId = clientMessageId,
            viewOnce = viewOnce,
        )

        // The real format: a full-quality original can be PNG or GIF too
        val format = ImageFileFormat.detect(image) ?: ImageFileFormat.JPEG
        return server.safePostMultipart(
            endpoint = "/messages/send/image",
            parts = {
                appendFile(key = "image", bytes = image, fileName = "image.${format.extension}", contentType = format.mimeType)
                appendJsonPart(key = "request", serializer = ImageMessageRequest.serializer(), value = messageRequest)
            }
        )
    }

    override suspend fun sendAudioMessageToServer(
        chatId: String,
        audio: ByteArray,
        answerid: String?,
        clientMessageId: String,
        viewOnce: Boolean,
    ): DataResult<MessageResponse, DataError> {

        val messageRequest = AudioMessageRequest(
            messageId = null,
            chatId = chatId,
            msgType = MessageType.AUDIO,
            answerId = answerid,
            clientMessageId = clientMessageId,
            viewOnce = viewOnce,
        )

        return server.safePostMultipart(
            endpoint = "/messages/send/audio",
            parts = {
                appendFile(key = "audio", bytes = audio, fileName = "message_audio.m4a", contentType = "audio/mp4")
                appendJsonPart(key = "request", serializer = AudioMessageRequest.serializer(), value = messageRequest)
            }
        )
    }

    override suspend fun sendFileMessageToServer(
        chatId: String,
        path: String,
        fileName: String,
        text: String,
        answerid: String?,
        clientMessageId: String,
        viewOnce: Boolean,
        onProgress: (Float) -> Unit,
    ): DataResult<MessageResponse, DataError> {
        val messageRequest = MessageRequest(
            messageId = null,
            chatId = chatId,
            msgType = MessageType.FILE,
            content = text,
            answerId = answerid,
            clientMessageId = clientMessageId,
            viewOnce = viewOnce,
        )

        return server.safePostMultipart(
            endpoint = "/messages/send/file",
            requestTimeoutMillis = FILE_TRANSFER_TIMEOUT_MILLIS,
            onProgress = onProgress,
            parts = {
                // The type is only a claim nobody reads, the ending of the name tells it
                appendStoredFile(key = "file", path = path, fileName = fileName, contentType = ContentType.Application.OctetStream.toString())
                appendJsonPart(key = "request", serializer = MessageRequest.serializer(), value = messageRequest)
            }
        )
    }

    override suspend fun sendPollMessageToServer(chatId: String, content: PollCreateRequest, answerid: String?, clientMessageId: String) : DataResult<MessageResponse, DataError> {
        val pollRequest = PollMessageRequest(
            chatId = chatId,
            msgType = MessageType.POLL,
            answerId = answerid,
            poll = content,
            clientMessageId = clientMessageId,
        )

        return server.safePost(
            endpoint = "/messages/send/poll",
            body = pollRequest
        )
    }

    override suspend fun messageSync(since: Long) : DataResult<MessageSyncResponse, DataError>{
        return server.safeGet(
            endpoint = "/messages/sync?since=$since&page_size=400",
        )
    }

    override suspend fun initialMessages(): DataResult<InitialMessagesResponse, DataError> {
        return server.safeGet(
            endpoint = "/messages/initial",
            // Up to 100 messages of every chat in one answer
            requestTimeoutMillis = INITIAL_LOAD_TIMEOUT_MILLIS,
        )
    }

    override suspend fun getChatMessages(chatId: String, beforeVersion: Long?, limit: Int): DataResult<List<MessageResponse>, DataError> {
        val before = beforeVersion?.let { "&beforeVersion=$it" }.orEmpty()
        return server.safeGet(
            endpoint = "/chats/$chatId/messages?limit=$limit$before",
        )
    }

    override suspend fun setMessagesRead(chatId: String, timeStamp: Long) : DataResult<String, DataError>{
        return server.safePost(
            endpoint = "/messages/setread?chatid=$chatId&timestamp=$timeStamp",
            body = "",
        )
    }

    override suspend fun editMessage(messageId: String, newContent: String): DataResult<MessageResponse, DataError> {
        return server.safePost(
            endpoint = "/messages/edit",
            body = EditMessageRequest(
                messageId = messageId,
                newContent = newContent
            )
        )
    }

    override suspend fun deleteMessage(messageId: String): DataResult<MessageResponse, DataError> {
        return server.safeDelete(
            endpoint = "/messages/delete?messageid=$messageId"
        )
    }

    override suspend fun reactToMessage(messageId: String, content: String, add: Boolean): DataResult<MessageResponse, DataError> {
        return server.safePost(
            endpoint = "/messages/react",
            body = ReactionRequest(messageId = messageId, content = content, add = add)
        )
    }

    override suspend fun openMessage(messageId: String): DataResult<MessageResponse, DataError> {
        return server.safePost(
            endpoint = "/messages/open",
            body = OpenMessageRequest(messageId = messageId)
        )
    }

    override suspend fun keepMessage(messageId: String): DataResult<MessageResponse, DataError> {
        return server.safePost(
            endpoint = "/messages/keep",
            body = OpenMessageRequest(messageId = messageId)
        )
    }

    override suspend fun getImageForImageMessage(messageId: String) : DataResult<ByteArray, DataError> {
        return server.safeGet(
            endpoint = "/messages/images/$messageId"
        )
    }

    override suspend fun getAudioForAudioMessage(messageId: String) : DataResult<ByteArray, DataError> {
        return server.safeGet(
            endpoint = "/messages/audios/$messageId"
        )
    }

    override suspend fun downloadFileOfFileMessage(
        messageId: String,
        directory: String,
        fileName: String,
        onProgress: (Float) -> Unit,
    ): DataResult<Unit, DataError> {
        return server.safeDownload(
            endpoint = "/messages/files/$messageId",
            directory = directory,
            fileName = fileName,
            requestTimeoutMillis = FILE_TRANSFER_TIMEOUT_MILLIS,
            onProgress = onProgress,
        )
    }
}
