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
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.reportGallerySave
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.isViewableImage
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.MediaDownloadTracker
import org.lerchenflo.schneaggchatv3mp.utilities.media.GallerySave
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import org.lerchenflo.schneaggchatv3mp.utilities.media.saveAsShown
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.picture_saved

/** Backs the fullscreen image viewer: every image of one chat, to swipe through. */
class ImageViewerViewModel(
    private val messageRepository: MessageRepository,
    private val mediaDownloadTracker: MediaDownloadTracker,
    private val pictureManager: PictureManager,
    private val errorChannel: ErrorChannel,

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
                        .map { it.toViewerImage() }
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
            is ImageViewerAction.OnLoadImage -> mediaDownloadTracker.download(action.image.message)
            is ImageViewerAction.OnSaveClick -> saveImage(action.image, action.layerShown)
        }
    }

    private fun saveImage(image: ViewerImage, layerShown: Boolean) {
        val pictureUrl = image.pictureUrl ?: return
        viewModelScope.launch {
            saveStoredPictureByHand(pictureManager, errorChannel, pictureUrl, image.sendDate, layerShown)
        }
    }
}

/**
 * This image message as a page of the viewer.
 * Keywords: message, picture, viewer, page, convert
 */
internal fun Message.toViewerImage(): ViewerImage = ViewerImage(
    localPK = localPK,
    pictureUrl = mediaPath?.ifEmpty { null },
    sendDate = getSendDateAsLong(),
    message = this,
)

/**
 * The save button of a stored picture (image viewer, shared images): copies it into the gallery
 * (desktop: Downloads), then "Picture saved" as a snackbar or an error popup that says why it did
 * not work (user, 2026-12-21). Its texts and drawings are painted in, unless [layerShown] is false.
 * Keywords: save, download, picture, gallery, button, layer
 */
internal suspend fun saveStoredPictureByHand(
    pictureManager: PictureManager,
    errorChannel: ErrorChannel,
    storedPicture: String,
    sendDate: Long,
    layerShown: Boolean = true,
) {
    // Own name, so on desktop it does not replace the copy with the texts
    val fileName = if (layerShown) "Schneaggchat_$sendDate.jpeg" else "Schneaggchat_${sendDate}_clean.jpeg"
    val result = pictureManager.saveAsShown(pictureManager.path(storedPicture), layerShown) { filePath ->
        pictureManager.downloadImage(filePath, fileName)
    }
    if (result == GallerySave.SAVED) {
        SnackbarManager.showMessage(getString(Res.string.picture_saved))
    } else {
        errorChannel.reportGallerySave(result)
    }
}
