@file:OptIn(ExperimentalUuidApi::class)

package org.lerchenflo.schneaggchatv3mp.chat.data

import io.github.lerchenflo.voicemessages.VoiceMessageFiles
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.io.Buffer
import kotlinx.io.RawSource
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import org.lerchenflo.schneaggchatv3mp.PICTURE_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.SENTFILE_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.VOICEMSG_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.asEmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.isNetworkerror
import org.lerchenflo.schneaggchatv3mp.app.domain.isTransient
import org.lerchenflo.schneaggchatv3mp.app.domain.rejectsForGood
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.chat.data.local.MessageLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.MessageEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.toMessage
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.MessageRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.MessageSyncResponse
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.PollEditRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.PollOptionDeleteRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.toPollCreateRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.toPollVoteRequest
import org.lerchenflo.schneaggchatv3mp.chat.domain.MarkReadGuard
import org.lerchenflo.schneaggchatv3mp.chat.domain.MembershipState
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageContent
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageContent.AudioContent
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageContent.FileContent
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageContent.ImageContent
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageContent.PollContent
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageContent.TextContent
import org.lerchenflo.schneaggchatv3mp.chat.domain.MAX_SENT_FILE_BYTES
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageFile
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.NewPoll
import org.lerchenflo.schneaggchatv3mp.chat.domain.PollMessage
import org.lerchenflo.schneaggchatv3mp.chat.domain.PollVote
import org.lerchenflo.schneaggchatv3mp.chat.domain.isInMediaAutoDownloadWindow
import org.lerchenflo.schneaggchatv3mp.chat.domain.loadsWithoutTap
import org.lerchenflo.schneaggchatv3mp.chat.domain.optionIdsRemovedBy
import org.lerchenflo.schneaggchatv3mp.chat.domain.toLocalPollMessage
import org.lerchenflo.schneaggchatv3mp.chat.domain.toNewPoll
import org.lerchenflo.schneaggchatv3mp.chat.domain.waitsAfterRefusal
import org.lerchenflo.schneaggchatv3mp.datasource.database.AppDatabase
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.MessageResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.MediaDownloadThrottle
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.OfflineQueue
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.QueuedAction
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.QueuedActionSender
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import org.lerchenflo.schneaggchatv3mp.utilities.format.getCurrentTimeMillisLong
import org.lerchenflo.schneaggchatv3mp.utilities.format.getCurrentTimeMillisString
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import org.lerchenflo.schneaggchatv3mp.utilities.media.writeWholeFile
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.DecodedNotification
import kotlin.concurrent.Volatile
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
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
 * that started them. Tests pass `backgroundScope`.
 * @param ioDispatcher for the send's success branch, which ran on `Dispatchers.IO`.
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
    private val messageHandler: MessageHandler,
    private val chatHistoryLoader: ChatHistoryLoader,
    private val offlineQueue: OfflineQueue,
    private val appVersion: AppVersion,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : MessageRepository, QueuedActionSender {

    init {
        externalScope.launch { messageHandler.deleteLeftoverOpenedFiles() }
    }

    /** The own changes to sent messages that still wait for the connection, oldest first. */
    private val waitingChangesFlow: Flow<List<QueuedAction.MessageChange>> =
        offlineQueue.waitingActions.map { actions -> actions.filterIsInstance<QueuedAction.MessageChange>() }

    /** Shows the waiting changes at once: reactions, votes, heard and edits on the message, a waiting delete hides it. */
    private fun Flow<List<Message>>.withWaitingChanges(): Flow<List<Message>> =
        combine(this, waitingChangesFlow, SessionCache.ownUserIdFlow) { messages, changes, ownUserId ->
            if (changes.isEmpty() || ownUserId == null) return@combine messages
            val changesByMessage = changes.groupBy { it.messageId }
            messages.mapNotNull { message ->
                val waiting = message.id?.let { changesByMessage[it] } ?: return@mapNotNull message
                waiting.fold(message as Message?) { current, change -> current?.withWaitingChange(change, ownUserId) }
            }
        }

    /** Null when the change deletes the message. */
    private fun Message.withWaitingChange(change: QueuedAction.MessageChange, ownUserId: String): Message? = when (change) {
        is QueuedAction.MessageReaction -> withWaitingReaction(ownUserId, change.content, change.add, change.reactedAt)
        is QueuedAction.PollOptionVote -> withWaitingVote(ownUserId, change.optionId, change.selected, change.votedAt)
        is QueuedAction.MessageHeard -> withWaitingHeard(ownUserId, change.heardAt)
        is QueuedAction.MessageEdit -> withWaitingEdit(change.content)
        is QueuedAction.MessageDelete -> null
    }

    // ─── Reads ────────────────────────────────────────────────────────────────

    override fun getMessagesByChatIdFlow(chatId: String, limit: Int): Flow<List<Message>> =
        messageLocalDataSource.getMessagesByChatIdFlow(chatId, limit).withWaitingChanges()

    override suspend fun getMessageCountSince(chatId: String, sinceMillis: Long): Int =
        messageLocalDataSource.getMessageCountSince(chatId, sinceMillis)

    override suspend fun getOldestUnreadSendDate(chatId: String): Long? =
        messageLocalDataSource.getOldestUnreadSendDate(chatId)

    override suspend fun getMessageById(id: String): Message? =
        messageLocalDataSource.getMessageById(id)

    override suspend fun getMessagesByIds(ids: List<String>): List<Message> =
        messageLocalDataSource.getMessageEntitiesByIds(ids).map { it.toMessage() }

    override fun getImageMessagesForChatFlow(chatId: String): Flow<List<Message>> =
        messageLocalDataSource.getImageMessagesForChatFlow(chatId).withWaitingChanges()

    override fun getMessagesOfTypeForChatFlow(chatId: String, type: MessageType): Flow<List<Message>> =
        messageLocalDataSource.getMessagesOfTypeForChatFlow(chatId, type).withWaitingChanges()

    override fun getMessageCountForChatFlow(chatId: String): Flow<Int> =
        messageLocalDataSource.getMessageCountForChatFlow(chatId)

    override fun getLinkCandidateMessagesForChatFlow(chatId: String): Flow<List<Message>> =
        messageLocalDataSource.getLinkCandidateMessagesForChatFlow(chatId).withWaitingChanges()

    // ─── Loaded history ───────────────────────────────────────────────────────

    override suspend fun loadOlderMessages(chatId: String): EmptyDataResult<DataError> =
        chatHistoryLoader.loadOlderMessages(chatId)

    override fun isChatHistoryCompleteFlow(chatId: String): Flow<Boolean> =
        messageLocalDataSource.isHistoryCompleteFlow(chatId)

    override suspend fun loadFullHistory(mayContinue: () -> Boolean) {
        if (chatHistoryLoader.loadAllHistory(mayContinue)) fetchMissingMessageMedia()
        if (isEveryHistoryLoaded()) messageHandler.deleteStrayMediaFiles()
    }

    /**
     * Whether every message this device can load is here, so a file no message uses may go (user,
     * 2026-12-21). Cursor 0: the first message load has not run yet (new or wiped database), so no
     * edge exists and nothing counts as loaded.
     */
    private suspend fun isEveryHistoryLoaded(): Boolean =
        messageLocalDataSource.getMessageSyncCursor() != 0L && messageLocalDataSource.isEveryActiveHistoryComplete()

    // ─── Media ────────────────────────────────────────────────────────────────

    override suspend fun getPicturesForMessageIds(ids: List<String>){
        ids.forEach { messageId ->
            val savefilename = messageId + PICTURE_FILE_NAME

            when (val picture = mediaDownloadThrottle.download { messageRemoteDataSource.getImageForImageMessage(messageId) }.trackConnectivity()) {
                is DataResult.Error<*> -> onMediaDownloadError(messageId, picture.error, "Picture")
                is DataResult.Success<ByteArray> -> {
                    // Read before the path is stored, so the saver sees whether this is the first download
                    val storedMessage = messageLocalDataSource.getMessageById(messageId)
                    if (storedMessage?.isViewOnceGone == true) return@forEach // Opened while it loaded
                    val filepath = pictureManager.savePictureToStorage(picture.data, savefilename)

                    if (!linkMediaFile(messageId, savefilename, MessageType.IMAGE)) return@forEach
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
                    if (messageLocalDataSource.getMessageById(messageId)?.isViewOnceGone == true) return@forEach // Opened while it loaded
                    voiceFiles.save(savefilename, audio.data)
                    // Persist the bare filename, not the absolute container path: on iOS the
                    // container UUID in an absolute path changes across reinstalls/updates and
                    // would go stale. The absolute path is re-derived at use-time.
                    linkMediaFile(messageId, savefilename, MessageType.AUDIO)
                }
            }
        }
    }

    /**
     * Own queue for the files of messages: one can take minutes, and in the shared
     * [mediaDownloadThrottle] every picture and voice message would wait behind it.
     */
    private val fileDownloads = MediaDownloadThrottle()

    override suspend fun getFilesForMessageIds(ids: List<String>) {
        ids.forEach { messageId ->
            val fileName = messageId + SENTFILE_FILE_NAME
            val download = fileDownloads.download {
                withFileProgress(messageId) { onProgress ->
                    // Sync, socket and a tap can ask for the same file: whoever waited finds it here
                    val file = if (voiceFiles.exists(fileName)) DataResult.Success(Unit)
                    else messageRemoteDataSource.downloadFileOfFileMessage(messageId, voiceFiles.directory, fileName, onProgress).trackConnectivity()
                    file.onSuccess {
                        // Its sender can delete the message while the file still loads, or it was opened meanwhile
                        linkMediaFile(messageId, fileName, MessageType.FILE)
                    }
                }
            }
            if (download is DataResult.Error) onMediaDownloadError(messageId, download.error, "File")
        }
    }

    /**
     * Stores that the file [fileName] belongs to message [messageId], or deletes it when the message may not have
     * it any more (deleted, or a view-once message opened meanwhile).
     * @return false when the file was deleted
     * Keywords: link, media, file, picture, voice, message, store
     */
    private suspend fun linkMediaFile(messageId: String, fileName: String, type: MessageType): Boolean {
        if (messageLocalDataSource.updateMediaPath(messageId, fileName)) return true
        if (type == MessageType.IMAGE) pictureManager.deletePicture(fileName) else voiceFiles.delete(fileName)
        return false
    }

    /**
     * The server has the content of message [messageId] no more. A view-once message loses its file here too,
     * else the next missing-media check would show it again.
     * Keywords: media, expired, gone, 410, view once, delete, file
     */
    private suspend fun expireMedia(messageId: String) {
        messageLocalDataSource.markMediaExpired(messageId)
        val message = messageLocalDataSource.getMessageById(messageId) ?: return
        if (message.isViewOnceGone) messageHandler.deleteMediaFiles(listOf(message))
    }

    private val _fileProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    override val fileProgress: StateFlow<Map<String, Float>> = _fileProgress.asStateFlow()

    /**
     * Shows [key] in [fileProgress] while [transfer] runs, from 0 on. The function [transfer] gets takes the
     * finished part, 0 to 1, as often as it likes: only a new whole percent changes the state.
     * Keywords: file, progress, percent, upload, download, state
     */
    private suspend fun <T> withFileProgress(key: String, transfer: suspend (onProgress: (Float) -> Unit) -> T): T {
        _fileProgress.update { it + (key to 0f) }
        try {
            return transfer { part ->
                val wholePercent = (part * 100).toInt() / 100f
                if (_fileProgress.value[key] != wholePercent) _fileProgress.update { it + (key to wholePercent) }
            }
        } finally {
            _fileProgress.update { it - key }
        }
    }

    /**
     * Get missing message media (On ios after update installation, there are no more pictures).
     * Image-message part of the MEDIA job in DataSyncCoordinator.dataSync (was AppRepository.getMissingPics),
     * then all of getMissingAudios - each in its own scope, so the audio check still starts once the
     * image downloads are done. Files load in the app scope, nothing waits for them.
     * Keywords: missing, media, download, pictures, voice, files, sync
     */
    override suspend fun fetchMissingMessageMedia() {
        startMissingFileDownloads()

        coroutineScope {
            val missingImageMessageIds = linkOrListForDownload(messageLocalDataSource.getShownMessagesOfType(MessageType.IMAGE))
            if (missingImageMessageIds.isNotEmpty()) {
                launch { getPicturesForMessageIds(missingImageMessageIds) }
            }
        }

        coroutineScope {
            val missingAudioMessageIds = linkOrListForDownload(messageLocalDataSource.getShownMessagesOfType(MessageType.AUDIO))
            if (missingAudioMessageIds.isNotEmpty()) {
                launch { getAudiosForMessageIds(missingAudioMessageIds) }
            }
        }
    }

    /** The download of missing files, null before the first one. */
    @Volatile
    private var missingFileDownloads: Job? = null

    /** Missing files are not loaded by themselves before this moment, null = now. A tap always loads. */
    @Volatile
    private var missingFilesPausedUntil: TimeMark? = null

    /**
     * Downloads the missing files in the app scope. Does nothing while an earlier run still goes on, or within
     * [FILE_RETRY_PAUSE] of one that left files missing: a broken download makes the app reconnect and sync
     * again, which would start the same file from zero without a break.
     * Keywords: missing, files, download, retry, pause, sync
     */
    private fun startMissingFileDownloads() {
        if (missingFileDownloads?.isActive == true || missingFilesPausedUntil?.hasNotPassedNow() == true) return
        missingFileDownloads = externalScope.launch {
            getFilesForMessageIds(missingFileIds())
            if (missingFileIds().isNotEmpty()) missingFilesPausedUntil = TimeSource.Monotonic.markNow() + FILE_RETRY_PAUSE
        }
    }

    /**
     * Ids of the file messages whose file should be here but is not, see [linkOrListForDownload].
     * Keywords: missing, files, messages, ids, download
     */
    private suspend fun missingFileIds(): List<String> =
        linkOrListForDownload(messageLocalDataSource.getShownMessagesOfType(MessageType.FILE))

    /**
     * Of these image, voice or file messages, the ids whose file must be downloaded. A file still on this
     * device under the message's own name is linked instead, also when the server deleted it already.
     * Expired media is gone on the server (410), so it is never requested again; outside the
     * auto-download window (older than 7 days off Wi-Fi) only on a tap.
     * Keywords: media, missing, download, link, device, expired
     */
    private suspend fun linkOrListForDownload(messages: List<Message>): List<String> {
        val now = getCurrentTimeMillisLong()
        val onWifi = appVersion.isOnWifi()
        return messages.filter { it.id != null && !it.isViewOnceGone && it.loadsWithoutTap() && !it.hasMediaFile() }.mapNotNull { message ->
            val id = message.id!!
            val onDevice = messageHandler.mediaFileOnDevice(id, message.msgType)
            when {
                onDevice != null -> {
                    messageLocalDataSource.updateMediaPath(id, onDevice)
                    null
                }
                message.mediaExpired || !isInMediaAutoDownloadWindow(message.getSendDateAsLong(), now, onWifi) -> null
                else -> id
            }
        }
    }

    /**
     * A 410 (no own DataError type, it reaches us as Unknown) means the server deleted the file
     * (media older than 60 days) before the sync told us, a 403 in a group the own user left means
     * the server refuses its media for good (`CHAT_NOT_MEMBER`): the message is marked
     * expired so it is never requested again and shows "not available". Anything else is retried by
     * the next missing-media check.
     */
    private suspend fun onMediaDownloadError(messageId: String, error: DataError, mediaKind: String) {
        if (error.errorCode == HTTP_GONE || (error is DataError.Forbidden && isInLeftChat(messageId))) {
            expireMedia(messageId)
        } else {
            loggingRepository.logWarning("$mediaKind error for messageid $messageId")
        }
    }

    private suspend fun isInLeftChat(messageId: String): Boolean {
        val chatId = messageLocalDataSource.getMessageById(messageId)?.chatId ?: return false
        return database.chatDao().getChatById(chatId)?.membershipState == MembershipState.LEFT
    }

    /** Whether the picture, voice or sent file of this stored message is on this device. */
    private fun Message.hasMediaFile(): Boolean = when (msgType) {
        MessageType.IMAGE -> pictureManager.checkImageExists(mediaPath.orEmpty())
        MessageType.AUDIO, MessageType.FILE -> voiceFiles.exists(mediaPath.orEmpty())
        else -> false
    }

    // ─── View once ────────────────────────────────────────────────────────────

    override suspend fun openViewOnce(messageId: String, stillWanted: () -> Boolean): DataResult<Message?, DataError> {
        // externalScope: once the server noted it, the content must leave the device even if the screen closes
        return externalScope.async {
            val message = withMediaFile(messageId)
            when {
                message == null || message.isViewOnceGone -> DataResult.Success(null)
                message.msgType != MessageType.TEXT && !message.hasMediaFile() -> DataResult.Error(
                    if (SessionCache.isOnline()) DataError.Unknown(debugInfo = "File of view-once message $messageId not loaded")
                    else DataError.NoInternetConnection
                )
                else -> openLoadedViewOnce(messageId, message, stillWanted)
            }
        }.await()
    }

    /**
     * The stored message, with its picture, voice or sent file downloaded if it was missing and can be loaded.
     * Keywords: message, media, file, download, view once
     */
    private suspend fun withMediaFile(messageId: String): Message? {
        val stored = messageLocalDataSource.getMessageById(messageId) ?: return null
        if (stored.mediaExpired || stored.hasMediaFile()) return stored
        when (stored.msgType) {
            MessageType.IMAGE -> getPicturesForMessageIds(listOf(messageId))
            MessageType.AUDIO -> getAudiosForMessageIds(listOf(messageId))
            MessageType.FILE -> getFilesForMessageIds(listOf(messageId))
            else -> return stored
        }
        return messageLocalDataSource.getMessageById(messageId)
    }

    /**
     * Tells the server that [message] was opened, unless it is not [stillWanted] any more. Its file is copied
     * first: storing the server's answer deletes the message's own one. The text only comes with that answer.
     * @return the message with its content; null when it is not opened or has no content any more, like a text
     * another own device opened more than an hour ago
     * Keywords: open, view once, server, copy, file, text
     */
    private suspend fun openLoadedViewOnce(
        messageId: String,
        message: Message,
        stillWanted: () -> Boolean,
    ): DataResult<Message?, DataError> {
        val opened = try {
            message.copy(mediaPath = copyForViewing(messageId, message))
        } catch (e: Exception) {
            // Storage full or file not readable: not opened, so nothing is lost
            currentCoroutineContext().ensureActive()
            loggingRepository.logWarning("View-once message $messageId not copied for viewing: ${e.message}")
            return DataResult.Error(DataError.Unknown(debugInfo = e.message))
        }
        if (!stillWanted()) {
            deleteViewingCopy(opened)
            return DataResult.Success(null)
        }
        return when (val response = reportOpened(messageId)) {
            is DataResult.Success -> {
                val text = messageHandler.openedText(response.data)
                applyWriteResponse(response.data)
                DataResult.Success(opened.copy(content = text).takeUnless { it.isText() && text.isEmpty() })
            }
            is DataResult.Error -> {
                deleteViewingCopy(opened)
                if (response.error.errorCode == HTTP_GONE) {
                    expireMedia(messageId)
                    DataResult.Success(null)
                } else {
                    response
                }
            }
        }
    }

    /**
     * Tells the server that message [messageId] was opened. Without a usable answer it may have noted it all
     * the same, and the content would be lost unseen, so it is asked again: a repeated call changes nothing.
     * Not when the device was offline already, then the popup comes at once.
     * Keywords: open, view once, server, retry, repeat, timeout
     */
    private suspend fun reportOpened(messageId: String): DataResult<MessageResponse, DataError> {
        var triesLeft = if (SessionCache.isOnline()) OPEN_TRIES else 1
        while (true) {
            val response = messageRemoteDataSource.openMessage(messageId).trackConnectivity()
            triesLeft--
            val answered = response is DataResult.Success ||
                response is DataResult.Error && !response.error.isNetworkerror() &&
                response.error !is DataError.ServerError && response.error !is DataError.SerializationError
            if (answered || triesLeft <= 0) return response
            delay(OPEN_RETRY_PAUSE)
        }
    }

    /**
     * Copies the picture, voice or sent file of [message] to a name of its own ([OPENED_MEDIA_PREFIX]). Throws when
     * the file can't be read or written.
     * @return the name of the copy, null for a text
     * Keywords: copy, picture, voice, file, view once, opened
     */
    private suspend fun copyForViewing(messageId: String, message: Message): String? {
        val storedName = message.mediaPath.orEmpty()
        return when (message.msgType) {
            MessageType.IMAGE -> "$OPENED_MEDIA_PREFIX$messageId$PICTURE_FILE_NAME".also { copyName ->
                val picture = checkNotNull(pictureManager.loadPictureFromStorage(storedName)) { "Picture not readable" }
                pictureManager.savePictureToStorage(picture, copyName)
            }
            MessageType.AUDIO -> "$OPENED_MEDIA_PREFIX$messageId$VOICEMSG_FILE_NAME".also { copyName ->
                voiceFiles.save(copyName, voiceFiles.readBytes(storedName))
            }
            MessageType.FILE -> "$OPENED_MEDIA_PREFIX$messageId$SENTFILE_FILE_NAME".also { copyName ->
                // Piece by piece, a file is too large for memory
                val copied = copyIntoStorage(copyName) { SystemFileSystem.source(Path(voiceFiles.path(storedName))) }
                check(copied is DataResult.Success) { "File not copied" }
            }
            else -> null
        }
    }

    override suspend fun keepViewOncePicture(messageId: String): DataResult<Boolean, DataError> =
        // externalScope: the answer must be stored even if the chat closes meanwhile
        externalScope.async {
            when (val response = messageRemoteDataSource.keepMessage(messageId).trackConnectivity()) {
                is DataResult.Success -> {
                    // Its socket message may have been faster, then that one loads the picture
                    if (applyWriteResponse(response.data)?.isKeptPictureToLoad == true) {
                        externalScope.launch { getPicturesForMessageIds(listOf(messageId)) }
                    }
                    DataResult.Success(true)
                }
                is DataResult.Error -> if (response.error.errorCode == HTTP_GONE) DataResult.Success(false) else response
            }
        }.await()

    override fun closeViewOnce(opened: Collection<Message>) {
        externalScope.launch { opened.forEach { deleteViewingCopy(it) } }
    }

    /**
     * Deletes the file [copyForViewing] made for [opened].
     * Keywords: delete, file, view once, opened, picture, voice
     */
    private suspend fun deleteViewingCopy(opened: Message) {
        val copyName = opened.mediaPath?.takeIf { it.startsWith(OPENED_MEDIA_PREFIX) } ?: return
        if (opened.msgType == MessageType.IMAGE) pictureManager.deletePicture(copyName) else voiceFiles.delete(copyName)
    }

    // ─── Cleanup ──────────────────────────────────────────────────────────────

    /**
     * The purge DataSyncCoordinator.dataSync runs after its jobs: a message write may have
     * re-inserted rows of a deleted chat right after the chat sync's own delete.
     */
    override suspend fun deleteMessagesForChats(chatIds: List<String>) {
        chatIds.forEach { messageLocalDataSource.deleteMessagesForChat(it) }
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
            // Through the offline queue, never by marking the row unsent: that would resend it as a new message
            return offlineQueue.submit(
                QueuedAction.MessageEdit(messageId = message.id!!, chatId = message.chatId, content = newContent)
            ).asEmptyDataResult()
        }

    }

    private suspend fun sendEdit(edit: QueuedAction.MessageEdit): EmptyDataResult<DataError> =
        messageRemoteDataSource.editMessage(
            messageId = edit.messageId,
            newContent = messageHandler.encodeOutgoing(edit.content, edit.chatId),
        ).onSuccess { response -> applyWriteResponse(response) }
            .asEmptyDataResult()

    override suspend fun deleteLocalMessage(localpk: Long) {
        val message = messageLocalDataSource.getMessageById(localpk)
        messageLocalDataSource.deleteMessage(localpk)
        fileUploads.value[localpk]?.cancel()
        message?.let { deleteUnsentMedia(localpk, it.msgType) }
    }

    override suspend fun deleteMessage(messageId: String): EmptyDataResult<DataError> {
        val message = messageLocalDataSource.getMessageById(messageId) ?: return DataResult.Success(Unit)
        return offlineQueue.submit(QueuedAction.MessageDelete(messageId = messageId, chatId = message.chatId)).asEmptyDataResult()
    }

    private suspend fun sendDelete(delete: QueuedAction.MessageDelete): EmptyDataResult<DataError> =
        messageRemoteDataSource.deleteMessage(messageId = delete.messageId)
            // The answer is the tombstone: merged like every row, so the message is hidden and its media deleted
            .onSuccess { tombstone -> applyWriteResponse(tombstone) }
            .asEmptyDataResult()

    /** Puts the own reaction on, or takes it off when it is there, waiting changes included. */
    override suspend fun reactToMessage(messageId: String, content: String): EmptyDataResult<DataError> {
        val ownId = SessionCache.requireLoggedIn()?.userId ?: return DataResult.Success(Unit)
        val message = messageWithWaitingChanges(messageId) ?: return DataResult.Success(Unit)
        val isOn = message.reactions.any { it.userId == ownId && it.content == content }
        return offlineQueue.submit(
            QueuedAction.MessageReaction(
                messageId = messageId,
                chatId = message.chatId,
                content = content,
                add = !isOn,
                reactedAt = Clock.System.now().toEpochMilliseconds(),
            )
        ).asEmptyDataResult()
    }

    private suspend fun sendReaction(reaction: QueuedAction.MessageReaction): EmptyDataResult<DataError> =
        messageRemoteDataSource.reactToMessage(messageId = reaction.messageId, content = reaction.content, add = reaction.add)
            .onSuccess { response -> applyWriteResponse(response) }
            .asEmptyDataResult()

    /** A vote on an existing option goes through the offline queue; a new custom option needs the server's id, so online only. */
    override suspend fun votePoll(ownId: String, pollVote: PollVote): EmptyDataResult<DataError> {
        val optionId = pollVote.id
            ?: return messageRemoteDataSource.votePoll(pollVote.toPollVoteRequest()).trackConnectivity()
                .onSuccess { messageHandler.applyWriteResponse(it, ownId) }
                .asEmptyDataResult()
        val message = messageLocalDataSource.getMessageById(pollVote.messageId) ?: return DataResult.Success(Unit)
        return offlineQueue.submit(
            QueuedAction.PollOptionVote(
                messageId = pollVote.messageId,
                chatId = message.chatId,
                optionId = optionId,
                selected = pollVote.selected,
                votedAt = Clock.System.now().toEpochMilliseconds(),
            )
        ).asEmptyDataResult()
    }

    private suspend fun sendVote(vote: QueuedAction.PollOptionVote): EmptyDataResult<DataError> {
        val ownId = SessionCache.requireLoggedIn()?.userId
            ?: return DataResult.Error(DataError.Unauthorized(debugInfo = "Not logged in"))
        val request = PollVote(
            messageId = vote.messageId,
            id = vote.optionId,
            text = null,
            maxAllowedAnswers = null,
            selected = vote.selected,
        ).toPollVoteRequest()
        return messageRemoteDataSource.votePoll(request)
            .onSuccess { messageHandler.applyWriteResponse(it, ownId) }
            .asEmptyDataResult()
    }

    override suspend fun markHeard(messageId: String) {
        val ownId = SessionCache.requireLoggedIn()?.userId ?: return
        val message = messageWithWaitingChanges(messageId) ?: return
        if (!message.isAudio() || message.viewOnce || message.myMessage || message.isOpenedById(ownId)) return
        offlineQueue.submit(
            QueuedAction.MessageHeard(
                messageId = messageId,
                chatId = message.chatId,
                heardAt = Clock.System.now().toEpochMilliseconds(),
            )
        )
    }

    /**
     * Tells the server that a voice message was heard. It is the same call as opening a view-once message.
     * Keywords: voice, heard, played, send, server, queue
     */
    private suspend fun sendHeard(heard: QueuedAction.MessageHeard): EmptyDataResult<DataError> =
        messageRemoteDataSource.openMessage(heard.messageId)
            .onSuccess { response -> applyWriteResponse(response) }
            .asEmptyDataResult()

    /** The stored message as the chat shows it, own waiting changes included; null when unknown or deleted. */
    private suspend fun messageWithWaitingChanges(messageId: String): Message? {
        val message = messageLocalDataSource.getMessageById(messageId) ?: return null
        return flowOf(listOf(message)).withWaitingChanges().first().firstOrNull()
    }

    // ─── Offline queue sender ─────────────────────────────────────────────────

    override fun handles(action: QueuedAction): Boolean = action is QueuedAction.MessageChange

    override suspend fun send(action: QueuedAction): EmptyDataResult<DataError> = when (action) {
        is QueuedAction.MessageReaction -> sendReaction(action)
        is QueuedAction.PollOptionVote -> sendVote(action)
        is QueuedAction.MessageHeard -> sendHeard(action)
        is QueuedAction.MessageEdit -> sendEdit(action)
        is QueuedAction.MessageDelete -> sendDelete(action)
        else -> DataResult.Error(DataError.BadRequest(debugInfo = "Not a message change: $action"))
    }

    override suspend fun deletePollOption(ownId: String, messageId: String, optionId: String): EmptyDataResult<DataError> =
        messageRemoteDataSource.deletePollOption(
            PollOptionDeleteRequest(messageId = messageId, optionId = optionId)
        ).trackConnectivity()
            .onSuccess { messageHandler.applyWriteResponse(it, ownId) }
            .asEmptyDataResult()

    override suspend fun editPoll(ownId: String, messageId: String, original: PollMessage, edited: NewPoll): EmptyDataResult<DataError> =
        messageRemoteDataSource.editPoll(
            PollEditRequest(
                messageId = messageId,
                poll = edited.toPollCreateRequest(),
                deletedOptionIds = original.optionIdsRemovedBy(edited),
            )
        ).trackConnectivity()
            .onSuccess { messageHandler.applyWriteResponse(it, ownId) }
            .asEmptyDataResult()

    /** Stores the server's answer to an own edit or reaction. Null when nobody is logged in. */
    private suspend fun applyWriteResponse(response: MessageResponse): InboundResult? {
        val ownId = SessionCache.requireLoggedIn()?.userId ?: return null
        return messageHandler.applyWriteResponse(response, ownId)
    }

    // ─── Send / offline queue / sync ──────────────────────────────────────────

    private val sendMessageLock = Mutex()

    /** Files have their own line: one can upload for minutes, everything sent after it overtakes it (user, 2027-01-01). */
    private val sendFileLock = Mutex()

    /**
     * The line a message of [type] waits in.
     * Keywords: send, lock, queue, order, file, message type
     */
    private fun sendLock(type: MessageType): Mutex = if (type == MessageType.FILE) sendFileLock else sendMessageLock

    /**
     * @param localpk Local pk, only pass if already in db
     * @param clientMessageId Send idempotency key of an already-queued message. REQUIRED when
     * [localpk] is non-zero (a resend) - reusing the row's original key is the entire mechanism
     * that lets the server recognize a retry; silently minting a new one here for a resend would
     * defeat it. Never pass this for a brand-new message - one is minted below.
     *
     */
    override suspend fun sendMessage(ownId: String, messageId: String?, chatId: String, content: MessageContent, answerid: String?, localpk: Long, clientMessageId: String?): EmptyDataResult<DataError> {
        return sendMessageForResult(ownId, messageId, chatId, content, answerid, localpk, clientMessageId).toSendResult()
    }

    override suspend fun sendVoiceMessage(ownId: String, chatId: String, recordingPath: String, answerid: String?, viewOnce: Boolean): EmptyDataResult<DataError> {
        // externalScope: the file read is part of the send, so it must not die with the caller either
        return externalScope.async {
            val content = AudioContent(readVoiceFile(recordingPath), viewOnce)
            val clientMessageId = Uuid.random().toString()
            // Stored here already, so the recording is gone before a slow send, not after it
            val localPK = storeUnsentMessage(
                unsentMessageEntity(ownId, null, chatId, content, answerid, clientMessageId),
                content,
            )
            if (content.audio.isNotEmpty() && voiceFiles.exists(unsentVoiceName(localPK))) deleteRecording(recordingPath)
            sendMessageForResult(ownId, null, chatId, content, answerid, localPK, clientMessageId).toSendResult()
        }.await()
    }

    override suspend fun sendFile(
        ownId: String,
        chatId: String,
        fileName: String,
        text: String,
        answerid: String?,
        viewOnce: Boolean,
        open: () -> RawSource,
    ): EmptyDataResult<DataError> {
        // externalScope: see sendVoiceMessage. UNDISPATCHED: files sent together queue at the lock in their order
        return externalScope.async(start = CoroutineStart.UNDISPATCHED) {
            val clientMessageId = Uuid.random().toString()
            val stored = pickedFileLock.withLock {
                // Copied before the message gets its row: a file from a cloud app can take minutes to read,
                // and storeUnsentLock would hold up every other message that long
                val copyName = "$PICKED_MEDIA_PREFIX${Uuid.random()}$SENTFILE_FILE_NAME"
                val size = when (val copied = copyIntoStorage(copyName, open)) {
                    is DataResult.Error -> return@async copied
                    is DataResult.Success -> copied.data
                }
                val content = FileContent(voiceFiles.path(copyName), MessageFile(fileName, size), text, viewOnce)
                content to storeUnsentMessage(
                    unsentMessageEntity(ownId, null, chatId, content, answerid, clientMessageId),
                    content,
                )
            }
            val (content, localPK) = stored
            sendMessageForResult(ownId, null, chatId, content, answerid, localPK, clientMessageId).toSendResult()
        }.await()
    }

    /** Held while a picked file is copied and stored, so files sent together keep their order, however large they are. */
    private val pickedFileLock = Mutex()

    /**
     * Copies what [open] reads to [fileName] in the app's file folder, in pieces. On an error no file is left.
     * @return the size in bytes, or the errors of [MessageRepository.sendFile]
     * Keywords: copy, file, storage, pieces, size, limit, picked
     */
    private suspend fun copyIntoStorage(fileName: String, open: () -> RawSource): DataResult<Long, DataError> =
        withContext(ioDispatcher) {
            try {
                var size = 0L
                writeWholeFile(voiceFiles.directory, fileName) { target ->
                    open().use { source ->
                        val piece = Buffer()
                        while (true) {
                            val read = source.readAtMostTo(piece, COPY_PIECE_BYTES)
                            if (read == -1L) break
                            size += read
                            if (size > MAX_SENT_FILE_BYTES) return@withContext DataResult.Error(DataError.PayloadTooLarge())
                            target.write(piece, read)
                            currentCoroutineContext().ensureActive()
                        }
                        if (size == 0L) return@withContext DataResult.Error(DataError.BadRequest(debugInfo = "Picked file is empty"))
                    }
                }
                DataResult.Success(size)
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                loggingRepository.logWarning("Picked file not readable: ${e.message}")
                DataResult.Error(DataError.Unknown(debugInfo = e.message))
            }
        }

    /** For a recording whose message has its own copy: nothing reads the recording any more. */
    private suspend fun deleteRecording(recordingPath: String) {
        try {
            voiceFiles.delete(recordingPath)
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            loggingRepository.logWarning("Recording of a stored voice message not deleted: ${e.message}")
        }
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

    /**
     * [sendMessage] that also reports the outcome: null when sent, else the server's error.
     * A new message is stored before it waits for its [sendLock]: an earlier message on a slow
     * connection can hold that lock for a long time, and closing the app must not lose this one.
     */
    private suspend fun sendMessageForResult(ownId: String, messageId: String?, chatId: String, content: MessageContent, answerid: String?, localpk: Long, clientMessageId: String?): DataError? {

        // externalScope: started before the first suspension point, so the send
        // finishes even when the caller (e.g. a closed chat screen) is cancelled meanwhile.
        return externalScope.async {
            val clientMessageIdIntern = if (localpk != 0L) { //Already upserted to db
                requireNotNull(clientMessageId) {
                    "Resending an already-queued message (localPK=$localpk) must reuse its stored clientMessageId"
                }
            } else {
                //Generate random uuid per message for server side checking, pass when sending.
                //Randomuuid because localpk will be reset on db drop, invisible despawned messages when multi device user
                Uuid.random().toString()
            }

            //Nachricht hot scho a pk vo da db, also scho din
            val localpkintern = if (localpk != 0L) localpk else {
                storeUnsentMessage(unsentMessageEntity(ownId, messageId, chatId, content, answerid, clientMessageIdIntern), content)
            }

            sendLock(content.messageType()).withLock {
                //The offline queue can send or drop the stored row while this send waits for the lock
                val stored = messageLocalDataSource.getMessageById(localpkintern)
                if (stored == null || stored.sent) return@withLock null

                val serverrequest = when (content) {
                    is PollContent -> {
                        messageRemoteDataSource.sendPollMessageToServer(
                            chatId = chatId,
                            content = content.poll.toPollCreateRequest(),
                            answerid = answerid,
                            clientMessageId = clientMessageIdIntern
                        )
                    }
                    is TextContent -> {
                        messageRemoteDataSource.sendTextMessageToServer(
                            messageId = messageId,
                            chatId = chatId,
                            content = messageHandler.encodeOutgoing(content.message, chatId),
                            answerid = answerid,
                            clientMessageId = clientMessageIdIntern,
                            viewOnce = content.viewOnce,
                        )
                    }

                    is ImageContent -> {
                        messageRemoteDataSource.sendImageMessageToServer(
                            chatId = chatId,
                            image = content.image,
                            text = content.text,
                            answerid = answerid,
                            clientMessageId = clientMessageIdIntern,
                            viewOnce = content.viewOnce,
                        )
                    }

                    is AudioContent -> {
                        messageRemoteDataSource.sendAudioMessageToServer(
                            chatId = chatId,
                            audio = content.audio,
                            answerid = answerid,
                            clientMessageId = clientMessageIdIntern,
                            viewOnce = content.viewOnce,
                        )
                    }

                    is FileContent -> {
                        uploadUnlessDeleted(localpkintern) {
                            val unsentFile = unsentFileName(localpkintern)
                            withFileProgress(unsentFile) { onProgress ->
                                messageRemoteDataSource.sendFileMessageToServer(
                                    chatId = chatId,
                                    path = voiceFiles.path(unsentFile),
                                    fileName = content.file.name,
                                    text = content.text,
                                    answerid = answerid,
                                    clientMessageId = clientMessageIdIntern,
                                    viewOnce = content.viewOnce,
                                    onProgress = onProgress,
                                )
                            }
                        } ?: return@withLock null
                    }
                }.trackConnectivity()

                when (serverrequest){
                    is DataResult.Error<DataError> -> {

                        val error = serverrequest.error
                        //Rejected for good (malformed, duplicate, no access, chat gone, too large):
                        //it can never be sent, so it is dropped locally - the error popup says why
                        val dropped = error.rejectsForGood()
                        if (dropped) {
                            database.messageDao().deleteMessageEntityByPk(localpkintern)
                            deleteUnsentMedia(localpkintern, stored.msgType)
                        }

                        if (error is DataError.UploadRefused) markUploadRefused(localpkintern)

                        println("Message senden error: ${serverrequest.error}")

                        error
                    }
                    is DataResult.Success<MessageResponse> -> {
                        withContext(ioDispatcher) {

                            //println("Messageid returned from server: ${serverrequest.data.messageId}")

                            messageHandler.applySendResponse(serverrequest.data, ownId, localpkintern)

                            keepSentMedia(serverrequest.data.messageId, localpkintern, content)
                        }
                        null
                    }
                }
            }
        }.await()

    }

    /** The running uploads of files by the local number of their message, so deleting it can stop them. */
    private val fileUploads = MutableStateFlow<Map<Long, Job>>(emptyMap())

    /**
     * Runs [upload] for the unsent message [localPK]. Null when the user deleted the message meanwhile: the
     * upload is stopped then, nobody gets the file.
     * Keywords: upload, file, cancel, stop, delete, unsent
     */
    private suspend fun <T : Any> uploadUnlessDeleted(localPK: Long, upload: suspend () -> T): T? = coroutineScope {
        val running = async { upload() }
        fileUploads.update { it + (localPK to running) }
        try {
            running.await()
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive() // The send itself was cancelled, not only the upload
            null
        } finally {
            fileUploads.update { it - localPK }
        }
    }

    /**
     * Notes the moment of the refusal on the unsent message, see [waitsAfterRefusal].
     * Keywords: unsent, upload, refused, limit, mark, retry
     */
    private suspend fun markUploadRefused(localPK: Long) {
        val message = messageLocalDataSource.getMessageById(localPK) ?: return
        messageLocalDataSource.upsertMessage(message.copy(changeDate = getCurrentTimeMillisString()))
    }

    /** Held while a new message's row and file are written, so the offline queue never sees a row without its file. */
    private val storeUnsentLock = Mutex()

    /** Writes a new message's row and, for an image or voice message, its file. @return the row's localPK */
    private suspend fun storeUnsentMessage(message: MessageEntity, content: MessageContent): Long =
        storeUnsentLock.withLock {
            val localPK = database.messageDao().insertMessageEntity(message)
            saveUnsentMedia(message.copy(localPK = localPK), content)
            localPK
        }

    /**
     * The row of a new message until the server answers.
     * Keywords: unsent, new, message, row, entity, database
     */
    private fun unsentMessageEntity(ownId: String, messageId: String?, chatId: String, content: MessageContent, answerId: String?, clientMessageId: String): MessageEntity {
        val sendDate = getCurrentTimeMillisString()
        return MessageEntity(
            localPK = 0L,
            id = messageId.takeIf { content is TextContent },
            msgType = content.messageType(),
            content = when (content) {
                is TextContent -> content.message
                is ImageContent -> content.text
                is FileContent -> content.text
                is PollContent, is AudioContent -> ""
            },
            poll = (content as? PollContent)?.poll?.toLocalPollMessage(ownId),
            file = (content as? FileContent)?.file,
            senderId = ownId,
            chatId = chatId,
            sendDate = sendDate.toLong(),
            updatedAt = sendDate,
            deleted = false,
            answerId = answerId,
            sent = false,
            myMessage = true,
            readByMe = true,
            clientMessageId = clientMessageId,
            viewOnce = content.viewOnce,
        )
    }

    /**
     * The type a message with this content gets.
     * Keywords: message, content, type, convert
     */
    private fun MessageContent.messageType(): MessageType = when (this) {
        is TextContent -> MessageType.TEXT
        is ImageContent -> MessageType.IMAGE
        is PollContent -> MessageType.POLL
        is AudioContent -> MessageType.AUDIO
        is FileContent -> MessageType.FILE
    }

    private fun unsentPictureName(localPK: Long) = "$UNSENT_MEDIA_PREFIX$localPK$PICTURE_FILE_NAME"

    private fun unsentVoiceName(localPK: Long) = "$UNSENT_MEDIA_PREFIX$localPK$VOICEMSG_FILE_NAME"

    /**
     * Name of the stored file of the unsent file message [localPK].
     * Keywords: unsent, file, name, storage, queue
     */
    private fun unsentFileName(localPK: Long) = "$UNSENT_MEDIA_PREFIX$localPK$SENTFILE_FILE_NAME"

    /**
     * Stores the file of an unsent image, voice or file message and its path in the row, so the chat shows it
     * right away. A file that can't be written (storage full) doesn't stop the send, only a later retry
     * is not possible then.
     * Keywords: unsent, media, file, picture, voice, save, queue
     */
    private suspend fun saveUnsentMedia(message: MessageEntity, content: MessageContent) {
        try {
            when (content) {
                is ImageContent -> {
                    val fileName = unsentPictureName(message.localPK)
                    pictureManager.savePictureToStorage(content.image, fileName)
                    database.messageDao().updateMessageEntity(message.copy(mediaPath = fileName))
                }
                is AudioContent -> {
                    val fileName = unsentVoiceName(message.localPK)
                    voiceFiles.save(fileName, content.audio)
                    database.messageDao().updateMessageEntity(message.copy(mediaPath = fileName))
                }
                is FileContent -> {
                    val fileName = unsentFileName(message.localPK)
                    SystemFileSystem.atomicMove(Path(content.path), Path(voiceFiles.path(fileName)))
                    database.messageDao().updateMessageEntity(message.copy(mediaPath = fileName))
                }
                is TextContent, is PollContent -> {}
            }
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            loggingRepository.logWarning("File of unsent message ${message.localPK} not saved: ${e.message}")
        }
    }

    /**
     * The sent file is on this device already: stored under the server's id like a downloaded one, so it
     * is not loaded again. If that fails, the message keeps using its unsent file.
     * Keywords: sent, media, file, picture, voice, keep, rename
     */
    private suspend fun keepSentMedia(messageId: String, localPK: Long, content: MessageContent) {
        try {
            when (content) {
                is ImageContent -> {
                    val fileName = messageId + PICTURE_FILE_NAME
                    pictureManager.savePictureToStorage(content.image, fileName)
                    linkMediaFile(messageId, fileName, MessageType.IMAGE)
                    deleteUnsentMedia(localPK, MessageType.IMAGE)
                }
                is AudioContent -> {
                    val fileName = messageId + VOICEMSG_FILE_NAME
                    voiceFiles.save(fileName, content.audio)
                    linkMediaFile(messageId, fileName, MessageType.AUDIO)
                    deleteUnsentMedia(localPK, MessageType.AUDIO)
                }
                is FileContent -> {
                    val fileName = messageId + SENTFILE_FILE_NAME
                    SystemFileSystem.atomicMove(Path(voiceFiles.path(unsentFileName(localPK))), Path(voiceFiles.path(fileName)))
                    linkMediaFile(messageId, fileName, MessageType.FILE)
                }
                is TextContent, is PollContent -> {}
            }
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            loggingRepository.logWarning("File of sent message $messageId not kept: ${e.message}")
        }
    }

    /**
     * Deletes the picture, voice or sent file of the unsent message [localPK]; other types have none.
     * Keywords: delete, unsent, media, file, picture, voice, queue
     */
    private suspend fun deleteUnsentMedia(localPK: Long, type: MessageType) {
        when (type) {
            MessageType.IMAGE -> pictureManager.deletePicture(unsentPictureName(localPK))
            MessageType.AUDIO -> voiceFiles.delete(unsentVoiceName(localPK))
            MessageType.FILE -> voiceFiles.delete(unsentFileName(localPK))
            MessageType.TEXT, MessageType.POLL, MessageType.SYSTEM, MessageType.UNKNOWN -> {}
        }
    }

    private val sendOfflineLock = Mutex()

    /**
     * Send offline messages. Locks this function, and calls the sendmessage for every message.
     * No async, because multiple messages could be sent at the same time.
     * Always wait for the send lock to be unlocked, that way there can not be an unsent message
     * be retrieved from the db as unsent while it is already sending.
     * Keywords: offline, queue, send, unsent, messages, resend
     */
    override suspend fun sendOfflineMessages(ownId: String, waitForFiles: Boolean, onError: suspend (DataError) -> Unit) {
        val fileSend = sendOfflineLock.withLock {
            val (files, others) = storeUnsentLock.withLock { messageLocalDataSource.getUnsentMessages() }
                .partition { it.msgType == MessageType.FILE }

            if (sendQueuedMessages(ownId, others, onError) && files.isNotEmpty()) startQueuedFiles(ownId, files, onError)
            queuedFileSend
        }
        if (waitForFiles) fileSend?.join()
    }

    /** The upload of waiting files, null before the first one. Only used while [sendOfflineLock] is held. */
    private var queuedFileSend: Job? = null

    /** No waiting file is tried before this moment, null = now. Forgotten with the app's process. */
    @Volatile
    private var filesPausedUntil: TimeMark? = null

    /**
     * Uploads the waiting [files] in the app scope: whoever empties the queue (the app start with its data
     * sync) does not wait minutes for them. Does nothing while an earlier upload still runs, or within
     * [FILE_RETRY_PAUSE] of one that left files waiting, whatever the error was: the queue is run every few
     * seconds, and each try uploads up to 25 MB.
     * Keywords: offline, queue, files, upload, waiting, retry, pause
     */
    private fun startQueuedFiles(ownId: String, files: List<Message>, onError: suspend (DataError) -> Unit) {
        if (queuedFileSend?.isActive == true || filesPausedUntil?.hasNotPassedNow() == true) return
        queuedFileSend = externalScope.launch {
            sendQueuedMessages(ownId, files, onError)
            val filesLeft = messageLocalDataSource.getUnsentMessages().any { it.msgType == MessageType.FILE }
            if (filesLeft) filesPausedUntil = TimeSource.Monotonic.markNow() + FILE_RETRY_PAUSE
        }
    }

    /**
     * Sends these unsent messages one by one, in the given order.
     * @return false when it stopped early because of an error that goes away by itself (no connection)
     * Keywords: offline, queue, send, unsent, messages, retry
     */
    private suspend fun sendQueuedMessages(ownId: String, queuedMessages: List<Message>, onError: suspend (DataError) -> Unit): Boolean {
        //A chat whose message failed for an unclear reason is skipped for the rest of this
        //run, so its later messages never overtake it - the other chats keep sending
        val skippedChats = mutableSetOf<String>()

        //Oldest first
        for (queued in queuedMessages) {

            while (sendLock(queued.msgType).isLocked) {
                //If the message sending lock is active, do not send offline messages
                //println("OFFLINE MESSAGE SENDING: Sending in progress, waiting for lock")
                delay(15.milliseconds)
            }

            if (queued.chatId in skippedChats) continue

            //Read again: a sync may have merged the server copy into the row meanwhile
            val m = messageLocalDataSource.getMessageById(queued.localPK)
            if (m == null || m.sent || m.waitsAfterRefusal(getCurrentTimeMillisLong())) continue

            //Has a server id, so the server has it already: it only leaves the queue, never sent twice
            if (m.id != null) {
                messageLocalDataSource.upsertMessage(m.copy(sent = true))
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
                    TextContent(m.content, viewOnce = m.viewOnce)
                }

                MessageType.IMAGE -> {
                    pictureManager.loadPictureFromStorage(unsentPictureName(m.localPK))
                        ?.let { image ->
                            ImageContent(
                                image = image,
                                text = m.content,
                                viewOnce = m.viewOnce,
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
                    readVoiceFile(unsentVoiceName(m.localPK))
                        .takeIf { it.isNotEmpty() }
                        ?.let { audio -> AudioContent(audio = audio, viewOnce = m.viewOnce) }
                }

                MessageType.FILE -> {
                    val fileName = unsentFileName(m.localPK)
                    m.file?.takeIf { voiceFiles.exists(fileName) }
                        ?.let { file -> FileContent(path = voiceFiles.path(fileName), file = file, text = m.content, viewOnce = m.viewOnce) }
                }

                MessageType.SYSTEM, MessageType.UNKNOWN ->
                    error("${m.msgType} messages only come from the server and are never queued locally as unsent")
            }

            //An image, voice or file message whose file is gone can never be sent - drop it like the
            //poll above, instead of sending a placeholder text to the chat partner
            if (content == null) {
                loggingRepository.logWarning("Offline queue: dropped unsent ${m.msgType} message ${m.localPK}, its file is missing")
                database.messageDao().deleteMessageEntityByPk(m.localPK)
                continue
            }

            val error = sendMessageForResult(
                chatId = m.chatId,
                content = content,
                answerid = m.answerId,
                localpk = m.localPK,
                messageId = null,
                ownId = ownId,
                clientMessageId = m.clientMessageId
            ) ?: continue

            if (error.isTransient()) return false //Retry everything later

            if (error is DataError.UploadRefused) {
                onError(error) //Waits until tomorrow, the messages after it go on
            } else if (error.rejectsForGood()) {
                onError(error) //Already dropped by the send, this tells the user it is gone
            } else {
                skippedChats += m.chatId //Stays queued, a report here would repeat on every run
            }
        }
        return true
    }


    /**
     * Serialises [syncMessages]'s paging loop. Two overlapping runs would read the same stored
     * cursor and fetch the same pages, so the slower one could upsert an
     * already-superseded copy of a message on top of the newer one - which is how a chat marked
     * read came back unread again. Media downloads stay outside the lock, they only add files.
     */
    private val messageSyncLock = Mutex()

    /**
     * Execute a message sync
     *
     * @param fetchMedia whether to immediately download images/audios/files for newly-synced
     * messages. Disabled during the full data sync (`DataSyncCoordinator.dataSync`) so that media
     * downloads happen as part of the MEDIA job (and its progress indicator) instead of inside
     * the MESSAGES job.
     */
    override suspend fun syncMessages(fetchMedia: Boolean): EmptyDataResult<DataError> {

        val ownId = SessionCache.requireLoggedIn()?.userId ?: return DataResult.Success(Unit)
        receivedImageGallerySaver.ensureStartSet()

        val imagesToGet = mutableListOf<String>()
        val audiosToGet = mutableListOf<String>()
        val filesToGet = mutableListOf<String>()

        val result: EmptyDataResult<DataError> = messageSyncLock.withLock {

            var since = messageLocalDataSource.getMessageSyncCursor()
            // No cursor (fresh install, login, database reset): the newest messages of every chat first
            if (since == 0L) {
                when (val initialCursor = loadInitialMessages(ownId)) {
                    is DataResult.Error -> return@withLock initialCursor
                    is DataResult.Success -> since = initialCursor.data
                }
            }
            var moreMessages = true

            while (moreMessages) {

                val messageSyncResponse = messageRemoteDataSource.messageSync(since = since).trackConnectivity()

                when (messageSyncResponse) {
                    is DataResult.Error -> {
                        loggingRepository.logWarning("messageid sync error: ${messageSyncResponse.error}")
                        return@withLock messageSyncResponse // Stop on error, never advance past a batch we failed to fetch
                    }

                    is DataResult.Success<MessageSyncResponse> -> {
                        moreMessages = messageSyncResponse.data.moreMessages

                        // The whole page goes in as one transaction with its cursor: a crash
                        // mid-page keeps the old cursor, and one write re-runs the chat
                        // selector's query chain once instead of per message.
                        val results = messageHandler.applySyncPage(messageSyncResponse.data, ownId)

                        // Only media missing on this device: an update for a reaction or the read
                        // state must not download the file again. Expired media is gone on the
                        // server; a copy already on this device stays. Outside the auto-download
                        // window (older than 7 days off Wi-Fi): only on a tap (the login sync stays small)
                        val now = getCurrentTimeMillisLong()
                        val onWifi = appVersion.isOnWifi()
                        results.filter { result ->
                            result.applied &&
                                // A new message or a stored one; a change to an old message below the loaded history waits for the backfill
                                (result.previous != null || result.message.version == result.message.createdVersion) &&
                                !result.message.mediaExpired &&
                                result.message.loadsWithoutTap() &&
                                isInMediaAutoDownloadWindow(result.message.getSendDateAsLong(), now, onWifi) &&
                                result.previous?.hasMediaFile() != true
                        }.forEach { result ->
                            val messageId = result.message.id ?: return@forEach
                            when (result.message.msgType) {
                                MessageType.IMAGE -> imagesToGet += messageId
                                MessageType.AUDIO -> audiosToGet += messageId
                                MessageType.FILE -> filesToGet += messageId
                                else -> {}
                            }
                        }

                        // Always the envelope's watermark (stored with the page above), never
                        // max(updatedMessages): a page can be all deletions.
                        since = messageSyncResponse.data.newVersion

                        //println("MessageIdSync finished, new messages: ${updatedMessages.size}")
                    }
                }
            }

            //println("Messagesync completed")
            DataResult.Success(Unit)
        }

        if (fetchMedia) {
            // Own scope: a large file must not keep the sync running for minutes
            if (filesToGet.isNotEmpty()) externalScope.launch { getFilesForMessageIds(filesToGet) }

            if (imagesToGet.isNotEmpty()) {
                println("Images to fetch: ${imagesToGet.size}")
                getPicturesForMessageIds(imagesToGet)
            }

            if (audiosToGet.isNotEmpty()) {
                println("Audios to fetch: ${audiosToGet.size}")
                getAudiosForMessageIds(audiosToGet)
            }
        }
        return result
    }

    /**
     * `/messages/initial`: stores the newest messages of every chat, the first cursor and every
     * chat's history edge. No media download: it loads when a row is shown.
     * @return the new cursor, or why the call failed (the next sync tries again)
     */
    private suspend fun loadInitialMessages(ownId: String): DataResult<Long, DataError> =
        when (val initial = messageRemoteDataSource.initialMessages().trackConnectivity()) {
            is DataResult.Error -> {
                loggingRepository.logWarning("Initial message load failed: ${initial.error}")
                initial
            }
            is DataResult.Success -> {
                messageHandler.applyInitialLoad(initial.data, ownId)
                DataResult.Success(initial.data.cursor)
            }
        }

    // ─── Push apply / mark read ───────────────────────────────────────────────

    /**
     * Instantly stores a message delivered via push notification (FCM/APNs), so a chat opened
     * before the next sync already shows it ([MessageHandler.applyPush]). The provisional
     * row has version 0, so the caller's follow-up [MessageRepository.syncMessages] replaces it
     * with the real one (readers, reactions, version). An own message is left to that sync: the
     * provisional row always counts as someone else's.
     */
    override suspend fun applyPushMessage(decoded: DecodedNotification.Message) {
        val ownId = SessionCache.requireLoggedIn()?.userId ?: return
        if (decoded.senderId == ownId) return
        messageHandler.applyPush(decoded)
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
     * The server also sends `messageschange` to the reader's own devices (stage 2b), so the
     * socket would bring the read too; the pull right here makes it independent of the socket
     * (offline socket, background).
     *
     * @return true when the server accepted the read. False (offline, error) means nothing
     * changed anywhere and the caller is expected to try again later.
     */
    override suspend fun setAllChatMessagesRead(chatId: String, timestamp: String): Boolean {

        // externalScope: started before the first suspension point, so the request and
        // the sync behind it finish even when the caller (e.g. a closed chat screen) is cancelled.
        return externalScope.async {
            SessionCache.requireLoggedIn() ?: return@async false

            val result = messageRemoteDataSource.setMessagesRead(chatId, timestamp.toLong()).trackConnectivity()
            if (result !is DataResult.Success) {
                loggingRepository.logWarning("Setting chat $chatId read failed: ${(result as? DataResult.Error<*>)?.error}")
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
     *: leaving the chat must not cancel the request, a request still queued behind
     * the lock, or the sync that pulls the server's read receipt back in.
     */
    override fun markChatReadInBackground(
        chatId: String,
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
                    chatId = chatId,
                    timestamp = getCurrentTimeMillisString()
                )
                guard.lastMarkedReadMessageId = if (accepted) newestMessageId else null
            }
        }
    }
}

/** Status of a media download whose file the server deleted (media retention, 60 days). */
private const val HTTP_GONE = 410

/** How often the server is told that a view-once message was opened while no answer comes, and the pause between. */
private const val OPEN_TRIES = 3
private val OPEN_RETRY_PAUSE = 1.seconds

/** How long files rest after a run that could not upload or download all of them. */
private val FILE_RETRY_PAUSE = 1.minutes

/** How much of a picked file is in memory at once. */
private const val COPY_PIECE_BYTES = 64L * 1024
