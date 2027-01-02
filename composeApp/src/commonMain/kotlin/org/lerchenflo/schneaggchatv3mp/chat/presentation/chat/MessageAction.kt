package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat

import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.SenderInfo

sealed interface MessageAction {
    // Poll actions
    data class VotePoll(val messageId: String, val optionId: String, val checked: Boolean) : MessageAction
    data class AddCustomPollOption(val messageId: String, val text: String, val maxAnswers: Int?, val parentOptionId: String? = null) : MessageAction
    data class DeletePollOption(val messageId: String, val optionId: String) : MessageAction
    data object PollMessageNotSent : MessageAction
    data class StartEditPoll(val message: Message) : MessageAction
    data object CancelEditPoll : MessageAction

    // Audio actions
    data class PlayAudio(val messageId: String, val audioPath: String, ) : MessageAction
    data class PauseAudio(val dummy: Boolean = true) : MessageAction

    data class SeekAudio(val messageId: String, val position: Long) : MessageAction

    // Image actions
    /** Tap on an image, voice message or file that is not on this device yet: load it now. */
    data class DownloadMedia(val message: Message) : MessageAction

    /** Tap on a closed view-once message of somebody else: shows its content, once. */
    data class OpenViewOnce(val message: Message) : MessageAction

    // File actions, all three only for a file that is on this device
    /** Opens it in another app at once, programs too (user, 2027-01-01). */
    data class OpenFile(val message: Message) : MessageAction
    data class ShareFile(val message: Message) : MessageAction
    data class SaveFile(val message: Message) : MessageAction


    // Message actions (moving existing ones to be consistent)
    data class DeleteMessage(val message: Message) : MessageAction
    data class StartEditMessage(val message: Message) : MessageAction

    data object CancelEditMessage: MessageAction
    data class ReplyToMessage(
        val message: Message,
        val sender: SenderInfo? = null,
    ) : MessageAction

    data class ToggleReaction(val messageId: String, val reaction: String) : MessageAction

    /** Tap on a sender name in a group chat; opens the user popup for non-friends. */
    data class OnSenderClick(val senderId: String, val senderName: String) : MessageAction
}