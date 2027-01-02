package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lerchenflo.voicemessages.VoicePlaybackState
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageMinimal
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.SenderInfo
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.chat.domain.viewOnceCover
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.MessageAction
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.ReadIndicator
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.ReadState
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.audio.AudioMessageContentView
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.file.FileMessageContentView
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.image.ImageMessageContentView
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.poll.PollMessageContentView
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.text.TextMessageContentView
import org.lerchenflo.schneaggchatv3mp.sharedUi.readableMemberNameColor
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToString
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.message_edited
import schneaggchatv3mp.composeapp.generated.resources.message_unknown_type

/**
 * What a message bubble holds: the sender's name (groups only), the content by [Message.msgType] (or the
 * cover of a view-once message), and below it the edited mark, time and read state.
 * Keywords: message, bubble, content, type, sender name, time, read state
 */
@Composable
fun MessageContent(
    ownId: String,
    modifier: Modifier = Modifier,
    message: Message,
    useMD: Boolean = false,
    mymessage: Boolean = false,
    selectedChatId: String,
    sender: SenderInfo? = null,
    minimal: MessageMinimal = MessageMinimal.NONE,
    voters: Map<String, UserIdentity> = emptyMap(),
    onAction: (MessageAction) -> Unit = {},
    playbackProgress: StateFlow<VoicePlaybackState>? = null,
    /** A received voice message the own user has not heard yet: shows a dot. */
    notHeard: Boolean = false,
){
    //Farbiger kasten
    Box(
        modifier = modifier

    ){
        //Contentbox gesammt
        Column(
            modifier = Modifier // Remove the modifier parameter here
        ){
            // Show name for groups/other senders
            val senderName = sender?.name
            if (!mymessage && !senderName.isNullOrEmpty() && sender.inGroupChat && (minimal == MessageMinimal.FIRST || minimal == MessageMinimal.NONE)) {
                Text(
                    text = senderName,
                    color = readableMemberNameColor(sender.color),
                    modifier = Modifier
                        // No ripple: for friends the tap does nothing, only non-friends get a popup
                        .clickable(interactionSource = null, indication = null) {
                            message.senderId?.let { onAction(MessageAction.OnSenderClick(it, senderName)) }
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            //Contentrow
            val viewOnceCover = remember(message, ownId) { message.viewOnceCover(ownId) }
            Row {
                if (viewOnceCover != null) ViewOnceContentView(
                    message = message,
                    cover = viewOnceCover,
                    myMessage = mymessage,
                    onAction = onAction,
                ) else when(message.msgType){
                    MessageType.TEXT -> TextMessageContentView(
                        useMD = useMD,
                        message = message,
                        myMessage = mymessage,
                        ownId = ownId,
                        inGroupChat = sender?.inGroupChat == true,
                    )

                    MessageType.POLL -> PollMessageContentView(
                        message = message,
                        useMD = useMD,
                        myMessage = mymessage,
                        onAction = onAction,
                        voters = voters,
                        ownId = ownId
                    )

                    MessageType.IMAGE -> ImageMessageContentView(
                        message = message,
                        ownId = ownId,
                        inGroupChat = sender?.inGroupChat == true,
                        modifier = Modifier,
                        myMessage = mymessage,
                        useMD = useMD,
                        onAction = onAction
                    )

                    MessageType.AUDIO ->{
                        AudioMessageContentView(
                            message = message,
                            modifier = Modifier,
                            myMessage = mymessage,
                            useMD = useMD,
                            onAction = onAction,
                            playbackProgress = playbackProgress,
                            notHeard = notHeard,
                        )
                    }

                    MessageType.FILE -> FileMessageContentView(
                        message = message,
                        ownId = ownId,
                        inGroupChat = sender?.inGroupChat == true,
                        myMessage = mymessage,
                        useMD = useMD,
                        onAction = onAction,
                    )

                    // Unreachable - SYSTEM messages are rendered as a standalone
                    // MessageDisplayItem.SystemMessage in Chat.kt, never wrapped in a bubble.
                    MessageType.SYSTEM -> {}

                    MessageType.UNKNOWN -> MediaPlaceholder(
                        icon = Icons.Outlined.SystemUpdate,
                        text = stringResource(Res.string.message_unknown_type),
                        // The pair AudioMessageContentView uses on the same bubble
                        color = if (mymessage) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            //Sendedatum / Gelesen row
            Box(
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(end = 6.dp)
            ) {
                Row(){
                    if (message.edited) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(Res.string.message_edited),
                            modifier = Modifier
                                .padding(end = 2.dp)
                                .size(12.dp)
                                .align(Alignment.CenterVertically)
                        )
                    }

                    //zit
                    Text(
                        text = millisToString(message.sendDate.toLong(), format = "HH:mm"),
                        textAlign = TextAlign.End,
                        fontSize = 12.sp,
                    )

                    // gelesen haken
                    // Cache expensive read state calculation

                    val readState = remember(message.sent, message.readers, selectedChatId, mymessage) {
                        when {
                            !mymessage -> ReadState.None
                            !message.sent -> ReadState.NotSent
                            message.isReadById(selectedChatId) -> ReadState.Read
                            else -> ReadState.Sent
                        }
                    }

                    if (readState != ReadState.None) {
                        ReadIndicator(
                            state = readState,
                            modifier = Modifier
                                .padding(start = 2.dp)
                                .align(Alignment.CenterVertically)
                        )
                    }
                }
            }
        }
    }
}