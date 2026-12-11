package org.lerchenflo.schneaggchatv3mp.chat.presentation.imageviewer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.isViewableImage
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.MediaDownloadTracker
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager

/** Backs the fullscreen image viewer: every image of one chat, to swipe through. */
class ImageViewerViewModel(
    private val messageRepository: MessageRepository,
    private val mediaDownloadTracker: MediaDownloadTracker,
    private val pictureManager: PictureManager,

    private val chatId: String,
) : ViewModel() {

    private val _state = MutableStateFlow(ImageViewerState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            messageRepository.getImageMessagesForChatFlow(chatId)
                .map { messages ->
                    // The query is newest first
                    messages.asReversed()
                        .filter { it.isViewableImage() }
                        .map { message ->
                            ViewerImage(
                                localPK = message.localPK,
                                pictureUrl = message.pictureUrl?.ifEmpty { null },
                                sendDate = message.getSendDateAsLong(),
                                message = message,
                            )
                        }
                }
                .flowOn(Dispatchers.Default)
                .collect { images -> _state.update { it.copy(images = images, isLoading = false) } }
        }
        viewModelScope.launch {
            mediaDownloadTracker.downloading.collect { ids -> _state.update { it.copy(loadingMessageIds = ids) } }
        }
    }

    fun onAction(action: ImageViewerAction) {
        when (action) {
            is ImageViewerAction.OnLoadImage -> if (action.image.pictureUrl == null) mediaDownloadTracker.download(action.image.message)
            is ImageViewerAction.OnSaveClick -> saveImage(action.image)
        }
    }

    private fun saveImage(image: ViewerImage) {
        val pictureUrl = image.pictureUrl ?: return
        viewModelScope.launch {
            pictureManager.downloadImage(pictureUrl, "Schneaggchat_${image.sendDate}.jpeg")
        }
    }
}
