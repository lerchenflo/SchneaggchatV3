package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat

import androidx.compose.runtime.Stable
import androidx.compose.ui.text.input.TextFieldValue
import io.github.ismoy.imagepickerkmp.picker.GalleryPhotoResult
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.DEFAULT_QUICK_REACTIONS
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageDisplayItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.NewPoll
import org.lerchenflo.schneaggchatv3mp.chat.domain.SenderInfo
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.PickedFile
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureLayer

@Stable
data class ChatState(
    val chatId: String = "",
    val chatPartner: ChatListItem? = null,
    val displayItems: List<MessageDisplayItem> = emptyList(),
    val sendContent: SendMessageContent = SendMessageContent.TextContent(TextFieldValue("")),
    /** The [sendContent] goes out as view once. Only on while [SendMessageContent.allowsViewOnce] is true. */
    val sendViewOnce: Boolean = false,
    /** The view-once picture shown full screen right now, gone for good when it is closed. */
    val viewOncePicture: Message? = null,
    /** The server is being asked right now to keep the [viewOncePicture] in the chat. */
    val keepingViewOncePicture: Boolean = false,
    /** The input bar has the quick snap button: turned on in the settings and not on desktop. */
    val quickSnapEnabled: Boolean = false,
    /** The photo taken with the quick snap button, shown full screen until it is sent or discarded. */
    val quickSnap: QuickSnap? = null,
    val replyMessage: Message? = null,
    val replyMessageSender: SenderInfo? = null,
    val editMessage: Message? = null,
    val editPollMessage: Message? = null,
    val isSavingPollEdit: Boolean = false,
    val markdownEnabled: Boolean = false,
    val quickReactions: List<String> = DEFAULT_QUICK_REACTIONS,
    val maxVoiceMsgTime: Long = 0L,
    /** Suggested first when typing `@` in this chat: the group members and event people, or the partner. */
    val mentionContextIds: Set<String> = emptySet(),
)

/** A photo just taken with the quick snap button, not sent yet. */
@Stable
data class QuickSnap(
    val image: StagedImage,
    /** Where the camera put the original. Its file is deleted already, saving writes it there again. */
    val photoUri: String,
    /** Goes out as view once: on for every new snap, off sends it as a normal picture (user, 2027-01-02). */
    val viewOnce: Boolean = true,
    /** Texts and drawings on the photo, written into the file when it is sent or saved. */
    val layer: PictureLayer = PictureLayer(),
    /** The [layer] the original went into the gallery with, null while it is not saved. */
    val savedLayer: PictureLayer? = null,
    /** The original is being saved right now, a second tap must not save it twice. */
    val saving: Boolean = false,
) {
    /** False again after a change of the texts or drawings. */
    val saved: Boolean get() = savedLayer == layer
}

sealed interface ChatAction {
    data object OnBackClick : ChatAction
    data object OnChatDetailsClick : ChatAction

    data class OnSendContentChange(val content: SendMessageContent) : ChatAction
    /** The "1" button of the input bar: the staged content goes out as view once, or not. */
    data class OnSendViewOnceChange(val viewOnce: Boolean) : ChatAction
    data object OnSendClick : ChatAction

    data object OnConfirmEditClick : ChatAction
    data object OnCancelReply : ChatAction

    /** [fromCamera]: taken with the in-app camera, so the original also goes into the gallery. */
    data class OnImagesSelected(val results: List<GalleryPhotoResult>, val fromCamera: Boolean = false) : ChatAction
    data class OnFilesSelected(val files: List<PickedFile>) : ChatAction
    data class OnCreatePoll(val poll: NewPoll) : ChatAction
    data class OnSaveEditedPoll(val poll: NewPoll) : ChatAction

    data object OnCloseViewOncePicture : ChatAction
    /** The opened view-once picture becomes a normal one for everybody, already confirmed by the user. */
    data object OnKeepViewOncePicture : ChatAction

    data class OnQuickSnapTaken(val photo: GalleryPhotoResult) : ChatAction
    data class OnQuickSnapLayerChange(val layer: PictureLayer) : ChatAction
    data class OnQuickSnapViewOnceChange(val viewOnce: Boolean) : ChatAction
    data object OnQuickSnapSend : ChatAction
    /** Saves the original into the own gallery, never done without this tap (user, 2027-01-02). */
    data object OnQuickSnapSave : ChatAction
    data object OnQuickSnapDiscard : ChatAction

    data object OnStartRecording : ChatAction
    data object OnStopRecording : ChatAction
    data object OnDiscardRecording : ChatAction

    // Message-level actions (reply/react/edit/delete/copy/details/poll/audio playback/...),
    // unchanged - see MessageAction. Wrapped so composables only need one onAction callback.
    data class OnMessageAction(val action: MessageAction) : ChatAction

    // Message window: the list only holds the newest messages and grows on demand.
    data object OnLoadOlderMessages : ChatAction
    data class OnLoadMessagesUntil(val messageId: String) : ChatAction
}
