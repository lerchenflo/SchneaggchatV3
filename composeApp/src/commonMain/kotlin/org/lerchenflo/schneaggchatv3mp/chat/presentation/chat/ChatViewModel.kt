package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat

import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ismoy.imagepickerkmp.picker.GalleryPhotoResult
import io.github.lerchenflo.voicemessages.VoiceMessageFiles
import io.github.lerchenflo.voicemessages.VoicePlaybackController
import io.github.lerchenflo.voicemessages.VoicePlaybackState
import io.github.lerchenflo.voicemessages.VoiceRecordingController
import io.github.lerchenflo.voicemessages.VoiceRecordingState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.app.AppLifecycleManager
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.OpenChatTracker
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.isSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.isTransient
import org.lerchenflo.schneaggchatv3mp.app.domain.onError
import org.lerchenflo.schneaggchatv3mp.app.domain.reportErrorTo
import org.lerchenflo.schneaggchatv3mp.app.domain.reportLastingErrorTo
import org.lerchenflo.schneaggchatv3mp.app.domain.sendError
import org.lerchenflo.schneaggchatv3mp.app.launchOnMain
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.app.reportGallerySave
import org.lerchenflo.schneaggchatv3mp.chat.domain.Chat
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.MarkReadGuard
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MAX_SENT_FILE_BYTES
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageContent
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageDisplayItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.NewPoll
import org.lerchenflo.schneaggchatv3mp.chat.domain.PollVote
import org.lerchenflo.schneaggchatv3mp.chat.domain.SenderInfo
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.NewMessagesBoundary
import org.lerchenflo.schneaggchatv3mp.chat.domain.newMessagesBoundary
import org.lerchenflo.schneaggchatv3mp.chat.domain.withLateNewMessages
import org.lerchenflo.schneaggchatv3mp.chat.domain.observeOwnTagIds
import org.lerchenflo.schneaggchatv3mp.chat.domain.toChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.SendMessageContent.TextContent
import org.lerchenflo.schneaggchatv3mp.events.domain.EventRepository
import org.lerchenflo.schneaggchatv3mp.events.domain.shownUserIds
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.userIdentityNameText
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.PickedFile
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import org.lerchenflo.schneaggchatv3mp.utilities.device.ShareUtils
import org.lerchenflo.schneaggchatv3mp.utilities.device.IncomingDataManager
import org.lerchenflo.schneaggchatv3mp.utilities.device.PermissionManager
import org.lerchenflo.schneaggchatv3mp.utilities.device.PermissionState
import org.lerchenflo.schneaggchatv3mp.utilities.media.GallerySave
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import org.lerchenflo.schneaggchatv3mp.utilities.media.deleteCameraFile
import org.lerchenflo.schneaggchatv3mp.utilities.media.fileUriToPath
import org.lerchenflo.schneaggchatv3mp.utilities.media.fullQualityImage
import org.lerchenflo.schneaggchatv3mp.utilities.media.readPictureLayer
import org.lerchenflo.schneaggchatv3mp.utilities.media.withPictureLayer
import org.lerchenflo.schneaggchatv3mp.utilities.media.paintedPicture
import org.lerchenflo.schneaggchatv3mp.utilities.media.writePhoto
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.image_full_quality_failed
import schneaggchatv3mp.composeapp.generated.resources.file_open_failed
import schneaggchatv3mp.composeapp.generated.resources.file_save_failed
import schneaggchatv3mp.composeapp.generated.resources.file_saved
import schneaggchatv3mp.composeapp.generated.resources.files_not_added
import schneaggchatv3mp.composeapp.generated.resources.images_could_not_be_loaded
import schneaggchatv3mp.composeapp.generated.resources.message_too_long
import schneaggchatv3mp.composeapp.generated.resources.poll_cannot_vote_on_unsent
import schneaggchatv3mp.composeapp.generated.resources.unknown_error
import schneaggchatv3mp.composeapp.generated.resources.view_once_keep_too_late
import schneaggchatv3mp.composeapp.generated.resources.view_once_kept
import kotlin.time.Clock

class ChatViewModel(
    private val errorChannel: ErrorChannel,
    private val applicationScope: ApplicationScope,
    private val messageRepository: MessageRepository,
    private val userRepository: UserRepository,
    private val userIdentityRepository: UserIdentityRepository,
    private val chatRepository: ChatRepository,
    private val eventRepository: EventRepository,
    private val settingsRepository: SettingsRepository,
    private val navigator: Navigator,
    private val loggingRepository: Logger,
    private val pictureManager: PictureManager,
    private val permissionsManager: PermissionManager,
    private val voiceFiles: VoiceMessageFiles,
    private val mediaDownloadTracker: MediaDownloadTracker,
    private val shareUtils: ShareUtils,
    private val appVersion: AppVersion,

    val chatId: String,
): ViewModel() {

    companion object {
        private const val MAX_VOICE_MSG_TIME = 2*60*1000L

        // Messages loaded per step while scrolling up.
        private const val PAGE_SIZE = 100
        // Extra messages above the oldest unread / a jump target, so it isn't the topmost row.
        private const val WINDOW_MARGIN = 20
    }

    // Voice messages: playback of one message at a time and the recording of the unsent draft
    private val voicePlayback = VoicePlaybackController(
        // App scope: the chat can be left right after the end
        onFinished = { messageId -> applicationScope.launch { messageRepository.markHeard(messageId) } }
    )
    private val voiceRecording = VoiceRecordingController(
        files = voiceFiles,
        playback = voicePlayback,
        maxDurationMs = MAX_VOICE_MSG_TIME
    )

    private val _state = MutableStateFlow(
        ChatState(
            chatId = chatId,
            maxVoiceMsgTime = MAX_VOICE_MSG_TIME
        )
    )
    val state: StateFlow<ChatState> = _state.asStateFlow()

    /**
     * Stable flow reference, kept OUT of ChatState on purpose: playback position ticks ~5x/sec
     * while a voice message plays, and folding that into the state value would re-emit (and
     * recompose) the whole screen on every tick instead of just the audio player.
     */
    val playbackProgress: StateFlow<VoicePlaybackState> = voicePlayback.state

    /** Live microphone levels while recording, kept out of ChatState for the same reason. */
    val recordingLevels: StateFlow<List<Float>> = voiceRecording.levels

    private var newMessagesBoundaryComputed = false
    private var newMessagesBoundary: NewMessagesBoundary? = null

    // Guards setAllMessagesRead() (lastMarkedReadMessageId + the lock that serialises the
    // requests, see MarkReadGuard). Owned by this screen, so the dedup lives as long as it does;
    // the requests themselves run in the repository's app-wide scope.
    private val markReadGuard = MarkReadGuard()

    /**
     * Centralized action handler for all chat-screen user interactions.
     * Composables only need a single `onAction: (ChatAction) -> Unit` callback.
     */
    fun onAction(action: ChatAction) {
        when (action) {
            ChatAction.OnBackClick -> onBackClick()
            ChatAction.OnChatDetailsClick -> onChatDetailsClick()

            is ChatAction.OnSendContentChange -> updateSendContent(action.content)
            is ChatAction.OnSendViewOnceChange -> _state.update { it.copy(sendViewOnce = action.viewOnce) }
            ChatAction.OnSendClick -> sendCurrentMessage()

            ChatAction.OnConfirmEditClick -> confirmEditMessage()
            ChatAction.OnCancelReply -> updateReplyMessage(null)

            is ChatAction.OnImagesSelected -> onImagesSelected(action.results, action.fromCamera)
            is ChatAction.OnFilesSelected -> onFilesSelected(action.files)
            is ChatAction.OnCreatePoll -> createPollMessage(action.poll)
            is ChatAction.OnSaveEditedPoll -> saveEditedPoll(action.poll)

            ChatAction.OnCloseViewOncePicture -> closeViewOncePicture()
            ChatAction.OnKeepViewOncePicture -> keepViewOncePicture()

            is ChatAction.OnQuickSnapTaken -> onQuickSnapTaken(action.photo)
            is ChatAction.OnQuickSnapLayerChange -> updateQuickSnap { it.copy(layer = action.layer) }
            is ChatAction.OnQuickSnapViewOnceChange -> updateQuickSnap { it.copy(viewOnce = action.viewOnce) }
            ChatAction.OnQuickSnapSend -> sendQuickSnap()
            ChatAction.OnQuickSnapSave -> saveQuickSnap()
            ChatAction.OnQuickSnapDiscard -> updateQuickSnap { null }

            ChatAction.OnStartRecording -> startRecording()
            ChatAction.OnStopRecording -> stopRecording()
            ChatAction.OnDiscardRecording -> discardRecording()

            is ChatAction.OnMessageAction -> onMessageAction(action.action)

            ChatAction.OnLoadOlderMessages -> loadOlderMessages()
            is ChatAction.OnLoadMessagesUntil -> loadMessagesUntil(action.messageId)
        }
    }

    /**
     * Puts [content] into the input bar. View once goes off when it can't be view once: after a send (the
     * field is empty then), for files and when the text is deleted.
     * Keywords: input bar, content, update, text, view once, reset
     */
    private fun updateSendContent(content: SendMessageContent) {
        _state.update { it.copy(sendContent = content, sendViewOnce = it.sendViewOnce && content.allowsViewOnce()) }
    }

    private fun updateReplyMessage(message: Message?, sender: SenderInfo? = null) {
        _state.update {
            it.copy(
                replyMessage = message,
                replyMessageSender = sender
            )
        }
    }

    private fun updateEditMessage(newValue: Message?) {
        _state.update { it.copy(editMessage = newValue) }
    }

    /**
     * Asks the server to mark this chat read. Nothing is written locally - the repository pulls
     * the server's answer back in, which is what finally flips `readByMe` (see
     * [MessageRepository.setAllChatMessagesRead]).
     */
    fun setAllMessagesRead() {

        SessionCache.requireLoggedIn() ?: return

        //The chat's notifications are dismissed by GlobalViewModel as soon as the chat is on screen,
        //whether or not anything here is unread

        //App-wide scope (in the repository), not viewModelScope: leaving the chat must not cancel
        //the request, a request still queued behind the lock, or the sync that pulls the server's
        //read receipt back in.
        messageRepository.markChatReadInBackground(
            chatId = chatId,
            guard = markReadGuard,
            readNewestMessageId = ::newestMessageId,
        )
    }

    /** Newest message currently on screen - the list is newest-first (see MessageDao.getMessagesByChatIdFlow). */
    private fun newestMessageId(): String? = _state.value.displayItems
        .filterIsInstance<MessageDisplayItem.MessageItem>()
        .firstOrNull()?.message?.id

    private fun hasUnreadMessages(): Boolean = _state.value.displayItems
        .any { it is MessageDisplayItem.MessageItem && !it.message.readByMe }

    // No scope needed: the repository writes in the app-wide scope, so this also works from onCleared
    private fun saveDraft(){
        val sendContent = state.value.sendContent
        if(sendContent is TextContent) { // schoua ob es textfeld leer isch
            settingsRepository.saveDraft(
                chatId = chatId,
                string = sendContent.textMessage.text
            )
        }
    }

    private fun sendCurrentMessage() {
        sendMessage(
            message = state.value.sendContent,
            replyTo = state.value.replyMessage,
            viewOnce = state.value.sendViewOnce,
        )
    }

    /**
     * Sends [message] and empties the input bar. Does nothing for empty content, a popup says so when
     * the text is too long; false in both cases.
     * Keywords: send, message, text, picture, file, voice, view once
     */
    private fun sendMessage(message: SendMessageContent, replyTo: Message?, viewOnce: Boolean): Boolean {

        val ownId = SessionCache.requireLoggedIn()?.userId ?: return false

        //Validation of message
        when (message) {
            is TextContent -> {
                if (message.textMessage.text.isBlank()) return false

                if (message.textMessage.text.length >= 10000) {
                    showMessageTooLong()
                    return false
                }
            }
            is SendMessageContent.ImageContent -> {
                if (message.images.isEmpty()) return false

                if (message.text.text.length >= 10000) {
                    showMessageTooLong()
                    return false
                }

                if (message.text.text.isBlank()) {
                    message.text = message.text.copy(text = "") //Clear string content if only linebreak / tab
                }
            }
            is SendMessageContent.FileContent -> {
                if (message.files.isEmpty()) return false

                if (message.text.text.length >= 10000) {
                    showMessageTooLong()
                    return false
                }
            }
            is SendMessageContent.AudioContent -> {
                // Still recording: the send button is the stop button then
                if (message.recording !is VoiceRecordingState.Recorded) return false
            }

        }


        // An in-flight send survives leaving the chat screen, and so does its error popup: a
        // rejected message is gone, so the user has to hear about it
        when (message) {
            is TextContent -> {
                applicationScope.launchOnMain {
                    messageRepository.sendMessage(
                        chatId = chatId,
                        content = MessageContent.TextContent(message.textMessage.text, viewOnce),
                        answerid = replyTo?.id,
                        messageId = null,
                        ownId = ownId,
                    ).reportLastingErrorTo(errorChannel)
                }
            }

            is SendMessageContent.ImageContent -> {
                applicationScope.launchOnMain {
                    // All prepared first, so the images still go out in the order they were picked
                    val imagesToSend = imagesToSend(message.images, message.fullQuality)
                    imagesToSend.forEachIndexed { index, image ->
                        launch {
                            messageRepository.sendMessage(
                                chatId = chatId,
                                content = MessageContent.ImageContent(
                                    image = image,
                                    text = if (index == 0) message.text.text else "",
                                    viewOnce = viewOnce,
                                ),
                                answerid = replyTo?.id,
                                messageId = null,
                                ownId = ownId
                            ).reportLastingErrorTo(errorChannel)
                        }
                    }
                }
            }

            is SendMessageContent.FileContent -> {
                applicationScope.launchOnMain {
                    message.files.forEachIndexed { index, file ->
                        launch {
                            messageRepository.sendFile(
                                ownId = ownId,
                                chatId = chatId,
                                fileName = file.name,
                                text = if (index == 0) message.text.text.trim() else "",
                                answerid = replyTo?.id,
                                viewOnce = viewOnce,
                                open = file.open,
                            ).reportLastingErrorTo(errorChannel)
                        }
                    }
                }
            }

            is SendMessageContent.AudioContent -> {
                val recorded = message.recording as VoiceRecordingState.Recorded // checked above
                applicationScope.launchOnMain {
                    messageRepository.sendVoiceMessage(
                        chatId = chatId,
                        recordingPath = recorded.filePath,
                        answerid = replyTo?.id,
                        ownId = ownId,
                        viewOnce = viewOnce,
                    ).reportLastingErrorTo(errorChannel)
                }
                // Not discard(): sendVoiceMessage still reads the file and deletes it; the input bar goes back to text through observeVoiceRecording
                viewModelScope.launch { voiceRecording.clear() }
            }
        }

        updateReplyMessage(null)
        updateSendContent(TextContent(TextFieldValue("")))
        return true
    }

    private fun onImagesSelected(results: List<GalleryPhotoResult>, fromCamera: Boolean) {
        if (fromCamera) saveCameraPhotosToGallery(results)

        viewModelScope.launch {
            // The file as picked, not loadBytes(): that re-encodes and drops the metadata
            val originals = results.map { photo ->
                val bytes = pictureManager.readPickedImage(photo.uri)
                if (bytes == null) loggingRepository.logWarning("Picked image could not be read")
                bytes
            }
            stageImages(originals, text = (state.value.sendContent as? TextContent)?.textMessage ?: TextFieldValue(""))
        }

    }

    /**
     * Stages [files] in the input bar. Empty and too large ones are left out, with one popup naming them;
     * a file of unknown size is checked while it is copied ([MessageRepository.sendFile]).
     * Keywords: picked, files, stage, attach, size, limit, empty
     */
    private fun onFilesSelected(files: List<PickedFile>) {
        val (fitting, refused) = files.partition { file -> file.size == null || file.size in 1..MAX_SENT_FILE_BYTES }
        if (refused.isNotEmpty()) {
            viewModelScope.launch {
                errorChannel.sendError(
                    UiText.StringResourceText(Res.string.files_not_added, arrayOf(refused.joinToString { it.name }))
                )
            }
        }
        if (fitting.isNotEmpty()) {
            val text = (state.value.sendContent as? TextContent)?.textMessage ?: TextFieldValue("")
            updateSendContent(SendMessageContent.FileContent(files = fitting, text = text))
        }
    }

    /**
     * Stages [originals] in the input bar, each with its small copy ([CHAT_IMAGE_TARGET_BYTES]).
     * An image that couldn't be read (null) or decoded is left out, with one popup for all of them.
     */
    private suspend fun stageImages(originals: List<ByteArray?>, text: TextFieldValue) {
        val staged = originals.mapNotNull { original -> original?.let { stagedImageOrNull(it) } }
        if (staged.size < originals.size) {
            errorChannel.sendError(UiText.StringResourceText(Res.string.images_could_not_be_loaded))
        }
        if (staged.isNotEmpty()) updateSendContent(SendMessageContent.ImageContent(images = staged, text = text))
    }

    /**
     * [original] with its small copy and the texts and drawings in it; hidden if it was saved with them hidden.
     * Null when it can't be decoded.
     * Keywords: picture, stage, downscale, layer, picked, prepare
     */
    private suspend fun stagedImageOrNull(original: ByteArray): StagedImage? =
        try {
            val layer = original.readPictureLayer()?.takeUnless { it.painted }
            StagedImage(
                original = original,
                compressed = pictureManager.downscaleImage(original, CHAT_IMAGE_TARGET_BYTES),
                layer = layer,
                layerShown = layer != null && !layer.hidden,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            loggingRepository.logWarning("Picked image could not be decoded: ${e.message}")
            null
        }

    /**
     * The bytes [images] are sent as: the small copies, or with [fullQuality] the originals
     * (re-encoded only where the server needs it). An image whose full-quality version fails is
     * not sent, with one popup for all of them.
     * Keywords: pictures, send, prepare, full quality, compressed, layer
     */
    private suspend fun imagesToSend(images: List<StagedImage>, fullQuality: Boolean): List<ByteArray> {
        if (!fullQuality) return images.map { it.withSentLayer(it.compressed) }
        val prepared = images.mapNotNull { image ->
            try {
                image.withSentLayer(pictureManager.fullQualityImage(image.original))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                loggingRepository.logWarning("Full-quality image could not be prepared: ${e.message}")
                null
            }
        }
        if (prepared.size < images.size) {
            errorChannel.sendError(UiText.StringResourceText(Res.string.image_full_quality_failed))
        }
        return prepared
    }

    /**
     * An in-app camera photo goes into the gallery as the original file (full quality, all
     * metadata) right away, whether it gets sent or not; the message itself sends a smaller copy.
     */
    private fun saveCameraPhotosToGallery(photos: List<GalleryPhotoResult>) {
        val takenAt = Clock.System.now().toEpochMilliseconds()
        applicationScope.launch {
            photos.forEachIndexed { index, photo -> saveCameraPhoto(photo.uri, "Schneaggchat_${takenAt}_$index") }
        }
    }

    /**
     * Copies the original of a camera photo into the gallery, a popup says why when it did not work.
     * Keywords: camera, photo, save, gallery, original, full quality
     */
    private suspend fun saveCameraPhoto(photoUri: String, fileName: String): Boolean {
        val result = pictureManager.saveToGallery(fileUriToPath(photoUri), fileName)
        if (result != GallerySave.SAVED) {
            loggingRepository.logWarning("Camera photo: gallery copy failed ($result)")
            errorChannel.reportGallerySave(result)
        }
        return result == GallerySave.SAVED
    }

    /**
     * Shows the photo of the quick snap button full screen, a popup when it can't be read. The camera's file is
     * deleted at once: a photo that can only be viewed once must not stay in a temporary folder.
     * Keywords: quick snap, camera, photo, taken, show, delete, file
     */
    private fun onQuickSnapTaken(photo: GalleryPhotoResult) {
        viewModelScope.launch {
            val original = pictureManager.readPickedImage(photo.uri)
            deleteCameraFile(photo.uri)
            val image = original?.let { stagedImageOrNull(it) }
            if (image == null) {
                errorChannel.sendError(UiText.StringResourceText(Res.string.images_could_not_be_loaded))
            } else {
                _state.update { it.copy(quickSnap = QuickSnap(image = image, photoUri = photo.uri)) }
            }
        }
    }

    /**
     * Changes the quick snap on screen, null closes it. Does nothing when there is none.
     * Keywords: quick snap, update, close, state
     */
    private fun updateQuickSnap(change: (QuickSnap) -> QuickSnap?) {
        _state.update { it.copy(quickSnap = it.quickSnap?.let(change)) }
    }

    /**
     * Sends the quick snap with its texts and drawings to this chat and closes it.
     * Stays open when the texts can't be written into the file (popup).
     * Keywords: quick snap, send, view once, picture, text, layer
     */
    private fun sendQuickSnap() {
        val snap = state.value.quickSnap ?: return
        val picture = snap.image.compressed.withPictureLayer(snap.layer)
        if (picture == null) {
            viewModelScope.launch {
                loggingRepository.logWarning("Quick snap: texts and drawings could not be written into the picture")
                errorChannel.sendError(UiText.StringResourceText(Res.string.unknown_error))
            }
            return
        }
        val image = StagedImage(original = snap.image.original, compressed = picture)
        val sending = sendMessage(
            message = SendMessageContent.ImageContent(images = listOf(image), text = TextFieldValue("")),
            replyTo = state.value.replyMessage,
            viewOnce = snap.viewOnce,
        )
        if (sending) updateQuickSnap { null }
    }

    /**
     * Saves the original of the quick snap into the gallery, its texts and drawings painted in. In
     * the app scope: it may be sent meanwhile. Does nothing while it is being saved already.
     * Keywords: quick snap, save, gallery, original, full quality, layer
     */
    private fun saveQuickSnap() {
        val snap = state.value.quickSnap ?: return
        if (snap.saving) return
        updateQuickSnap { it.copy(saving = true) }
        applicationScope.launch {
            var saved = false
            try {
                val picture = pictureManager.paintedPicture(snap.image.original, snap.layer)
                if (picture != null && writePhoto(picture, fileUriToPath(snap.photoUri))) {
                    saved = saveCameraPhoto(snap.photoUri, "Schneaggchat_${Clock.System.now().toEpochMilliseconds()}")
                } else {
                    loggingRepository.logWarning("Quick snap: texts and drawings could not be painted into the photo")
                    errorChannel.reportGallerySave(GallerySave.FAILED)
                }
            } finally {
                deleteCameraFile(snap.photoUri)
                updateQuickSnap {
                    // Another photo may be on screen by now
                    if (it.photoUri == snap.photoUri) it.copy(saving = false, savedLayer = if (saved) snap.layer else it.savedLayer) else it
                }
            }
        }
    }

    private fun createPollMessage(poll: NewPoll) {

        val ownId = SessionCache.requireLoggedIn()?.userId ?: return
        val replyMessage = state.value.replyMessage

        applicationScope.launchOnMain {
            messageRepository.sendMessage(
                chatId = chatId,
                content = MessageContent.PollContent(poll),
                answerid = replyMessage?.id,
                messageId = null,
                ownId = ownId
            ).reportLastingErrorTo(errorChannel)

            updateReplyMessage(null)
        }
    }

    private fun saveEditedPoll(poll: NewPoll) {
        val ownId = SessionCache.requireLoggedIn()?.userId ?: return
        val message = state.value.editPollMessage ?: return
        val messageId = message.id ?: return
        val original = message.poll ?: return
        if (state.value.isSavingPollEdit) return

        _state.update { it.copy(isSavingPollEdit = true) }

        viewModelScope.launch {
            val result = messageRepository.editPoll(ownId, messageId, original, poll).reportErrorTo(errorChannel)

            //A network error keeps the popup open for another try. If the server rejected the edit
            //the poll may have changed meanwhile: the popup closes, the next edit opens the stored poll
            val canRetry = result is DataResult.Error && result.error.isTransient()
            _state.update { it.copy(isSavingPollEdit = false, editPollMessage = it.editPollMessage.takeIf { canRetry }) }
        }
    }

    private fun deleteMessage(message: Message) {
        viewModelScope.launch {
            if (message.id == null) {
                messageRepository.deleteLocalMessage(message.localPK)
                println("Offline message deleted")
            } else {
                messageRepository.deleteMessage(message.id!!).reportErrorTo(errorChannel)
                println("Remote message deleted")
            }
        }
    }

    /**
     * Runs [use] with the path and the real name of the file of [message]; [failed] is the popup when it
     * returns false. Does nothing while the file is not on this device.
     * Keywords: file, open, share, save, path, name, error
     */
    private suspend fun useStoredFile(
        message: Message,
        failed: StringResource,
        use: suspend (path: String, fileName: String) -> Boolean,
    ) {
        val fileName = message.file?.name ?: return
        val storedName = message.mediaPath?.takeIf { it.isNotBlank() } ?: return
        if (!use(voiceFiles.path(storedName), fileName)) errorChannel.sendError(UiText.StringResourceText(failed))
    }

    /**
     * Saves the file of [message] to the device, with a short note or a popup.
     * Keywords: file, save, download, device, note
     */
    private suspend fun saveFile(message: Message) =
        useStoredFile(message, Res.string.file_save_failed) { path, name ->
            shareUtils.saveFile(path, name).also { saved ->
                // iPhone: the user still picks the place in the system's window, or closes it
                if (saved && !appVersion.isIOS()) SnackbarManager.showMessage(getString(Res.string.file_saved))
            }
        }

    /**
     * Handler for message-level user interactions (reply/react/edit/delete/copy/details/poll/
     * audio playback/...), reached via ChatAction.OnMessageAction.
     */
    private fun onMessageAction(action: MessageAction) {

        val ownId = SessionCache.requireLoggedIn()?.userId ?: return
        // A left group is read-only: the UI hides these, this also catches swipe and poll taps
        if (state.value.chatPartner?.left == true && action.changesChat()) return

        when (action) {
            is MessageAction.VotePoll -> {
                viewModelScope.launch {
                    messageRepository.votePoll(
                        pollVote = PollVote(
                            messageId = action.messageId,
                            id = action.optionId,
                            text = null,
                            maxAllowedAnswers = null,
                            selected = action.checked
                        ),
                        ownId = ownId
                    ).reportErrorTo(errorChannel)
                }
            }

            is MessageAction.AddCustomPollOption -> {
                viewModelScope.launch {
                    messageRepository.votePoll(
                        ownId = ownId,
                        pollVote = PollVote(
                            messageId = action.messageId,
                            id = null,
                            text = action.text,
                            maxAllowedAnswers = action.maxAnswers,
                            selected = true,
                            parentOptionId = action.parentOptionId,
                        )
                    ).reportErrorTo(errorChannel)
                }
            }
            is MessageAction.DeletePollOption -> {
                viewModelScope.launch {
                    messageRepository.deletePollOption(
                        ownId = ownId,
                        messageId = action.messageId,
                        optionId = action.optionId
                    ).reportErrorTo(errorChannel)
                }
            }
            is MessageAction.StartEditPoll -> _state.update { it.copy(editPollMessage = action.message) }
            MessageAction.CancelEditPoll -> _state.update { it.copy(editPollMessage = null) }
            MessageAction.PollMessageNotSent -> {
                viewModelScope.launch {
                    errorChannel.sendError(UiText.StringResourceText(Res.string.poll_cannot_vote_on_unsent))
                }
            }
            is MessageAction.PlayAudio -> playAudio(messageId = action.messageId, fileName = action.audioPath)
            is MessageAction.PauseAudio -> voicePlayback.pause()
            is MessageAction.SeekAudio -> voicePlayback.seekTo(action.messageId, action.position)
            is MessageAction.DownloadMedia -> mediaDownloadTracker.download(action.message)
            is MessageAction.OpenViewOnce -> openViewOnce(action.message)
            is MessageAction.OpenFile -> viewModelScope.launch {
                useStoredFile(action.message, Res.string.file_open_failed, shareUtils::openFile)
            }
            is MessageAction.ShareFile -> viewModelScope.launch {
                useStoredFile(action.message, Res.string.file_open_failed, shareUtils::shareFile)
            }
            is MessageAction.SaveFile -> viewModelScope.launch { saveFile(action.message) }


            is MessageAction.DeleteMessage -> deleteMessage(action.message)
            is MessageAction.StartEditMessage -> {
                updateEditMessage(action.message)
                updateSendContent(TextContent(TextFieldValue(action.message.content)))
            }
            MessageAction.CancelEditMessage -> {
                updateEditMessage(null)
                updateSendContent(TextContent(TextFieldValue("")))
                //println("Update message sendtext to empty")
            }

            is MessageAction.ReplyToMessage -> updateReplyMessage(action.message, action.sender)
            is MessageAction.ToggleReaction -> {
                viewModelScope.launch {
                    messageRepository.reactToMessage(
                        action.messageId,
                        action.reaction
                    ).reportErrorTo(errorChannel)
                }
            }
            is MessageAction.OnSenderClick -> openUserPopup(action.senderId, action.senderName, ownId)
        }
    }

    /**
     * Opens the user popup for a group sender, friends included (user, 2026-11-28); for a blocked
     * user the popup closes itself again.
     */
    private fun openUserPopup(userId: String, name: String, ownId: String) {
        if (userId == ownId) return
        viewModelScope.launch {
            navigator.navigate(Route.UserPopup(userId = userId, name = name))
        }
    }

    private fun confirmEditMessage() {
        editMessage(message = state.value.editMessage, content = state.value.sendContent)
    }

    private fun editMessage(message: Message?, content: SendMessageContent) {
        viewModelScope.launch {

            if (content !is TextContent) return@launch
            if (message == null) return@launch

            //Block empty edit
            if (content.textMessage.text.isBlank()) return@launch

            val saved = messageRepository.editMessage(
                message = message,
                newContent = content.textMessage.text
            ).reportErrorTo(errorChannel).isSuccess

            //Clear text after editing message - a failed edit keeps it, so it can be sent again
            if (saved) onMessageAction(MessageAction.CancelEditMessage)
        }
    }




    private fun showMessageTooLong() {
        viewModelScope.launch {
            errorChannel.sendError(UiText.StringResourceText(Res.string.message_too_long))
        }
    }

    private fun onBackClick() {
        saveDraft()

        viewModelScope.launch {
            navigator.navigateBack(navigationOptions = Navigator.NavigationOptions(
                removeAllScreensByClass = listOf(Route.ChatDetails::class, Route.Chat::class)
            ))
        }
    }

    private fun onChatDetailsClick() {
        viewModelScope.launch {
            navigator.navigate(Route.ChatDetails(chatId = chatId))
        }
    }

    /**
     * The opened view-once texts, voice messages and files by their message id, shown until the chat is left. Their
     * stored rows are empty already. A picture is not in here, see [ChatState.viewOncePicture].
     */
    private val openedViewOnce = MutableStateFlow<Map<String, Message>>(emptyMap())

    /** A view-once picture is being opened. Only one at a time: there is one full screen, a second would replace it. */
    private var openingViewOncePicture = false

    /** The opened view-once files that are being saved to the device: [onCleared] must not delete them meanwhile. */
    private val savingViewOnce = mutableSetOf<Message>()

    /**
     * Opens a view-once message: a picture full screen, a text, voice message or file in its bubble. A file is
     * also saved to the device at once (user, 2027-01-02). A second tap while it loads does nothing; offline or
     * on an error there is a popup and it stays closed, also when the chat was left before it was loaded.
     * Keywords: open, view once, tap, picture, text, voice, file, save
     */
    private fun openViewOnce(message: Message) {
        val messageId = message.id ?: return
        val isPicture = message.isPicture()
        if (isPicture && (openingViewOncePicture || state.value.viewOncePicture != null)) return
        if (isPicture) openingViewOncePicture = true
        // App scope: when the chat closes meanwhile, the opened file still has to be deleted
        applicationScope.launchOnMain {
            try {
                val result = mediaDownloadTracker.whileLoading(messageId) {
                    messageRepository.openViewOnce(messageId) {
                        // A file is saved anyway, everything else would be gone without being seen
                        message.msgType == MessageType.FILE || viewModelScope.isActive
                    }
                } ?: return@launchOnMain
                val opened = (result.reportErrorTo(errorChannel) as? DataResult.Success)?.data ?: return@launchOnMain
                showOpenedViewOnce(messageId, opened)
            } finally {
                if (isPicture) openingViewOncePicture = false
            }
        }
    }

    /**
     * Shows the [opened] view-once message and saves it when it is a file. Its file is deleted at once when the
     * chat was left meanwhile, else when the chat or the picture closes.
     * Keywords: show, view once, opened, picture, file, save, delete
     */
    private suspend fun showOpenedViewOnce(messageId: String, opened: Message) {
        when {
            !viewModelScope.isActive -> Unit
            opened.isPicture() -> _state.update { it.copy(viewOncePicture = opened) }
            else -> openedViewOnce.update { it + (messageId to opened) }
        }
        if (opened.msgType == MessageType.FILE) {
            savingViewOnce += opened
            try {
                saveFile(opened)
            } finally {
                savingViewOnce -= opened
            }
        }
        if (!viewModelScope.isActive) messageRepository.closeViewOnce(listOf(opened))
    }

    /**
     * The full screen view-once picture was closed: it is gone for good.
     * Keywords: close, view once, picture, delete
     */
    private fun closeViewOncePicture() {
        val picture = state.value.viewOncePicture ?: return
        _state.update { it.copy(viewOncePicture = null) }
        messageRepository.closeViewOnce(listOf(picture))
    }

    /**
     * Keeps the full screen view-once picture in the chat and closes it: it is a normal picture there now. Stays
     * open on an error, a popup says why.
     * Keywords: keep, view once, picture, chat, normal, save
     */
    private fun keepViewOncePicture() {
        val picture = state.value.viewOncePicture ?: return
        val messageId = picture.id ?: return
        if (state.value.keepingViewOncePicture) return
        _state.update { it.copy(keepingViewOncePicture = true) }
        viewModelScope.launch {
            val result = messageRepository.keepViewOncePicture(messageId).reportErrorTo(errorChannel)
            _state.update { it.copy(keepingViewOncePicture = false) }
            when ((result as? DataResult.Success)?.data) {
                true -> {
                    if (state.value.viewOncePicture == picture) closeViewOncePicture()
                    SnackbarManager.showMessage(getString(Res.string.view_once_kept))
                }
                false -> errorChannel.sendError(UiText.StringResourceText(Res.string.view_once_keep_too_late))
                null -> Unit
            }
        }
    }

    /**
     * This message with its text and voice file back while it is one of the [opened] view-once messages.
     * Keywords: view once, opened, content, text, voice, show
     */
    private fun Message.withOpenedContent(opened: Map<String, Message>): Message {
        val content = opened[id] ?: return this
        return copy(content = content.content, mediaPath = content.mediaPath)
    }

    // Voice messages: the kmp-voice-messages controllers do the work, the ViewModel only wires them up
    private fun startRecording() {
        viewModelScope.launch {
            if (!hasMicrophonePermission()) return@launch
            // Refused during a phone call (AudioBusy); nothing records then
            voiceRecording.start().onFailure { logVoiceFailure("start the recording", it) }
        }
    }

    private suspend fun hasMicrophonePermission(): Boolean =
        permissionsManager.checkMicrophonePermission() == PermissionState.GRANTED ||
            permissionsManager.requestMicrophonePermission() == PermissionState.GRANTED

    private fun stopRecording() {
        viewModelScope.launch {
            voiceRecording.stop().onFailure { logVoiceFailure("stop the recording", it) }
        }
    }

    private fun discardRecording() {
        viewModelScope.launch {
            voiceRecording.discard().onFailure { logVoiceFailure("discard the recording", it) }
        }
    }

    /** [fileName] is the bare stored name (an old absolute path works too), [messageId] the playback id. */
    private fun playAudio(messageId: String, fileName: String) {
        if (fileName.isBlank()) return // not downloaded yet
        voicePlayback.play(messageId, voiceFiles.path(fileName))
            .onFailure { logVoiceFailure("play a voice message", it) }
    }

    private fun logVoiceFailure(what: String, error: Throwable) {
        viewModelScope.launch {
            loggingRepository.logWarning("Voice message: could not $what (${error::class.simpleName}: ${error.message})")
        }
    }

    /**
     * Mirrors the recording into the input bar: a running or recorded draft shows the voice bar,
     * and Idle (discarded or sent) switches back to an empty text field.
     */
    private fun observeVoiceRecording() {
        viewModelScope.launch {
            voiceRecording.state.collect { recording ->
                if (recording != VoiceRecordingState.Idle) {
                    updateSendContent(SendMessageContent.AudioContent(recording))
                } else if (state.value.sendContent is SendMessageContent.AudioContent) {
                    updateSendContent(TextContent(TextFieldValue("")))
                }
            }
        }
    }




    /**
     * How many of the newest messages the screen has loaded. Null until [initialMessageLimit] is
     * known, so the very first emission already holds every unread message - the new-messages
     * divider is captured from that first emission only (see [captureNewMessagesBoundary]).
     */
    private val messageLimit = MutableStateFlow<Int?>(null)

    /** One page, or more when the unread messages alone don't fit into one. */
    private val initialMessageLimit: Deferred<Int> = viewModelScope.async {
        val unreadWindow = try {
            messageRepository.getOldestUnreadSendDate(chatId)
                ?.let { messageRepository.getMessageCountSince(chatId, it) + WINDOW_MARGIN }
                ?: 0
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            loggingRepository.logWarning("ChatViewModel: Problem counting unread messages: ${e.message}")
            0
        }
        maxOf(PAGE_SIZE, unreadWindow)
    }

    /**
     * Grows the window by one page. When every stored message is already shown, the next older page
     * is fetched from the server in the same step and lands in the grown window: the list asks only
     * once per arrival at the top, so a window that grew without new rows waited until the user left
     * the top and came back.
     */
    private fun loadOlderMessages() {
        viewModelScope.launch {
            val limit = messageLimit.value ?: return@launch
            val storedCount = messageRepository.getMessageCountSince(chatId, sinceMillis = 0)
            messageLimit.value = limit + PAGE_SIZE
            if (storedCount <= limit) loadOlderPageFromServer()
        }
    }

    private var olderPageJob: Job? = null

    /**
     * One older page from the server (nothing to do when the history is complete). Its rows land
     * in the database and come back through the message window. A failure (offline) is only
     * logged: the next scroll to the top tries again.
     */
    private fun loadOlderPageFromServer() {
        if (olderPageJob?.isActive == true) return
        olderPageJob = viewModelScope.launch {
            messageRepository.loadOlderMessages(chatId).onError { error ->
                loggingRepository.logWarning("ChatViewModel: Problem loading older messages: $error")
            }
        }
    }

    /** Grows the window until [messageId] is inside it - for a search hit or a reply's original. */
    private fun loadMessagesUntil(messageId: String) {
        viewModelScope.launch {
            val sendDate = messageRepository.getMessageById(messageId)?.sendDate?.toLongOrNull() ?: return@launch
            val needed = messageRepository.getMessageCountSince(chatId, sendDate) + WINDOW_MARGIN
            val initial = initialMessageLimit.await()
            messageLimit.update { maxOf(it ?: initial, needed) }
        }
    }

    /**
     * The loaded window plus the replied-to messages that fall outside it, so a reply to an old
     * message keeps its preview. Fetched on every window emission, which fires on any write to
     * messages - so an edited or deleted original still shows up in the preview.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val windowedMessagesFlow: Flow<Pair<List<Message>, Map<String, Message>>> =
        messageLimit
            .filterNotNull()
            .flatMapLatest { limit ->
                messageRepository.getMessagesByChatIdFlow(chatId = chatId, limit = limit)
            }
            .map { messages ->
                val loadedIds = messages.mapNotNullTo(HashSet()) { it.id }
                val missingReplyIds = messages.mapNotNull { it.answerId }.filter { it !in loadedIds }.distinct()
                val olderReplyTargets = if (missingReplyIds.isEmpty()) {
                    emptyMap()
                } else {
                    messageRepository.getMessagesByIds(missingReplyIds)
                        .mapNotNull { message -> message.id?.let { id -> id to message } }
                        .toMap()
                }
                messages to olderReplyTargets
            }
            // Read by the display items and by the shown users below, but queried once
            .shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)

    private val messageDisplayMapper = MessageDisplayMapper()

    /** This chat as stored (type, members, partner); null while it is not stored. */
    private val chatFlow: Flow<Chat?> = chatRepository.getChatByIdFlow(chatId)
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val chatHeaderItemFlow: Flow<ChatListItem?> = chatFlow.flatMapLatest { chat -> chatHeaderFlow(chat) }

    /**
     * Name and picture of every user the loaded messages name. Subscribes again only when that set
     * of ids changes, not on every new message; the repository emits only on a real change.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val shownUsersFlow: Flow<Map<String, UserIdentity>> = windowedMessagesFlow
        .map { (messages, olderReplyTargets) ->
            (messages + olderReplyTargets.values).flatMapTo(mutableSetOf()) { it.shownUserIds() }
        }
        .distinctUntilChanged()
        .flatMapLatest { userIds -> userIdentityRepository.observeUsers(userIds) }

    /** Read once per chat screen, it only changes with a logout. */
    private val heardMarksStart = viewModelScope.async(start = CoroutineStart.LAZY) { settingsRepository.getHeardMarksStart() }

    /**
     * Transform message flow to display items with pre-resolved sender names.
     */
    private val messageDisplayItemsFlow: Flow<List<MessageDisplayItem>> =
        combine(
            windowedMessagesFlow,
            shownUsersFlow,
            // Only what the bubbles show: a write to another chat column builds no new list
            chatFlow.map { chat -> (chat?.type ?: ChatType.DIRECT) to chat?.members.orEmpty() }.distinctUntilChanged(),
            userRepository.observeOwnTagIds(SessionCache.ownUserIdFlow),
            openedViewOnce,
        ) { (messages, olderReplyTargets), users, (chatType, members), ownTagIds, opened ->
            captureNewMessagesBoundary(messages)
            messageDisplayMapper.map(
                messages = if (opened.isEmpty()) messages else messages.map { it.withOpenedContent(opened) },
                olderReplyTargets = olderReplyTargets,
                users = users,
                chatType = chatType,
                members = members,
                newMessagesBoundaryId = newMessagesBoundary?.messageId,
                ownId = SessionCache.requireLoggedIn()?.userId.orEmpty(),
                ownTagIds = ownTagIds,
                heardMarksStart = heardMarksStart.await(),
                nameText = userIdentityNameText(),
            )
        }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    /**
     * The people of this chat, suggested first when typing `@`: the group members and everyone the
     * group's event shows (creator, invited, answered), or the partner of a 1:1 chat. Never the own user.
     * Plus the tags the chat's members have (as this device sees them): the only tags `@tag` suggests.
     */
    private suspend fun loadMentionContextIds(): Set<String> {
        val chat = chatRepository.getChatById(chatId) ?: return emptySet()
        val ids = when (chat.type) {
            ChatType.GROUP -> {
                val eventUserIds = eventRepository.getEventFlowForChat(chatId).first()?.shownUserIds().orEmpty()
                chat.members.map { it.userId } + eventUserIds
            }
            ChatType.DIRECT -> listOfNotNull(chat.partnerUserId)
        }
        val ownId = SessionCache.requireLoggedIn()?.userId.orEmpty()
        val memberTagIds = chat.members
            .filter { it.userId != ownId }
            .mapNotNull { userRepository.getUserById(it.userId) }
            .flatMapTo(mutableSetOf()) { user -> user.tags.map { it.tagId } }
        return ids.toSet() - ownId + memberTagIds
    }

    /** Actions that change the chat (answer, react, vote, edit, delete); none in a left group. */
    private fun MessageAction.changesChat(): Boolean = when (this) {
        is MessageAction.VotePoll, is MessageAction.AddCustomPollOption, is MessageAction.DeletePollOption,
        is MessageAction.StartEditPoll, is MessageAction.DeleteMessage, is MessageAction.StartEditMessage,
        is MessageAction.ReplyToMessage, is MessageAction.ToggleReaction -> true
        else -> false
    }

    /** The top bar row: the group with its event mark, or the partner with their online state. */
    private fun chatHeaderFlow(chat: Chat?): Flow<ChatListItem?> {
        val partnerId = chat?.partnerUserId
        return when {
            chat == null -> flowOf(null)
            chat.type == ChatType.GROUP -> eventRepository.getEventFlowForChat(chat.id)
                .map { event -> chat.toChatListItem(hasEvent = event != null) }
            partnerId == null -> flowOf(null)
            else -> combine(
                userRepository.getUserByIdFlow(partnerId),
                userRepository.onlineFriendIdsFlow
            ) { user, onlineFriendIds ->
                user?.toChatListItem(chatId = chat.id, isOnline = partnerId in onlineFriendIds)
            }
        }
    }

    /** Set on the first list; later lists only move it above unseen messages the sync brings in late. */
    private fun captureNewMessagesBoundary(messages: List<Message>) {
        if (messages.isEmpty()) return
        if (newMessagesBoundaryComputed) {
            newMessagesBoundary = newMessagesBoundary?.withLateNewMessages(messages)
            return
        }
        newMessagesBoundaryComputed = true
        newMessagesBoundary = messages.newMessagesBoundary()
    }




    init {
        // Start loading messages once the initial window size is known. max() because a
        // loadMessagesUntil() (search jump) may already have asked for a bigger one.
        viewModelScope.launch {
            val initial = initialMessageLimit.await()
            messageLimit.update { maxOf(it ?: 0, initial) }
        }

        // Fewer stored messages than one window (a chat whose first page failed while offline, or
        // a short history): ask the server for an older page once. Nothing to do when complete.
        viewModelScope.launch {
            val initial = initialMessageLimit.await()
            if (windowedMessagesFlow.first().first.size < initial) loadOlderPageFromServer()
        }

        // Chat partner (user or group) for the top bar, kept up to date from the database.
        viewModelScope.launch {
            chatHeaderItemFlow.collectLatest { partner ->
                _state.update { it.copy(chatPartner = partner) }
            }
        }

        viewModelScope.launch {
            val contextIds = loadMentionContextIds()
            _state.update { it.copy(mentionContextIds = contextIds) }
        }

        viewModelScope.launch {
            settingsRepository.getUseMdFlow()
                .catch { exception ->
                    loggingRepository.logWarning("ChatViewModel: Problem getting MD preference: ${exception.message}")
                }
                .collect { value ->
                    _state.update { it.copy(markdownEnabled = value) }
                }
        }

        // Desktop has no camera
        if (appVersion.isMobile()) viewModelScope.launch {
            settingsRepository.getQuickSnapFlow()
                .catch { exception ->
                    loggingRepository.logWarning("ChatViewModel: Problem getting quick snap setting: ${exception.message}")
                }
                .collect { value ->
                    _state.update { it.copy(quickSnapEnabled = value) }
                }
        }

        viewModelScope.launch {
            settingsRepository.getQuickReactionsFlow()
                .catch { exception ->
                    loggingRepository.logWarning("ChatViewModel: Problem getting quick reactions: ${exception.message}")
                }
                .collect { value ->
                    _state.update { it.copy(quickReactions = value) }
                }
        }

        // load draft
        viewModelScope.launch {
            settingsRepository.getDraft(chatId = chatId)
                .catch { exception ->
                    loggingRepository.logWarning("ChatViewModel: Problem getting draft: ${exception.message}")
                }
                .collect { value ->
                    if(value != null && (state.value.sendContent as? TextContent)?.textMessage?.text.isNullOrEmpty()){
                        updateSendContent(TextContent(TextFieldValue(value)))
                    }
                }
        }


        //Set messages read on start
        //setAllMessagesRead() Automatically on list change

        //Set all messages read on app resumed. Also the retry hook for a read the server never
        //accepted: nothing is written locally any more, so a failed attempt leaves the list
        //unchanged and the messages collector below has no new emission to react to.
        viewModelScope.launch {
            AppLifecycleManager.appResumedEvent.collectLatest {
                if (SessionCache.isLoggedIn() && hasUnreadMessages()) {
                    setAllMessagesRead()
                }
            }
        }

        //Set all messages read when this chat comes back on screen (e.g. back from ChatDetails).
        //The collector below only marks read while the chat is visible, so messages that arrived
        //meanwhile would otherwise stay unread until the next list change or app resume.
        viewModelScope.launch {
            OpenChatTracker.current.collectLatest { openChat ->
                if (openChat?.chatId != chatId) return@collectLatest
                delay(OpenChatTracker.AUTO_READ_DELAY)
                if (!OpenChatTracker.isSeen(chatId = chatId)) return@collectLatest
                if (SessionCache.isLoggedIn() && hasUnreadMessages()) {
                    setAllMessagesRead()
                }
            }
        }

        // Messages: keep displayItems in ChatState up to date, and set all messages read on change
        viewModelScope.launch {
            messageDisplayItemsFlow.collectLatest { displayItems ->
                _state.update { it.copy(displayItems = displayItems) }

                if (AppLifecycleManager.isAppInForeground) {
                    // A message landing while the user is leaving the app (home swipe still
                    // running, activity not yet paused) must not be marked read unseen - wait,
                    // then require the chat to still be on screen. A newer emission cancels the
                    // wait (collectLatest), and an abandoned read is retried by appResumedEvent.
                    delay(OpenChatTracker.AUTO_READ_DELAY)
                    if (!OpenChatTracker.isSeen(chatId = chatId)) return@collectLatest

                    val messageItems = displayItems.filterIsInstance<MessageDisplayItem.MessageItem>()
                    // Messages come back newest-first (see MessageDao.getMessagesByChatIdFlow),
                    // so the newest is the first MessageItem, not the last.
                    val newestMessageId = messageItems.firstOrNull()?.message?.id
                    val hasUnread = messageItems.any { !it.message.readByMe }
                    // lastMarkedReadMessageId is advanced by setAllMessagesRead() itself, and only
                    // if the server accepted - so a sync that brings this chat back unread retries
                    // instead of being swallowed by the guard.
                    if (hasUnread && newestMessageId != markReadGuard.lastMarkedReadMessageId) {
                        setAllMessagesRead()
                    }
                }
            }
        }
        observeVoiceRecording()

        //println("ChatViewModel Incoming Data: ${IncomingDataManager.sharedText.value}")
        if(IncomingDataManager.isNewDataAvailable()){
            if (IncomingDataManager.isNewImageDataAvailable()) {
                val sharedImages = IncomingDataManager.sharedImages.value ?: emptyList()
                viewModelScope.launch {
                    stageImages(sharedImages, text = TextFieldValue(IncomingDataManager.sharedText.value ?: ""))
                    IncomingDataManager.clearAllData()
                }
            } else {
                updateSendContent(TextContent(TextFieldValue(IncomingDataManager.sharedText.value ?: "")))
                IncomingDataManager.updateText(null)
            }
        }

    }

    override fun onCleared() {
        super.onCleared()
        saveDraft()
        voiceRecording.release()
        voicePlayback.release()
        messageRepository.closeViewOnce(openedViewOnce.value.values - savingViewOnce + listOfNotNull(state.value.viewOncePicture))
    }

}

/** Size of the copy a chat image is sent as by default (without full quality). */
private const val CHAT_IMAGE_TARGET_BYTES = 700_000
