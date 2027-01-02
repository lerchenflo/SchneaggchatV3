package org.lerchenflo.schneaggchatv3mp.chat.presentation.imageviewer

import androidx.compose.runtime.Immutable
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message

/**
 * One page of the image viewer. [pictureUrl] is null while the file is not on this device yet
 * (older than the auto-download window): a tap on its download button loads it.
 */
@Immutable
data class ViewerImage(
    val localPK: Long,
    val pictureUrl: String?,
    val sendDate: Long,
    val message: Message,
)

data class ImageViewerState(
    // Every image of the chat, oldest first, so swiping left goes to newer ones
    val images: List<ViewerImage> = emptyList(),
    val isLoading: Boolean = true,
    // Images that are still loading: their page shows a spinner
    val loadingMessageIds: Set<String> = emptySet(),
)

sealed interface ImageViewerAction {
    // Tap on the download button: a picture not on this device yet starts loading
    data class OnLoadImage(val image: ViewerImage) : ImageViewerAction
    // Save the picture to the gallery / downloads
    /** [layerShown]: its texts and drawings are visible right now, the saved picture looks the same. */
    data class OnSaveClick(val image: ViewerImage, val layerShown: Boolean) : ImageViewerAction
}
