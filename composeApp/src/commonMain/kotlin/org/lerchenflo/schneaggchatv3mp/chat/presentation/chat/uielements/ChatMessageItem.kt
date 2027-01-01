package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.uielements

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.lerchenflo.voicemessages.VoicePlaybackState
import kotlinx.coroutines.flow.StateFlow
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageDisplayItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.SenderInfo
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.MessageAction
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.MessageViewWithActions
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.options.DeleteMessageAlert
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.options.MessageDetailsDialog
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.options.MessageOptionPopup
import org.lerchenflo.schneaggchatv3mp.utilities.device.copyToClipboard

/**
 * A single message bubble plus its long-press options popup and the delete/details dialogs it
 * can open. One instance per MessageDisplayItem.MessageItem in the chat's LazyColumn.
 */
@Composable
fun ChatMessageItem(
    item: MessageDisplayItem.MessageItem,
    replyMessage: Message?,
    replyMessageSender: SenderInfo?,
    isHighlighted: Boolean,
    ownId: String,
    chatId: String,
    useMarkdown: Boolean,
    quickReactions: List<String>,
    playbackProgress: StateFlow<VoicePlaybackState>,
    onReplyPreviewClick: () -> Unit,
    onAction: (MessageAction) -> Unit,
    modifier: Modifier = Modifier,
    /** A group the own user left: no reply, reaction, vote, edit or delete. */
    readOnly: Boolean = false,
) {
    val message = item.message

    var showMessageOptionPopup by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()){
        MessageViewWithActions(
            useMD = useMarkdown,
            selectedChatId = chatId,
            message = message,
            sender = item.sender,  // Pre-resolved sender name + color!
            minimal = item.messageMinimal,
            modifier = Modifier,
            replyMessage = replyMessage,
            replyMessageSender = replyMessageSender,
            replyMessageOnClick = onReplyPreviewClick,
            isHighlighted = isHighlighted,
            isAboutMe = item.isAboutMe,
            onReplyCall = {
                onAction(MessageAction.ReplyToMessage(message, item.sender))
            },
            onLongPress = {
                showMessageOptionPopup = true
            },
            onAction = onAction,
            doubleTapReaction = quickReactions.firstOrNull().takeUnless { readOnly },
            playbackProgress = playbackProgress,
            voters = item.resolvedVoters,
            ownId = ownId
        )

        var showDeleteAlert by remember { mutableStateOf(false) }
        var showDetailsDialog by remember { mutableStateOf(false) }

        MessageOptionPopup(
            expanded = showMessageOptionPopup,
            message = message,
            quickReactions = quickReactions,
            onDismissRequest = { showMessageOptionPopup = false },
            onReply = { onAction(MessageAction.ReplyToMessage(message, item.sender)) },
            onCopy = {
                copyToClipboard(message.content)
                showMessageOptionPopup = false
            },
            onDelete = {
                showDeleteAlert = true
                showMessageOptionPopup = false
            },
            onEdit = {
                onAction(
                    if (message.msgType == MessageType.POLL) MessageAction.StartEditPoll(message)
                    else MessageAction.StartEditMessage(message)
                )
                showMessageOptionPopup = false
            },
            onDetails = {
                showDetailsDialog = true
                showMessageOptionPopup = false
            },
            onReact = { reaction ->
                onAction(MessageAction.ToggleReaction(message.id ?: "", reaction))
                showMessageOptionPopup = false
            },
            onSaveFile = { onAction(MessageAction.SaveFile(message)) },
            onShareFile = { onAction(MessageAction.ShareFile(message)) },
            readOnly = readOnly,
            modifier = Modifier.align(
                if (message.myMessage) Alignment.TopEnd else Alignment.TopStart
            )
        )

        if(showDeleteAlert) {
            DeleteMessageAlert(
                onDismiss = { showDeleteAlert = false },
                onConfirm = {
                    onAction(MessageAction.DeleteMessage(message))
                    showDeleteAlert = false
                },
                message = message,
                selectedChatId = chatId,
                sender = item.sender,
                ownId = ownId
            )
        }

        if(showDetailsDialog) {
            MessageDetailsDialog(
                onDismiss = { showDetailsDialog = false },
                message = message,
                selectedChatId = chatId,
                sender = item.sender,
                ownId = ownId,
                resolvedReactions = item.resolvedReactions,
                resolvedReaders = item.resolvedReaderList
            )
        }
    }
}
