package org.lerchenflo.schneaggchatv3mp.chat.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.OpenChatTracker
import org.lerchenflo.schneaggchatv3mp.chat.data.local.GroupLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.datasource.network.socket.logSocketError
import org.lerchenflo.schneaggchatv3mp.datasource.network.socket.notificationNameOf
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.NOTIFICATION_FALLBACK_TITLE
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.NotificationContent
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.NotificationKind
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.NotificationManager
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.reactionNotificationContent
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.you_have_new_messages
import kotlin.math.absoluteValue

/*
 * Banners for messages and reactions that arrive on the socket. Plain functions: the socket
 * entry calls them after the message is stored.
 */

/**
 * Banner for a new message. Never throws (except cancellation): a failure here must not skip the ack, or the server
 * pushes the message and the push path drops it as already stored - nothing would show.
 */
suspend fun showMessageNotification(
    message: Message,
    groupLocalDataSource: GroupLocalDataSource,
    applicationScope: ApplicationScope,
) {
    // Outside the try, so the plain fallback below still has the name if it was resolved
    var senderName = ""
    try {
        // Resolve sender name and, for group messages, the group name shown alongside it
        val group = if (message.groupMessage) groupLocalDataSource.getGroupById(message.receiverId) else null
        senderName = notificationNameOf(message.senderId)
        val shownSenderName = senderName

        // Group messages live under the receiver (the group), single messages under the
        // sender - the same id ChatScreen registers with OpenChatTracker (and that
        // Message.toNotificationContent() uses).
        val chatId = if (message.groupMessage) message.receiverId else message.senderId
        if (OpenChatTracker.isSeen(chatId = chatId, isGroup = message.groupMessage)) {
            // Chat is on screen - but the user may be mid-way leaving the app. Only stay
            // silent if it is still on screen after the confirm delay. Own scope, so the ack
            // and the media fetch are not held up by the wait.
            applicationScope.launch {
                try {
                    if (!OpenChatTracker.isSeenAfterConfirmDelay(chatId = chatId, isGroup = message.groupMessage)) {
                        NotificationManager.showNotification(message, shownSenderName, fallbackGroupName = group?.name)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    logSocketError("Delayed notification for message ${message.id} failed, showing a plain one", e)
                    showFallbackMessageNotification(message, shownSenderName)
                }
            }
        } else {
            NotificationManager.showNotification(message, shownSenderName, fallbackGroupName = group?.name)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logSocketError("Notification for message ${message.id} failed, showing a plain one", e)
        showFallbackMessageNotification(message, senderName)
    }
}

/**
 * Shows a notification for every reaction someone else added to one of our own messages,
 * found by comparing the stored message ([before]) with the update ([after]). Like messages,
 * it stays silent while that chat is on screen.
 */
suspend fun notifyNewReactions(
    ownId: String,
    msgId: String,
    before: Message,
    after: Message,
    applicationScope: ApplicationScope,
) {
    if (after.senderId != ownId) return

    val previous = before.reactions.map { it.userId to it.content }.toSet()
    val added = after.reactions.filter { it.userId != ownId && (it.userId to it.content) !in previous }
    if (added.isEmpty()) return

    added.forEach { reaction ->
        try {
            val reactorName = notificationNameOf(reaction.userId)
            val content = reactionNotificationContent(
                msgId = msgId,
                reactorId = reaction.userId,
                reactorName = reactorName,
                emoji = reaction.content,
                messageType = after.msgType,
                groupMessage = after.groupMessage,
                groupId = if (after.groupMessage) after.receiverId else "",
            )
            val chatId = content.chatId
            if (chatId != null && OpenChatTracker.isSeen(chatId = chatId, isGroup = after.groupMessage)) {
                applicationScope.launch {
                    try {
                        if (!OpenChatTracker.isSeenAfterConfirmDelay(chatId = chatId, isGroup = after.groupMessage)) {
                            NotificationManager.showNotification(content)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        logSocketError("Delayed reaction notification for message $msgId failed", e)
                    }
                }
            } else {
                NotificationManager.showNotification(content)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logSocketError("Reaction notification for message $msgId failed", e)
        }
    }
}

/** Plain last-resort notification for a socket message whose normal notification failed. Never throws. */
private suspend fun showFallbackMessageNotification(message: Message, senderName: String) {
    try {
        val chatId = if (message.groupMessage) message.receiverId else message.senderId
        val body = message.content.takeIf { message.msgType == MessageType.TEXT && it.isNotBlank() }
            ?: runCatching { getString(Res.string.you_have_new_messages) }.getOrDefault("")
        NotificationManager.showNotification(
            NotificationContent(
                id = chatId.hashCode().absoluteValue,
                title = senderName.ifBlank { NOTIFICATION_FALLBACK_TITLE },
                body = body,
                chatId = chatId.ifBlank { null },
                groupChat = message.groupMessage,
                kind = NotificationKind.MESSAGE,
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logSocketError("Fallback notification for message ${message.id} failed", e)
    }
}
