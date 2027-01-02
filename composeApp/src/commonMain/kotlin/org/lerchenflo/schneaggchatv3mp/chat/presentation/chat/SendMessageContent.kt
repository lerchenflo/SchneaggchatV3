package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat

import androidx.compose.ui.text.input.TextFieldValue
import io.github.lerchenflo.voicemessages.VoiceRecordingState
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.PickedFile
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureLayer
import org.lerchenflo.schneaggchatv3mp.utilities.media.withPictureLayer
import org.lerchenflo.schneaggchatv3mp.utilities.media.withoutPictureLayer

/**
 * The content currently staged in the chat's input bar - plain text, a set of images or files with
 * an optional caption, or an in-progress / recorded voice message. Top-level (not nested in
 * ChatViewModel) so the pure-UI input composables under uielements/ don't need a ViewModel
 * import just to reference the type.
 */
sealed class SendMessageContent {

    /**
     * Whether this can be sent as view once: a text, pictures, files or a voice message (also while it
     * still records), never an empty text field.
     * Keywords: view once, allowed, possible, button, input
     */
    fun allowsViewOnce(): Boolean = when (this) {
        is TextContent -> textMessage.text.isNotEmpty()
        is ImageContent, is AudioContent, is FileContent -> true
    }

    data class TextContent(val textMessage: TextFieldValue) : SendMessageContent()
    /** [fullQuality]: send the originals instead of the small copies; off for every new pick. */
    data class ImageContent(
        val images: List<StagedImage>,
        var text: TextFieldValue,
        val fullQuality: Boolean = false,
    ) : SendMessageContent()
    /** Every file becomes its own message, the caption [text] goes to the first one. */
    data class FileContent(val files: List<PickedFile>, val text: TextFieldValue) : SendMessageContent()
    /** A running ([VoiceRecordingState.Recording]) or finished ([VoiceRecordingState.Recorded]) voice message, never Idle. */
    data class AudioContent(val recording: VoiceRecordingState) : SendMessageContent()
}

/**
 * One image staged for sending: [original] as it was picked or shared (full quality, metadata
 * kept) and [compressed], the small copy that is sent by default and shown in the preview.
 * [layer] holds the texts and drawings the file came with, null without any and when they are painted into it. The
 * sender decides with [layerShown] whether they are sent (user, 2027-01-02).
 */
class StagedImage(
    val original: ByteArray,
    val compressed: ByteArray,
    val layer: PictureLayer? = null,
    val layerShown: Boolean = false,
) {
    /**
     * The same picture with its texts and drawings shown or hidden.
     * Keywords: picture, staged, layer, show, hide, toggle
     */
    fun withLayerShown(shown: Boolean): StagedImage = StagedImage(original, compressed, layer, shown)

    /**
     * [picture], one of the two copies, as it is sent: with the texts and drawings, or without any trace of them.
     * Keywords: picture, send, layer, text, drawing, remove, keep
     */
    fun withSentLayer(picture: ByteArray): ByteArray = when {
        layer == null -> picture
        layerShown -> picture.withPictureLayer(layer.copy(hidden = false)) ?: picture
        else -> picture.withoutPictureLayer()
    }
}
