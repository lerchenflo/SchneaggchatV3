package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import io.github.lerchenflo.voicemessages.VoicePlaybackState
import kotlinx.coroutines.flow.StateFlow
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageMinimal
import org.lerchenflo.schneaggchatv3mp.chat.domain.SenderInfo
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.MessageAction
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.MessageContent
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.options.ReactionView
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.options.RepliedMessagePreview


/** Opacity of the row band behind a fully highlighted message (the bubble gets the full tint). */
private const val ROW_HIGHLIGHT_ALPHA = 0.3f

/** Border of a bubble that mentions me or answers me: visible while scrolling, calmer than the jump highlight. */
private val ABOUT_ME_BORDER_WIDTH = 2.5.dp

@Composable
fun MessageView(
    ownId: String,
    modifier: Modifier = Modifier,
    message: Message,
    useMD: Boolean = false,
    selectedChatId: String,
    sender: SenderInfo? = null,
    minimal: MessageMinimal = MessageMinimal.NONE,
    voters: Map<String, UserIdentity> = emptyMap(),
    replyMessage: Message? = null,
    replyMessageSender: SenderInfo? = null,
    replyMessageOnClick: () -> Unit = {},
    isHighlighted: Boolean = false,
    /** Mentions me or answers one of my messages (group): a permanent thin accent border. */
    isAboutMe: Boolean = false,
    onAction: (MessageAction) -> Unit = {},
    playbackProgress: StateFlow<VoicePlaybackState>? = null,
    /** A received voice message the own user has not heard yet: shows a dot. */
    notHeard: Boolean = false,
)
{
   val spaceAfterMessage = if(minimal == MessageMinimal.FIRST || minimal == MessageMinimal.MIDDLE) 1.dp else 6.dp

    val mymessage = message.myMessage

    // Jump highlight (reply preview, message search): 0 = normal, 1 = fully highlighted. Tints
    // both the bubble and the row behind it. Fade-in is quick so it is noticed right away;
    // fade-out is slower so it eases away instead of disappearing abruptly.
    val highlightFraction by animateFloatAsState(
        targetValue = if (isHighlighted) 1f else 0f,
        animationSpec = tween(durationMillis = if (isHighlighted) 200 else 900)
    )
    val baseBubbleColor = if (mymessage) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val bubbleColor = lerp(baseBubbleColor, MaterialTheme.colorScheme.tertiaryContainer, highlightFraction)
    // Text and icons without their own color (time, read tick, edited icon) follow the bubble,
    // not the screen behind it, so they stay readable on bright bubbles in dark themes.
    val baseBubbleContentColor = if (mymessage) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val bubbleContentColor = lerp(baseBubbleContentColor, MaterialTheme.colorScheme.onTertiaryContainer, highlightFraction)
    val rowHighlightColor = MaterialTheme.colorScheme.tertiary.copy(alpha = ROW_HIGHLIGHT_ALPHA * highlightFraction)

    Column {
        if (replyMessage != null) {

            RepliedMessagePreview(
                message = replyMessage,
                sender = replyMessageSender,
                onClick = replyMessageOnClick,
                modifier = Modifier
                    .padding(
                        start = if (mymessage) 40.dp else 0.dp,
                        end = if (mymessage) 0.dp else 40.dp,
                        top = 0.dp,
                        bottom = 0.dp
                    )
            )

        }

        //Ganze breite
        Row(
            modifier = modifier
                .fillMaxWidth()
                .background(
                    color = rowHighlightColor,
                    shape = RoundedCornerShape(15.dp)
                )
                .padding(
                    start = if (mymessage) 40.dp else 0.dp,
                    end = if (mymessage) 0.dp else 40.dp,
                    top = 0.dp,
                    bottom = if (message.reactions.isEmpty()) spaceAfterMessage else 1.dp //Small space for reactions
                )
                ,
            horizontalArrangement = if (mymessage) Arrangement.End else Arrangement.Start
        ) {

            CompositionLocalProvider(LocalContentColor provides bubbleContentColor) {
                MessageContent(
                    modifier = Modifier

                        //.wrapContentSize()
                        .background(
                            color = bubbleColor,
                            shape = RoundedCornerShape(15.dp)
                        )
                        .then(
                            if (isAboutMe) Modifier.border(
                                width = ABOUT_ME_BORDER_WIDTH,
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(15.dp)
                            ) else Modifier
                        )
                        .padding(6.dp),
                    message = message,
                    useMD = useMD,
                    mymessage = mymessage,
                    selectedChatId = selectedChatId,
                    sender = sender,
                    minimal = minimal,
                    voters = voters,
                    onAction = onAction,
                    playbackProgress = playbackProgress,
                    notHeard = notHeard,
                    ownId = ownId
                )
            }
        }

        ReactionView(
            reactions = message.reactions,
            myMessage = mymessage,
            messageId = message.id ?: "",
            onAction = onAction,
            modifier = Modifier.padding(bottom = spaceAfterMessage)
        )

    }
}









