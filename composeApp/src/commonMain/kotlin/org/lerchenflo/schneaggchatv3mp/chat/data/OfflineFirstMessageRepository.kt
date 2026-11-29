@file:OptIn(ExperimentalUuidApi::class)

package org.lerchenflo.schneaggchatv3mp.chat.data

import io.github.lerchenflo.voicemessages.VoiceMessageFiles
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.lerchenflo.schneaggchatv3mp.PICTURE_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.VOICEMSG_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.asEmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.isNetworkerror
import org.lerchenflo.schneaggchatv3mp.app.domain.isTransient
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.chat.data.local.MessageLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.MessageEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.toMessage
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.MessageRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.MessageSyncResponse
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.PollEditRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.PollOptionDeleteRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.toDomainMessage
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.toPollCreateRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.toPollMessage
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.toPollVoteRequest
import org.lerchenflo.schneaggchatv3mp.chat.domain.MarkReadGuard
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageContent
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageContent.AudioContent
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageContent.ImageContent
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageContent.PollContent
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageContent.TextContent
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageReader
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.NewPoll
import org.lerchenflo.schneaggchatv3mp.chat.domain.PollMessage
import org.lerchenflo.schneaggchatv3mp.chat.domain.PollVote
import org.lerchenflo.schneaggchatv3mp.chat.domain.Reaction
import org.lerchenflo.schneaggchatv3mp.chat.domain.isInMediaAutoDownloadWindow
import org.lerchenflo.schneaggchatv3mp.chat.domain.isNewerThan
import org.lerchenflo.schneaggchatv3mp.chat.domain.optionIdsRemovedBy
import org.lerchenflo.schneaggchatv3mp.chat.domain.toLocalPollMessage
import org.lerchenflo.schneaggchatv3mp.chat.domain.toNewPoll
import org.lerchenflo.schneaggchatv3mp.datasource.database.AppDatabase
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.MessageResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.MediaDownloadThrottle
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity
import org.lerchenflo.schneaggchatv3mp.utilities.format.getCurrentTimeMillisLong
import org.lerchenflo.schneaggchatv3mp.utilities.format.getCurrentTimeMillisString
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.DecodedNotification
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * [MessageRepository] on top of the local [MessageLocalDataSource] and the server via [MessageRemoteDataSource].
 * The media and write code is moved verbatim from AppRepository (getPicturesForMessageIds,
 * getAudiosForMessageIds, the image-message part of getMissingPics + getMissingAudios, editMessage,
 * deleteLocalMessage, deleteMessage, reactToMessage, votePoll, deletePollOption), and so are
 * sendMessage, sendOfflineMessages and messageIdSync ([syncMessages]) with their three locks,
 * applyPushMessage and setAllChatMessagesRead. [markChatReadInBackground] is ChatViewModel's
 * mark-read block (serialised + deduplicated per [MarkReadGuard]).
 * The send path writes some rows through [AppDatabase.messageDao] directly, as it did there.
 *
 * @param externalScope app-wide scope (Koin passes `ApplicationScope`) that [sendMessage],
 * [setAllChatMessagesRead] and [markChatReadInBackground] run in, so they outlive the screen
 * that started them (plan R2). Tests pass `backgroundScope`.
 * @param ioDispatcher for the send's success branch, which ran on `Dispatchers.IO` (plan R4).
 */
class OfflineFirstMessageRepository(
    private val database: AppDatabase,
    private val messageLocalDataSource: MessageLocalDataSource,
    private val messageRemoteDataSource: MessageRemoteDataSource,
    private val pictureManager: PictureManager,
    private val voiceFiles: VoiceMessageFiles,
    private val loggingRepository: Logger,
    private val externalScope: CoroutineScope,
    private val mediaDownloadThrottle: MediaDownloadThrottle,
    private val receivedImageGallerySaver: ReceivedImageGallerySaver,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : MessageRepository {

    // ─── Reads ────────────────────────────────────────────────────────────────

    override fun getMessagesByUserIdFlow(userId: String, gruppe: Boolean, limit: Int): Flow<List<Message>> =
        messageLocalDataSource.getMessagesByUserIdFlow(userId, gruppe, limit)

    override suspend fun getMessageCountSince(chatId: String, gruppe: Boolean, sinceMillis: Long): Int =
        messageLocalDataSource.getMessageCountSince(chatId, gruppe, sinceMillis)

    override suspend fun getOldestUnreadSendDate(chatId: String, gruppe: Boolean): Long? =
        messageLocalDataSource.getOldestUnreadSendDate(chatId, gruppe)

    override suspend fun getMessageById(id: String): Message? =
        messageLocalDataSource.getMessageById(id)

    override suspend fun getMessagesByIds(ids: List<String>): List<Message> =
        messageLocalDataSource.getMessageEntitiesByIds(ids).map { it.toMessage() }

    override fun getImageMessagesForChatFlow(chatId: String, gruppe: Boolean): Flow<List<Message>> =
        messageLocalDataSource.getImageMessagesForChatFlow(chatId, gruppe)

    override fun getMessagesOfTypeForChatFlow(chatId: String, gruppe: Boolean, type: MessageType): Flow<List<Message>> =
        messageLocalDataSource.getMessagesOfTypeForChatFlow(chatId, gruppe, type)

    override fun getMessageCountForChatFlow(chatId: String, gruppe: Boolean): Flow<Int> =
        messageLocalDataSource.getMessageCountForChatFlow(chatId, gruppe)

    override fun getLinkCandidateMessagesForChatFlow(chatId: String, gruppe: Boolean): Flow<List<Message>> =
        messageLocalDataSource.getLinkCandidateMessagesForChatFlow(chatId, gruppe)

    // ─── Media ────────────────────────────────────────────────────────────────

    override suspend fun getPicturesForMessageIds(ids: List<String>){
        ids.forEach { messageId ->
            val savefilename = messageId + PICTURE_FILE_NAME

            when (val picture = mediaDownloadThrottle.download { messageRemoteDataSource.getImageForImageMessage(messageId) }.trackConnectivity()) {
                is DataResult.Error<*> -> onMediaDownloadError(messageId, picture.error, "Picture")
                is DataResult.Success<ByteArray> -> {
                    // Read before the path is stored, so the saver sees whether this is the first download
                    val storedMessage = messageLocalDataSource.getMessageById(messageId)
                    val filepath = pictureManager.savePictureToStorage(picture.data, savefilename)

                    messageLocalDataSource.updatePictureUrl(messageId, filepath)
                    // Own scope: the iOS photo permission prompt must not hold up the next downloads
                    storedMessage?.let { externalScope.launch { receivedImageGallerySaver.saveIfWanted(it, filepath) } }
                }
            }
        }
    }

    override suspend fun getAudiosForMessageIds(ids: List<String>){
        ids.forEach { messageId ->
            val savefilename = messageId + VOICEMSG_FILE_NAME
            //println("Fetching Audio for messageid $messageId")

            when (val audio = mediaDownloadThrottle.download { messageRemoteDataSource.getAudioForAudioMessage(messageId) }.trackConnectivity()) {
                is DataResult.Error<*> -> onMediaDownloadError(messageId, audio.error, "Audio")
                is DataResult.Success<ByteArray> -> {
                    voiceFiles.save(savefilename, audio.data)
                    // Persist the bare filename, not the absolute container path: on iOS the
                    // container UUID in an absolute path changes across reinstalls/updates and
                    // would go stale. The absolute path is re-derived at use-time.
                    messageLocalDataSource.updateAudioPath(messageId, savefilename)
                }
            }
        }
    }

    /**
     * Get missing message media (On ios after update installation, there are no more pictures).
     * Image-message part of the MEDIA job in DataSyncCoordinator.dataSync (was AppRepository.getMissingPics),
     * then all of getMissingAudios - each in its own scope, so the audio check still starts once the
     * image downloads are done.
     */
    override suspend fun fetchMissingMessageMedia() {
        coroutineScope {
            // Check image messages
            val messages = messageLocalDataSource.getImageMessages()
            val now = getCurrentTimeMillisLong()
            // Expired media is gone on the server (410), so it is never requested again; older
            // than the auto-download window only on a tap
            val missingImageMessageIds = messages.filter { image ->
                image.id != null && !image.mediaExpired &&
                    isInMediaAutoDownloadWindow(image.getSendDateAsLong(), now) &&
                    !pictureManager.checkImageExists(image.pictureUrl ?: "")
            }.map { it.id!! }

            if (missingImageMessageIds.isNotEmpty()) {
                launch { getPicturesForMessageIds(missingImageMessageIds) }
            }
        }

        coroutineScope {
            // Check audio messages
            val messages = messageLocalDataSource.getAudioMessages()
            val now = getCurrentTimeMillisLong()
            val missingAudioMessageIds = messages.filter { audio ->
                if (audio.id == null || audio.mediaExpired) return@filter false
                if (!isInMediaAutoDownloadWindow(audio.getSendDateAsLong(), now)) return@filter false
                // A null or empty audioPath means the file was never downloaded; exists() is false for it
                !voiceFiles.exists(audio.audioPath.orEmpty())
            }.map { it.id!! }

            //println("Missing audio ids: $missingAudioMessageIds -------------------------------------")
            if (missingAudioMessageIds.isNotEmpty()) {
                launch { getAudiosForMessageIds(missingAudioMessageIds) }
            }
        }
    }

    /**
     * A 410 (no own DataError type, it reaches us as Unknown) means the server deleted the file
     * (media older than 60 days) before the sync told us:
     * the message is marked expired so it is never requested again. Anything else is retried by
     * the next missing-media check.
     */
    private suspend fun onMediaDownloadError(messageId: String, error: DataError, mediaKind: String) {
        if (error.errorCode == HTTP_GONE) {
            messageLocalDataSource.markMediaExpired(messageId)
        } else {
            loggingRepository.logWarning("$mediaKind error for messageid $messageId")
        }
    }

    /** Whether the picture / voice file of this stored image or audio message is on this device. */
    private fun MessageEntity.hasMediaFile(): Boolean = when (msgType) {
        MessageType.IMAGE -> pictureManager.checkImageExists(pictureUrl.orEmpty())
        MessageType.AUDIO -> voiceFiles.exists(audioPath.orEmpty())
        else -> false
    }

    // ─── Cleanup ──────────────────────────────────────────────────────────────

    /**
     * The purge DataSyncCoordinator.dataSync runs after its parallel jobs: the message job may have
     * re-inserted rows of a removed group right after the group sync's own inline purge.
     */
    override suspend fun deleteMessagesForGroups(groupIds: List<String>) {
        groupIds.forEach { messageLocalDataSource.deleteMessagesForGroup(it) }
    }

    // ─── Writes ───────────────────────────────────────────────────────────────

    override suspend fun editMessage(message: Message, newContent: String): EmptyDataResult<DataError> {

        if (message.id == null) {
            //edit a not sent message
            val existing = messageLocalDataSource.getMessageById(message.localPK)
            if (existing != null) {
                messageLocalDataSource.upsertMessage(existing.copy(
                    content = newContent,
                    sent = false
                ))
            }
            return DataResult.Success(Unit)

        } else {
            val request = messageRemoteDataSource.editMessage(
                messageId = message.id!!,
                newContent = newContent
            ).trackConnectivity()

            //On an error the message stays as it is: marking a sent message unsent would make the
            //offline queue resend it as a new message
            return request
                .onSuccess { response ->
                    val existing = messageLocalDataSource.getMessageById(response.messageId)
                    if (existing != null) {
                        messageLocalDataSource.upsertMessage(existing.copy(
                            content = response.content,
                            changeDate = response.lastChanged.toString(),
                            edited = true,
                        ))
                    }
                }
                .asEmptyDataResult()
        }

    }

    /**
     * A sent message (it has a server id) that an older version marked unsent after a failed
     * edit. It is not a send: retries the edit once. Offline it stays queued for the next drain;
     * any other result marks it sent, so it never blocks the queue again.
     * @return false while offline
     */
    private suspend fun retryStuckEdit(m: Message): Boolean {
        val result = messageRemoteDataSource.editMessage(messageId = m.id!!, newContent = m.content).trackConnectivity()
        if (result is DataResult.Error && result.error.isNetworkerror()) return false

        val existing = messageLocalDataSource.getMessageById(m.localPK) ?: return true
        when (result) {
            is DataResult.Success -> messageLocalDataSource.upsertMessage(existing.copy(
                content = result.data.content,
                changeDate = result.data.lastChanged.toString(),
                edited = true,
                sent = true,
            ))
            is DataResult.Error -> {
                loggingRepository.logWarning("Offline queue: edit of message ${m.id} failed for good (${result.error}), marked sent")
                messageLocalDataSource.upsertMessage(existing.copy(sent = true))
            }
        }
        return true
    }

    override suspend fun deleteLocalMessage(localpk: Long) {
        messageLocalDataSource.deleteMessage(localpk)
    }

    override suspend fun deleteMessage(messageId: String): EmptyDataResult<DataError> =
        messageRemoteDataSource.deleteMessage(messageId = messageId).trackConnectivity()
            .onSuccess { messageLocalDataSource.deleteMessage(messageId) }
            .asEmptyDataResult()

    override suspend fun reactToMessage(messageId: String, content: String): EmptyDataResult<DataError> =
        messageRemoteDataSource.reactToMessage(messageId = messageId, content = content).trackConnectivity()
            .onSuccess { response ->
                val existing = messageLocalDataSource.getMessageById(response.messageId)
                if (existing != null) {
                    messageLocalDataSource.upsertMessage(
                        existing.copy(
                            reactions = response.reactions.map {
                                Reaction(userId = it.userId, content = it.content, reactedAt = it.reactedAt)
                            },
                            changeDate = response.lastChanged.toString()
                        )
                    )
                }
            }
            .asEmptyDataResult()

    override suspend fun votePoll(ownId: String, pollVote: PollVote): EmptyDataResult<DataError> =
        messageRemoteDataSource.votePoll(pollVote.toPollVoteRequest()).trackConnectivity()
            .onSuccess { storePollResponse(ownId, it) }
            .asEmptyDataResult()

    override suspend fun deletePollOption(ownId: String, messageId: String, optionId: String): EmptyDataResult<DataError> =
        messageRemoteDataSource.deletePollOption(
            PollOptionDeleteRequest(messageId = messageId, optionId = optionId)
        ).trackConnectivity()
            .onSuccess { storePollResponse(ownId, it) }
            .asEmptyDataResult()

    override suspend fun editPoll(ownId: String, messageId: String, original: PollMessage, edited: NewPoll): EmptyDataResult<DataError> =
        messageRemoteDataSource.editPoll(
            PollEditRequest(
                messageId = messageId,
                poll = edited.toPollCreateRequest(),
                deletedOptionIds = original.optionIdsRemovedBy(edited),
            )
        ).trackConnectivity()
            .onSuccess { storePollResponse(ownId, it) }
            .asEmptyDataResult()

    private suspend fun storePollResponse(ownId: String, response: MessageResponse) {
        val existing = messageLocalDataSource.getMessageById(response.messageId)
        //Skip a response older than what is stored - a socket push or a later vote's
        //response may have landed first, and must not be rolled back
        if (existing != null && !existing.isNewerThan(response.lastChanged)) {
            messageLocalDataSource.upsertMessage(existing.copy(
                poll = response.pollResponse?.toPollMessage(ownId),
                changeDate = response.lastChanged.toString(),
                edited = response.edited,
            ))
        }
    }

    // ─── Send / offline queue / sync ──────────────────────────────────────────

    private val sendMessageLock = Mutex()

    /**
     * @param localpk Local pk, only pass if already in db
     * @param clientMessageId Send idempotency key of an already-queued message. REQUIRED when
     * [localpk] is non-zero (a resend) - reusing the row's original key is the entire mechanism
     * that lets the server recognize a retry; silently minting a new one here for a resend would
     * defeat it. Never pass this for a brand-new message - one is minted below.
     *
     */
    override suspend fun sendMessage(ownId: String, messageId: String?, empfaenger: String, gruppe: Boolean, content: MessageContent, answerid: String?, localpk: Long, clientMessageId: String?): EmptyDataResult<DataError> {
        return sendMessageForResult(ownId, messageId, empfaenger, gruppe, content, answerid, localpk, clientMessageId).toSendResult()
    }

    override suspend fun sendVoiceMessage(ownId: String, empfaenger: String, gruppe: Boolean, recordingPath: String, answerid: String?): EmptyDataResult<DataError> {
        // externalScope (plan R2): the file read is part of the send, so it must not die with the caller either
        return externalScope.async {
            val audio = readVoiceFile(recordingPath)
            sendMessageForResult(ownId, null, empfaenger, gruppe, AudioContent(audio), answerid, 0L, null).toSendResult()
        }.await()
    }

    /** The stored voice file's bytes, empty when it is missing or can't be read. */
    private suspend fun readVoiceFile(fileName: String): ByteArray =
        try {
            voiceFiles.readBytes(fileName)
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            loggingRepository.logWarning("Voice message file not readable: ${e.message}")
            ByteArray(0)
        }

    private fun DataError?.toSendResult(): EmptyDataResult<DataError> =
        if (this == null) DataResult.Success(Unit) else DataResult.Error(this)

    /** [sendMessage] that also reports the outcome: null when sent, else the server's error. */
    private suspend fun sendMessageForResult(ownId: String, messageId: String?, empfaenger: String, gruppe: Boolean, content: MessageContent, answerid: String?, localpk: Long, clientMessageId: String?): DataError? {

        // externalScope (plan R2): started before the first suspension point, so the send
        // finishes even when the caller (e.g. a closed chat screen) is cancelled meanwhile.
        return externalScope.async {
            sendMessageLock.withLock {
                var localpkintern = localpk

                val senddate = getCurrentTimeMillisString()
                val clientMessageIdIntern = if (localpkintern != 0L) { //Already upserted to db
                    requireNotNull(clientMessageId) {
                        "Resending an already-queued message (localPK=$localpkintern) must reuse its stored clientMessageId"
                    }
                } else {
                    //Generate random uuid per message for server side checking, pass when sending.
                    //Randomuuid because localpk will be reset on db drop, invisible despawned messages when multi device user
                    Uuid.random().toString()
                }

                //Interne message macha die ned alles hot
                val messageEntity = when(content) {
                    is PollContent -> {
                        MessageEntity(
                            localPK = localpkintern,
                            id = null,
                            msgType = MessageType.POLL,
                            content = "",
                            poll = content.poll.toLocalPollMessage(ownId),
                            senderId = ownId,
                            receiverId = empfaenger,
                            sendDate = senddate.toLong(),
                            updatedAt = senddate,
                            deleted = false,
                            groupMessage = gruppe,
                            answerId = answerid,
                            sent = false,
                            myMessage = true,
                            readByMe = true,
                            clientMessageId = clientMessageIdIntern
                        )
                    }
                    is TextContent -> {
                        MessageEntity(
                            localPK = localpkintern,
                            id = messageId,
                            msgType = MessageType.TEXT,
                            content = content.message,
                            senderId = ownId,
                            receiverId = empfaenger,
                            sendDate = senddate.toLong(),
                            updatedAt = senddate,
                            deleted = false,
                            groupMessage = gruppe,
                            answerId = answerid,
                            sent = false,
                            myMessage = true,
                            readByMe = true,
                            clientMessageId = clientMessageIdIntern
                        )
                    }

                    is ImageContent -> {

                        MessageEntity(
                            localPK = localpkintern,
                            id = null,
                            msgType = MessageType.IMAGE,
                            content = content.text,
                            senderId = ownId,
                            receiverId = empfaenger,
                            sendDate = senddate.toLong(),
                            updatedAt = senddate,
                            deleted = false,
                            groupMessage = gruppe,
                            answerId = answerid,
                            sent = false,
                            myMessage = true,
                            readByMe = true,
                            clientMessageId = clientMessageIdIntern
                        )
                    }

                    is AudioContent -> {

                        MessageEntity(
                            localPK = localpkintern,
                            id = null,
                            msgType = MessageType.AUDIO,
                            //content = content.text,
                            senderId = ownId,
                            receiverId = empfaenger,
                            sendDate = senddate.toLong(),
                            updatedAt = senddate,
                            deleted = false,
                            groupMessage = gruppe,
                            answerId = answerid,
                            sent = false,
                            myMessage = true,
                            readByMe = true,
                            clientMessageId = clientMessageIdIntern
                        )
                    }
                }


                //Nachricht hot scho a pk vo da db, also scho din
                if (localpkintern == 0L){
                    localpkintern = database.messageDao().insertMessageEntity(messageEntity)
                    println("LocalPK: $localpkintern")
                }


                val serverrequest = when (content) {
                    is PollContent -> {
                        messageRemoteDataSource.sendPollMessageToServer(
                            empfaenger = empfaenger,
                            gruppe = gruppe,
                            content = content.poll.toPollCreateRequest(),
                            answerid = answerid,
                            clientMessageId = clientMessageIdIntern
                        )
                    }
                    is TextContent -> {
                        messageRemoteDataSource.sendTextMessageToServer(
                            messageId = messageId,
                            empfaenger = empfaenger,
                            gruppe = gruppe,
                            content = content.message,
                            answerid = answerid,
                            clientMessageId = clientMessageIdIntern
                        )
                    }

                    is ImageContent -> {
                        messageRemoteDataSource.sendImageMessageToServer(
                            empfaenger = empfaenger,
                            gruppe = gruppe,
                            image = content.image,
                            text = content.text,
                            answerid = answerid,
                            clientMessageId = clientMessageIdIntern
                        )
                    }

                    is AudioContent -> {
                        messageRemoteDataSource.sendAudioMessageToServer(
                            empfaenger = empfaenger,
                            gruppe = gruppe,
                            audio = content.audio,
                            answerid = answerid,
                            clientMessageId = clientMessageIdIntern
                        )
                    }
                }.trackConnectivity()

                when (serverrequest){
                    is DataResult.Error<DataError> -> {

                        val error = serverrequest.error
                        //Rejected for good (malformed, duplicate, no access, chat gone, too large):
                        //it can never be sent, so it is dropped locally - the error popup says why
                        val dropped = error.rejectsMessageForGood()
                        if (dropped) {
                            database.messageDao().deleteMessageEntityByPk(localpkintern)
                        }

                        println("Message senden error: ${serverrequest.error}")

                        //Kept for the offline queue, removed with a dropped message
                        when (content) {
                            is ImageContent -> {
                                if (dropped) pictureManager.deletePicture("unsent_" + localpkintern + PICTURE_FILE_NAME)
                                else pictureManager.savePictureToStorage(content.image, "unsent_" + localpkintern + PICTURE_FILE_NAME)
                            }

                            is AudioContent -> {
                                if (dropped) voiceFiles.delete("unsent_" + localpkintern + VOICEMSG_FILE_NAME)
                                else voiceFiles.save("unsent_" + localpkintern + VOICEMSG_FILE_NAME, content.audio)
                            }

                            else -> {}
                        }

                        error
                    }
                    is DataResult.Success<MessageResponse> -> {
                        withContext(ioDispatcher) {

                            //println("Messageid returned from server: ${serverrequest.data.messageId}")

                            val existing =
                                database.messageDao().getMessageEntityById(serverrequest.data.messageId)

                            messageLocalDataSource.upsertMessage(
                                Message(
                                    localPK = localpkintern,
                                    id = serverrequest.data.messageId,
                                    msgType = serverrequest.data.msgType,

                                    content = serverrequest.data.content,
                                    poll = serverrequest.data.pollResponse?.toPollMessage(ownId),

                                    senderId = serverrequest.data.senderId,
                                    receiverId = serverrequest.data.receiverId,
                                    sendDate = serverrequest.data.sendDate.toString(),
                                    changeDate = serverrequest.data.lastChanged.toString(),
                                    deleted = serverrequest.data.deleted,
                                    groupMessage = serverrequest.data.groupMessage,
                                    answerId = serverrequest.data.answerId,
                                    sent = true,
                                    myMessage = true,
                                    readByMe = true,
                                    pictureUrl = existing?.pictureUrl,
                                    readers = serverrequest.data.readers.map {
                                        MessageReader(
                                            readerEntryId = 0L,
                                            messageId = serverrequest.data.messageId,
                                            readerId = it.userId,
                                            readDate = it.readAt.toString()
                                        )
                                    },
                                    // Bypasses /messages/sync - never let it advance the sync
                                    // cursor (MAX(version) over the messages table).
                                    version = existing?.version ?: 0L,
                                    clientMessageId = clientMessageIdIntern
                                )
                            )

                            if (serverrequest.data.msgType == MessageType.IMAGE) {
                                getPicturesForMessageIds(listOf(serverrequest.data.messageId))
                                pictureManager.deletePicture("unsent_" + localpkintern + PICTURE_FILE_NAME)
                            } else if (serverrequest.data.msgType == MessageType.AUDIO) {
                                getAudiosForMessageIds(listOf(serverrequest.data.messageId))

                                voiceFiles.delete("unsent_" + localpkintern + VOICEMSG_FILE_NAME)
                            }
                        }
                        null
                    }
                }
            }
        }.await()

    }


    private val sendOfflineLock = Mutex()

    /**
     * Send offline messages. Locks this function, and calls the sendmessage for every message.
     * No async, because multiple messages could be sent at the same time.
     * Always wait for the send lock to be unlocked, that way there can not be an unsent message
     * be retrieved from the db as unsent while it is already sending.
     */
    override suspend fun sendOfflineMessages(ownId: String, onError: suspend (DataError) -> Unit) {
        sendOfflineLock.withLock {

            //A chat whose message failed for an unclear reason is skipped for the rest of this
            //run, so its later messages never overtake it - the other chats keep sending
            val skippedChats = mutableSetOf<String>()

            //Oldest first
            for (queued in messageLocalDataSource.getUnsentMessages()) {

                while (sendMessageLock.isLocked) {
                    //If the message sending lock is active, do not send offline messages
                    //println("OFFLINE MESSAGE SENDING: Sending in progress, waiting for lock")
                    delay(15.milliseconds)
                }

                val chatKey = (if (queued.groupMessage) "group:" else "user:") + queued.receiverId
                if (chatKey in skippedChats) continue

                //Read again: a sync may have merged the server copy into the row meanwhile
                val m = messageLocalDataSource.getMessageById(queued.localPK)
                if (m == null || m.sent) continue

                //Has a server id, so it is a stuck edit, not a send (see retryStuckEdit)
                if (m.id != null) {
                    if (!retryStuckEdit(m)) return
                    continue
                }

                //A poll row whose poll no longer decodes (the type converter returns null for it) can
                //never be sent - drop it, or it would block the whole queue forever
                if (m.msgType == MessageType.POLL && m.poll == null) {
                    database.messageDao().deleteMessageEntityByPk(m.localPK)
                    continue
                }

                val content = when (m.msgType) {
                    MessageType.TEXT -> {
                        TextContent(m.content)
                    }

                    MessageType.IMAGE -> {
                        pictureManager.loadPictureFromStorage("unsent_" + m.localPK + PICTURE_FILE_NAME)
                            ?.let { image ->
                                ImageContent(
                                    image = image,
                                    text = m.content
                                )
                            }
                    }

                    MessageType.POLL -> {
                        //Null-checked above. Rebuilt with the shared mapper so sub polls and
                        //every other setting survive the resend
                        PollContent(m.poll!!.toNewPoll())
                    }

                    MessageType.AUDIO -> {
                        //readVoiceFile returns an empty array when the file can't be read
                        readVoiceFile("unsent_" + m.localPK + VOICEMSG_FILE_NAME)
                            .takeIf { it.isNotEmpty() }
                            ?.let { audio -> AudioContent(audio = audio) }
                    }

                    MessageType.SYSTEM -> error("SYSTEM messages are server-authored and are never queued locally as unsent")
                }

                //An image or voice message whose file is gone can never be sent - drop it like the
                //poll above, instead of sending a placeholder text to the chat partner
                if (content == null) {
                    loggingRepository.logWarning("Offline queue: dropped unsent ${m.msgType} message ${m.localPK}, its file is missing")
                    database.messageDao().deleteMessageEntityByPk(m.localPK)
                    continue
                }

                val error = sendMessageForResult(
                    empfaenger = m.receiverId,
                    gruppe = m.groupMessage,
                    content = content,
                    answerid = m.answerId,
                    localpk = m.localPK,
                    messageId = null,
                    ownId = ownId,
                    clientMessageId = m.clientMessageId
                ) ?: continue

                if (error.isTransient()) return //Retry everything later

                if (error.rejectsMessageForGood()) {
                    onError(error) //Already dropped by the send, this tells the user it is gone
                } else {
                    skippedChats += chatKey //Stays queued, a report here would repeat on every run
                }
            }
        }
    }


    /**
     * Serialises [syncMessages]'s paging loop. Two overlapping runs each read `since` from
     * MAX(version) before the other has written its page, so the slower one can upsert an
     * already-superseded copy of a message on top of the newer one - which is how a chat marked
     * read came back unread again. Media downloads stay outside the lock, they only add files.
     */
    private val messageSyncLock = Mutex()

    /**
     * Execute a message sync
     *
     * @param fetchMedia whether to immediately download images/audios for newly-synced
     * messages. Disabled during the full data sync (`DataSyncCoordinator.dataSync`) so that media
     * downloads happen as part of the MEDIA job (and its progress indicator) instead of inside
     * the MESSAGES job.
     */
    override suspend fun syncMessages(fetchMedia: Boolean) {

        val ownId = SessionCache.requireLoggedIn()?.userId ?: return
        receivedImageGallerySaver.ensureStartSet()

        val imagesToGet = mutableListOf<String>()
        val audiosToGet = mutableListOf<String>()

        messageSyncLock.withLock {

            var since = messageLocalDataSource.getLastSyncedMessageVersion()
            var moreMessages = true

            while (moreMessages) {

                val messageSyncResponse = messageRemoteDataSource.messageSync(since = since).trackConnectivity()

                when (messageSyncResponse) {
                    is DataResult.Error<*> -> {
                        loggingRepository.logWarning("messageid sync error: ${messageSyncResponse.error}")
                        break // Stop on error, never advance past a batch we failed to fetch
                    }

                    is DataResult.Success<MessageSyncResponse> -> {
                        val updatedMessages = messageSyncResponse.data.updatedMessages
                        val deletedMessages = messageSyncResponse.data.deletedMessages
                        moreMessages = messageSyncResponse.data.moreMessages

                        // Deletions can now arrive on any page, not just page 0. Apply them
                        // before the updates below so a crash mid-batch never leaves MAX(version)
                        // ahead of what was actually committed.
                        messageLocalDataSource.deleteMessages(deletedMessages)

                        // The whole page goes in as one batch: every separate write would invalidate
                        // the message table again and re-run the chat selector's query chain.
                        val sortedUpdates = updatedMessages.sortedBy { it.version }
                        val existingById = messageLocalDataSource
                            .getMessageEntitiesByIds(sortedUpdates.map { it.messageId })
                            .associateBy { it.id }

                        // A message of our own can arrive here before our own sendMessage() call for
                        // it has processed its response (dataSync runs fully in parallel with sends -
                        // nothing serializes them). Falling back to the pending row's clientMessageId
                        // (only ever populated on our own sends, and only ever echoed back to us by
                        // the server for our own messages) merges onto that row instead of creating a
                        // second, permanently-orphaned one.
                        val unmatchedClientMessageIds = sortedUpdates
                            .filter { existingById[it.messageId] == null }
                            .mapNotNull { it.clientMessageId }
                        val existingByClientMessageId = messageLocalDataSource
                            .getMessageEntitiesByClientMessageIds(unmatchedClientMessageIds)
                            .associateBy { it.clientMessageId }

                        val existingRows = sortedUpdates.associate { messageResponse ->
                            messageResponse.messageId to (existingById[messageResponse.messageId]
                                ?: messageResponse.clientMessageId?.let { existingByClientMessageId[it] })
                        }

                        messageLocalDataSource.upsertMessages(
                            sortedUpdates.map { messageResponse ->
                                val existing = existingRows[messageResponse.messageId]
                                messageResponse.toDomainMessage(
                                    ownId = ownId,
                                    existingLocalPK = existing?.localPK ?: 0L,
                                    existingPictureUrl = existing?.pictureUrl,
                                    existingAudioPath = existing?.audioPath,
                                    existingClientMessageId = existing?.clientMessageId,
                                    version = messageResponse.version
                                )
                            }
                        )

                        // Only media missing on this device: an update for a reaction or the read
                        // state must not download the file again. Expired media is gone on the
                        // server; a copy already on this device stays. Older than the
                        // auto-download window: only on a tap (the login sync stays small)
                        val now = getCurrentTimeMillisLong()
                        sortedUpdates.filter { messageResponse ->
                            !messageResponse.mediaExpired &&
                                isInMediaAutoDownloadWindow(messageResponse.sendDate, now) &&
                                existingRows[messageResponse.messageId]?.hasMediaFile() != true
                        }.forEach { messageResponse ->
                            when (messageResponse.msgType) {
                                MessageType.IMAGE -> imagesToGet += messageResponse.messageId
                                MessageType.AUDIO -> audiosToGet += messageResponse.messageId
                                else -> {}
                            }
                        }

                        // Always trust the envelope's watermark, never max(updatedMessages) - a
                        // page can be all deletions, in which case updatedMessages is empty but
                        // newVersion still advances.
                        since = messageSyncResponse.data.newVersion

                        //println("MessageIdSync finished, new messages: ${updatedMessages.size}")
                    }
                }
            }

            //println("Messagesync completed")

        }

        if (fetchMedia) {
            if (imagesToGet.isNotEmpty()) {
                println("Images to fetch: ${imagesToGet.size}")
                getPicturesForMessageIds(imagesToGet)
            }

            if (audiosToGet.isNotEmpty()) {
                println("Audios to fetch: ${audiosToGet.size}")
                getAudiosForMessageIds(audiosToGet)
            }
        }
    }

    // ─── Push apply / mark read ───────────────────────────────────────────────

    /**
     * Instantly upserts a message delivered via push notification (FCM/APNs) into Room, so a
     * chat opened before the next sync already shows it. Never overwrites an existing row and
     * never advances the sync cursor (version stays 0, the same trick
     * [MessageRepository.syncMessages] and the socket handler rely on) - the caller is still
     * expected to follow up with [MessageRepository.syncMessages], which replaces this
     * provisional row with the authoritative one (readers, reactions, real version).
     */
    override suspend fun applyPushMessage(decoded: DecodedNotification.Message) {
        if (SessionCache.requireLoggedIn()?.userId == null) return

        if (decoded.reaction) {
            applyPushReaction(decoded)
            return
        }

        // Only TEXT pushes carry enough content for a useful provisional row - IMAGE/AUDIO/POLL
        // wait for the real sync + media fetch instead of flashing an empty bubble.
        if (decoded.messageType != MessageType.TEXT) return

        // Never overwrite an already-synced or socket-delivered row.
        if (messageLocalDataSource.getMessageById(decoded.msgId) != null) return

        // Blank when the push came from a server that predates the plaintext `content` field.
        val content = decoded.content.ifBlank { return }

        val sendDate = (decoded.sendDate.takeIf { it > 0L } ?: getCurrentTimeMillisLong()).toString()

        messageLocalDataSource.upsertMessage(
            Message(
                id = decoded.msgId,
                msgType = MessageType.TEXT,
                content = content,
                senderId = decoded.senderId,
                // Group chat is identified by groupId, not the push's receiverId (the
                // recipient user) - see NotificationContentResolver.resolveMessage.
                receiverId = if (decoded.groupMessage) decoded.groupId else decoded.receiverId,
                groupMessage = decoded.groupMessage,
                answerId = decoded.answerId.ifBlank { null },
                sendDate = sendDate,
                changeDate = sendDate,
                sent = true,
                myMessage = false,
                readByMe = false,
                readers = emptyList(),
                reactions = emptyList(),
                version = 0L,
            )
        )
    }

    /** Applies a reaction push to an already-local message. Never creates a new row. */
    private suspend fun applyPushReaction(decoded: DecodedNotification.Message) {
        val existing = messageLocalDataSource.getMessageById(decoded.msgId) ?: return

        val emoji = decoded.content.ifBlank { return }

        messageLocalDataSource.upsertMessage(
            existing.copy(
                reactions = existing.reactions.filterNot { it.userId == decoded.senderId } +
                    Reaction(userId = decoded.senderId, content = emoji, reactedAt = getCurrentTimeMillisLong())
            )
        )
    }

    /**
     * Marks a whole chat read. The server is the single source of truth for read state: nothing
     * is written to Room here, the call only tells the server and then pulls the result back
     * through [MessageRepository.syncMessages], which rewrites `readByMe` from the authoritative
     * `readers` list.
     *
     * Writing it locally first used to lose a race against a parallel sync - opening a chat from
     * a notification kicks off a `DataSyncCoordinator.dataSync` at the same moment, and that sync
     * re-fetched the message before the server had processed the read, resetting `readByMe` to
     * false again.
     *
     * The pull is not optional: the server deliberately excludes the acting user from its own
     * MessageChange socket fan-out, so this device never hears about its own read receipt.
     *
     * @return true when the server accepted the read. False (offline, error) means nothing
     * changed anywhere and the caller is expected to try again later.
     */
    override suspend fun setAllChatMessagesRead(chatid: String, gruppe: Boolean, timestamp: String): Boolean {

        // externalScope (plan R2): started before the first suspension point, so the request and
        // the sync behind it finish even when the caller (e.g. a closed chat screen) is cancelled.
        return externalScope.async {
            SessionCache.requireLoggedIn() ?: return@async false

            val result = messageRemoteDataSource.setMessagesRead(chatid, gruppe, timestamp.toLong()).trackConnectivity()
            if (result !is DataResult.Success) {
                loggingRepository.logWarning("Setting chat $chatid read failed: ${(result as? DataResult.Error<*>)?.error}")
                return@async false
            }

            // With media: unlike the MESSAGES job in `DataSyncCoordinator.dataSync` there is no MEDIA job
            // behind this call, so a picture or voice message first seen by this sync would otherwise
            // stay undownloaded until the next full sync gets around to the missing-media backfill.
            syncMessages()
            true
        }.await()
    }

    /**
     * Moved from ChatViewModel.setAllMessagesRead, which ran this block in `applicationScope`
     * (plan R2): leaving the chat must not cancel the request, a request still queued behind
     * the lock, or the sync that pulls the server's read receipt back in.
     */
    override fun markChatReadInBackground(
        chatid: String,
        gruppe: Boolean,
        guard: MarkReadGuard,
        readNewestMessageId: () -> String?,
    ) {
        externalScope.launch {
            guard.mutex.withLock {
                val newestMessageId = readNewestMessageId()
                //Whoever held the lock before us may already have covered this exact state.
                if (newestMessageId != null && newestMessageId == guard.lastMarkedReadMessageId) {
                    return@withLock
                }

                val accepted = setAllChatMessagesRead(
                    chatid = chatid,
                    gruppe = gruppe,
                    timestamp = getCurrentTimeMillisString()
                )
                guard.lastMarkedReadMessageId = if (accepted) newestMessageId else null
            }
        }
    }
}

/** Status of a media download whose file the server deleted (media retention, 60 days). */
private const val HTTP_GONE = 410

/** The server turned the message down for good: it can never be sent, so it is dropped. */
private fun DataError.rejectsMessageForGood(): Boolean = when (this) {
    is DataError.BadRequest,
    is DataError.Conflict,
    is DataError.Forbidden,
    is DataError.NotFound,
    is DataError.PayloadTooLarge -> true
    else -> false
}
