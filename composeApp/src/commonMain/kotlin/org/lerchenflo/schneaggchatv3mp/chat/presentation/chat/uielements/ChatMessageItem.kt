package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.uielements

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.lerchenflo.voicemessages.VoicePlaybackState
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageDisplayItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.SenderInfo
import org.lerchenflo.schneaggchatv3mp.chat.domain.ViewOnceKept
import org.lerchenflo.schneaggchatv3mp.chat.domain.ViewOnceOpened
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.MessageAction
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.HeardBar
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.MessageViewWithActions
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.options.DeleteMessageAlert
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.options.MessageDetailsDialog
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.options.MessageOptionPopup
import org.lerchenflo.schneaggchatv3mp.utilities.device.copyToClipboard
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.view_once_kept_by
import schneaggchatv3mp.composeapp.generated.resources.view_once_kept_in_chat
import schneaggchatv3mp.composeapp.generated.resources.view_once_status_closed
import schneaggchatv3mp.composeapp.generated.resources.view_once_status_count
import schneaggchatv3mp.composeapp.generated.resources.view_once_status_opened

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
        Column(horizontalAlignment = Alignment.End) {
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
                notHeard = item.notHeard,
                voters = item.resolvedVoters,
                ownId = ownId
            )
            item.viewOnceOpened?.let { ViewOnceStatus(it) }
            item.viewOnceKept?.let { ViewOnceKeptStatus(it) }
            if (item.heardBy.isNotEmpty()) HeardBar(item.heardBy)
        }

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

/**
 * Below an own view-once message: whether it was opened, in a group by how many.
 * Keywords: view once, status, opened, sender, count
 */
@Composable
private fun ViewOnceStatus(opened: ViewOnceOpened, modifier: Modifier = Modifier) {
    MessageStatusText(
        text = when {
            opened.opened == 0 -> stringResource(Res.string.view_once_status_closed)
            opened.of == 1 -> stringResource(Res.string.view_once_status_opened)
            else -> stringResource(Res.string.view_once_status_count, opened.opened, opened.of)
        },
        modifier = modifier
    )
}

/**
 * Below an own picture that was sent as view once and kept by a receiver: who it was, in a group only that.
 * Keywords: view once, kept, status, sender, picture
 */
@Composable
private fun ViewOnceKeptStatus(kept: ViewOnceKept, modifier: Modifier = Modifier) {
    MessageStatusText(
        text = kept.byName?.let { stringResource(Res.string.view_once_kept_by, it) } ?: stringResource(Res.string.view_once_kept_in_chat),
        modifier = modifier
    )
}

/**
 * A small line of text below an own message.
 * Keywords: status, line, text, small, below, message
 */
@Composable
private fun MessageStatusText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(end = 6.dp, bottom = 4.dp)
    )
}

@Preview
@Composable
private fun ViewOnceStatusPreview() {
    SchneaggchatTheme {
        Column {
            ViewOnceStatus(ViewOnceOpened(opened = 0, of = 5))
            ViewOnceStatus(ViewOnceOpened(opened = 2, of = 5))
            ViewOnceStatus(ViewOnceOpened(opened = 1, of = 1))
            ViewOnceKeptStatus(ViewOnceKept(byName = "Luca"))
            ViewOnceKeptStatus(ViewOnceKept(byName = null))
        }
    }
}
