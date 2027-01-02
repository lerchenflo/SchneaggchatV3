package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.stevdza_san.swipeable.Swipeable
import com.stevdza_san.swipeable.domain.ActionCustomization
import com.stevdza_san.swipeable.domain.SwipeAction
import com.stevdza_san.swipeable.domain.SwipeBackground
import com.stevdza_san.swipeable.domain.SwipeBehavior
import com.stevdza_san.swipeable.domain.SwipeDirection
import io.github.lerchenflo.voicemessages.VoicePlaybackState
import kotlinx.coroutines.flow.StateFlow
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageMinimal
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageReader
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.Reaction
import org.lerchenflo.schneaggchatv3mp.chat.domain.SenderInfo
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.MessageAction
import org.lerchenflo.schneaggchatv3mp.sharedUi.onRightClick

@Composable
fun MessageViewWithActions(
    ownId: String,
    useMD: Boolean = false,
    selectedChatId: String = "",
    message: Message,
    sender: SenderInfo? = null,
    minimal: MessageMinimal = MessageMinimal.NONE,
    voters: Map<String, UserIdentity> = emptyMap(),
    replyMessage: Message? = null,
    replyMessageSender: SenderInfo? = null,
    replyMessageOnClick: () -> Unit = {},
    isHighlighted: Boolean = false,
    isAboutMe: Boolean = false,
    onReplyCall: () -> Unit = {},
    onLongPress: () -> Unit = {},
    onAction: (MessageAction) -> Unit = {},
    /** Reaction toggled by a double tap - the first quick reaction, null when the list is empty. */
    doubleTapReaction: String? = null,
    playbackProgress: StateFlow<VoicePlaybackState>? = null,
    /** A received voice message the own user has not heard yet: shows a dot. */
    notHeard: Boolean = false,
    modifier: Modifier = Modifier
        .fillMaxWidth()
){
    // pointerInput(Unit) keeps its gesture loop alive across recompositions, so it has to read the
    // latest values - e.g. the quick reactions can change while the chat is open (synced from another device)
    val currentMessage by rememberUpdatedState(message)
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val currentOnAction by rememberUpdatedState(onAction)
    val currentDoubleTapReaction by rememberUpdatedState(doubleTapReaction)

    //Swipe right to reply, same library usage as LocationAttributeView on the map
    Swipeable(
        modifier = modifier
            .fillMaxWidth(),
        behavior = SwipeBehavior.DISMISS,
        direction = SwipeDirection.LEFT,
        leftDismissAction = SwipeAction(
            customization = ActionCustomization(
                icon = Icons.AutoMirrored.Filled.Reply,
                iconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            onAction = onReplyCall
        ),
        leftBackground = SwipeBackground.solid(MaterialTheme.colorScheme.background)
    ){
        Surface(
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .onRightClick(onLongPress)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val viewConfig = this@pointerInput.viewConfiguration

                        awaitFirstDown(requireUnconsumed = false)

                        // The right mouse button has its own handler (onRightClick)
                        if (currentEvent.buttons.isSecondaryPressed) return@awaitEachGesture

                        // ── Long press detection ───────────────────────────────────────
                        var gestureCancelled = false

                        val firstUp = withTimeoutOrNull(viewConfig.longPressTimeoutMillis) {
                            val up = waitForUpOrCancellation()
                            if (up == null) gestureCancelled = true  // stolen by another composable
                            up
                        }

                        when {
                            // Another composable consumed the event — bail out silently
                            gestureCancelled -> return@awaitEachGesture

                            // withTimeoutOrNull timed out → genuine long press
                            firstUp == null -> {
                                currentOnLongPress()
                                consumeUntilAllUp()
                                return@awaitEachGesture
                            }
                        }

                        // ── Double-tap detection ───────────────────────────────────────
                        // No quick reactions → no double tap reaction
                        val reaction = currentDoubleTapReaction ?: return@awaitEachGesture

                        val secondDown = withTimeoutOrNull(viewConfig.doubleTapTimeoutMillis) {
                            awaitFirstDown(requireUnconsumed = false)
                        }

                        if (secondDown != null) {
                            secondDown.consume()
                            waitForUpOrCancellation()
                            currentOnAction(MessageAction.ToggleReaction(currentMessage.id ?: "", reaction))
                        } else {
                            // single tap — handle if needed
                        }
                    }
                }
        ) {
            MessageView(
                message = message,
                useMD = useMD,
                selectedChatId = selectedChatId,
                sender = sender,
                minimal = minimal,
                voters = voters,
                replyMessage = replyMessage,
                replyMessageSender = replyMessageSender,
                replyMessageOnClick = replyMessageOnClick,
                isHighlighted = isHighlighted,
                isAboutMe = isAboutMe,
                onAction = onAction,
                playbackProgress = playbackProgress,
                notHeard = notHeard,
                ownId = ownId
            )
        }
    }
}

/**
 * Swallows the rest of a gesture before the content of the message sees it, so letting go after a
 * long press doesn't count as a tap there (a link or mention would open, a poll option be picked).
 */
private suspend fun AwaitPointerEventScope.consumeUntilAllUp() {
    do {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        event.changes.forEach { it.consume() }
    } while (event.changes.any { it.pressed })
}


@Preview(
    showBackground = true,
    showSystemUi = true,
    heightDp = 2000
)
@Composable
private fun MessageViewWithActions_Text_Reactions_Preview() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Short message with multiple same reactions from different users
        MessageViewWithActions(
            ownId = "user1",
            useMD = false,
            selectedChatId = "user2",
            message = Message(
                id = "msg1",
                msgType = MessageType.TEXT,
                content = "Great idea!",
                senderId = "user2",
                chatId = "chat1",
                sendDate = "1704067200000",
                myMessage = false,
                readByMe = true,
                readers = listOf(
                    MessageReader(
                        messageId = "msg1",
                        readerId = "user1",
                        readDate = "1704067205000"
                    )
                ),
                reactions = listOf(
                    Reaction(userId = "user1", content = "👍"),
                    Reaction(userId = "user3", content = "👍"),
                    Reaction(userId = "user4", content = "👍"),
                    Reaction(userId = "user5", content = "👍"),
                    Reaction(userId = "user6", content = "👍")
                )
            ),
            sender = SenderInfo("Alice", 0xFF4CAF50.toInt()),
            onAction = {},
            onLongPress = {},
            onReplyCall = {},
            replyMessageOnClick = {}
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Long message with multiple same reactions from different users
        MessageViewWithActions(
            ownId = "user1",
            useMD = false,
            selectedChatId = "user2",
            message = Message(
                id = "msg2",
                msgType = MessageType.TEXT,
                content = "Hey everyone! I just wanted to share this amazing news with all of you. After months of hard work and dedication, I finally completed my project and it's been approved by the team. This is a huge milestone for me and I couldn't have done it without your support and encouragement throughout this journey.",
                senderId = "user3",
                chatId = "chat1",
                sendDate = "1704067260000",
                myMessage = false,
                readByMe = true,
                readers = listOf(
                    MessageReader(
                        messageId = "msg2",
                        readerId = "user1",
                        readDate = "1704067265000"
                    )
                ),
                reactions = listOf(
                    Reaction(userId = "user1", content = "❤️"),
                    Reaction(userId = "user2", content = "❤️"),
                    Reaction(userId = "user4", content = "❤️"),
                    Reaction(userId = "user5", content = "❤️"),
                    Reaction(userId = "user6", content = "❤️"),
                    Reaction(userId = "user7", content = "❤️")
                )
            ),
            sender = SenderInfo("Bob", 0xFFFF9800.toInt()),
            onAction = {},
            onLongPress = {},
            onReplyCall = {},
            replyMessageOnClick = {}
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Short message with 10 different reactions
        MessageViewWithActions(
            ownId = "user1",
            useMD = false,
            selectedChatId = "user2",
            message = Message(
                id = "msg3",
                msgType = MessageType.TEXT,
                content = "Wow!",
                senderId = "user4",
                chatId = "chat1",
                sendDate = "1704067320000",
                myMessage = false,
                readByMe = true,
                readers = listOf(
                    MessageReader(
                        messageId = "msg3",
                        readerId = "user1",
                        readDate = "1704067325000"
                    )
                ),
                reactions = listOf(
                    Reaction(userId = "user1", content = "👍"),
                    Reaction(userId = "user2", content = "❤️"),
                    Reaction(userId = "user3", content = "😂"),
                    Reaction(userId = "user5", content = "😮"),
                    Reaction(userId = "user6", content = "😢"),
                    Reaction(userId = "user7", content = "😡"),
                    Reaction(userId = "user8", content = "👏"),
                    Reaction(userId = "user9", content = "🎉"),
                    Reaction(userId = "user10", content = "🔥"),
                    Reaction(userId = "user11", content = "💯")
                )
            ),
            sender = SenderInfo("Charlie", 0xFF9C27B0.toInt()),
            onAction = {},
            onLongPress = {},
            onReplyCall = {},
            replyMessageOnClick = {}
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Long message with 10 different reactions
        MessageViewWithActions(
            ownId = "user1",
            useMD = false,
            selectedChatId = "user2",
            message = Message(
                id = "msg4",
                msgType = MessageType.TEXT,
                content = "I just wanted to take a moment to express my gratitude for this incredible community. Over the past year, we've grown together, faced challenges, celebrated victories, and supported each other through thick and thin. Every conversation, every shared experience, and every moment of connection has made this place special. Thank you all for being part of this journey and for making this community what it is today. Here's to many more years of growth, friendship, and shared success!",
                senderId = "user5",
                chatId = "chat1",
                sendDate = "1704067380000",
                myMessage = false,
                readByMe = true,
                readers = listOf(
                    MessageReader(
                        messageId = "msg4",
                        readerId = "user1",
                        readDate = "1704067385000"
                    )
                ),
                reactions = listOf(
                    Reaction(userId = "user1", content = "👍"),
                    Reaction(userId = "user2", content = "❤️"),
                    Reaction(userId = "user3", content = "😂"),
                    Reaction(userId = "user4", content = "😮"),
                    Reaction(userId = "user6", content = "😢"),
                    Reaction(userId = "user7", content = "😡"),
                    Reaction(userId = "user8", content = "👏"),
                    Reaction(userId = "user9", content = "🎉"),
                    Reaction(userId = "user10", content = "🔥"),
                    Reaction(userId = "user11", content = "💯")
                )
            ),
            sender = SenderInfo("David", 0xFF607D8B.toInt()),
            onAction = {},
            onLongPress = {},
            onReplyCall = {},
            replyMessageOnClick = {}
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Own message with mixed reactions
        MessageViewWithActions(
            ownId = "user1",
            useMD = false,
            selectedChatId = "user2",
            message = Message(
                id = "msg5",
                msgType = MessageType.TEXT,
                content = "Just finished the presentation!",
                senderId = "user1",
                chatId = "chat1",
                sendDate = "1704067440000",
                myMessage = true,
                readByMe = true,
                readers = emptyList(),
                reactions = listOf(
                    Reaction(userId = "user2", content = "👍"),
                    Reaction(userId = "user3", content = "👍"),
                    Reaction(userId = "user4", content = "🎉"),
                    Reaction(userId = "user5", content = "🎉"),
                    Reaction(userId = "user6", content = "�"),
                    Reaction(userId = "user7", content = "�")
                )
            ),
            sender = SenderInfo("Me", 0xFF2196F3.toInt()),
            onAction = {},
            onLongPress = {},
            onReplyCall = {},
            replyMessageOnClick = {}
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Short message with mixed duplicate reactions
        MessageViewWithActions(
            ownId = "user1",
            useMD = false,
            selectedChatId = "user2",
            message = Message(
                id = "msg6",
                msgType = MessageType.TEXT,
                content = "Meeting at 3pm",
                senderId = "user6",
                chatId = "chat1",
                sendDate = "1704067500000",
                myMessage = false,
                readByMe = true,
                readers = listOf(
                    MessageReader(
                        messageId = "msg6",
                        readerId = "user1",
                        readDate = "1704067505000"
                    )
                ),
                reactions = listOf(
                    Reaction(userId = "user1", content = "👍"),
                    Reaction(userId = "user2", content = "👍"),
                    Reaction(userId = "user3", content = "👍"),
                    Reaction(userId = "user4", content = "👍"),
                    Reaction(userId = "user5", content = "❤️"),
                    Reaction(userId = "user7", content = "❤️"),
                    Reaction(userId = "user8", content = "❤️"),
                    Reaction(userId = "user9", content = "😂"),
                    Reaction(userId = "user10", content = "😂")
                )
            ),
            sender = SenderInfo("Eve", 0xFFE91E63.toInt()),
            onAction = {},
            onLongPress = {},
            onReplyCall = {},
            replyMessageOnClick = {}
        )
    }
}