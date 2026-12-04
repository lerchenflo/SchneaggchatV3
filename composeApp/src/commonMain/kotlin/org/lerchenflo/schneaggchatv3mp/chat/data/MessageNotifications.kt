package org.lerchenflo.schneaggchatv3mp.chat.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.OpenChatTracker
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.chat.data.local.GroupLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.datasource.network.socket.logSocketError
import org.lerchenflo.schneaggchatv3mp.datasource.network.socket.notificationNameOf
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.DecodedNotification
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.NotificationContent
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.NotificationManager
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.messageFallbackContent
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.reactionNotificationContent
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.toNotificationContent

/*
 * Banners for messages and reactions, from the socket and from Android pushes: every message banner
 * is decided here. Plain functions, called after [MessageHandler] stored the message.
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
    // Outside the try, so the plain fallback below still has the names if they were resolved
    var senderName = ""
    var groupName = ""
    try {
        // Resolve sender name and, for group messages, the group name shown alongside it
        val group = if (message.groupMessage) groupLocalDataSource.getGroupById(message.receiverId) else null
        groupName = group?.name.orEmpty()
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
                } catch (e: Throwable) {
                    logSocketError("Delayed notification for message ${message.id} failed, showing a plain one", e)
                    showFallbackMessageNotification(message, shownSenderName, groupName)
                }
            }
        } else {
            NotificationManager.showNotification(message, shownSenderName, fallbackGroupName = group?.name)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        logSocketError("Notification for message ${message.id} failed, showing a plain one", e)
        showFallbackMessageNotification(message, senderName, groupName)
    }
}

/**
 * Shows a notification for every reaction someone else added to one of our own messages,
 * found by comparing the stored message ([before]) with the update ([after]). Like messages,
 * it stays silent while that chat is on screen. Never throws (except cancellation): a failed
 * banner is replaced by a plain one.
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
        // Outside the try, so the plain fallback below still has the name if it was resolved
        var reactorName = ""
        try {
            reactorName = notificationNameOf(reaction.userId)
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
                    } catch (e: Throwable) {
                        logSocketError("Delayed reaction notification for message $msgId failed, showing a plain one", e)
                        showFallbackReactionNotification(msgId, after, reaction.userId, reactorName, reaction.content)
                    }
                }
            } else {
                NotificationManager.showNotification(content)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logSocketError("Reaction notification for message $msgId failed, showing a plain one", e)
            showFallbackReactionNotification(msgId, after, reaction.userId, reactorName, reaction.content)
        }
    }
}

/**
 * Banner for a pushed message or reaction (Android). Stores the push through [MessageHandler.applyPush]
 * first, like the socket path, then shows the banner unless the message was stored already (the
 * socket or a sync was first and showed it) or its chat is still on screen after the confirm delay.
 * Returns once the banner is posted or skipped: the push service holds the process until then.
 * [markHandled] runs once the banner is posted or deliberately skipped, so a failure after that adds
 * no second, fallback banner. Throws when it fails before; the push service then shows the fallback.
 */
suspend fun showPushMessageNotification(
    push: DecodedNotification.Message,
    messageHandler: MessageHandler,
    markHandled: () -> Unit,
) {
    // Without a session nothing is stored; the banner still shows, without the text
    val stored = if (SessionCache.isLoggedIn()) messageHandler.applyPush(push) else null
    // Not for reactions: their msgId is the existing message they react to
    if (!push.reaction && stored?.alreadyStored == true) {
        markHandled()
        logPushInfo("Push for message ${push.msgId} skipped, the message is already stored (socket or sync was first)")
        return
    }

    val content = if (push.reaction) {
        reactionNotificationContent(
            msgId = push.msgId,
            reactorId = push.senderId,
            reactorName = push.senderName,
            emoji = push.content,
            messageType = push.messageType,
            groupMessage = push.groupMessage,
            groupId = push.groupId,
        )
    } else {
        pushMessageContent(push, text = stored?.text)
    }
    if (content == null) {
        markHandled()
        logPushInfo("Push for message ${push.msgId} has nothing to show (a system message)")
        return
    }

    // Silent only when the chat is on screen and still is after the confirm delay - not while the
    // user is leaving the app
    val chatId = push.chatTargetId
    if (chatId != null && OpenChatTracker.isSeenAfterConfirmDelay(chatId = chatId, isGroup = push.groupMessage)) {
        markHandled()
        logPushInfo("Push for an open chat, no notification")
        return
    }

    // Handled only once posted: a failure inside the call still gets the fallback, which has the
    // same id and replaces whatever was posted
    NotificationManager.showNotification(content)
    markHandled()
}

/** The banner of a pushed message, null for a system message. A null [text] shows the generic body. */
private suspend fun pushMessageContent(push: DecodedNotification.Message, text: String?): NotificationContent? {
    // Server-authored SYSTEM messages never push - kept honest in case that ever changes
    if (push.messageType == MessageType.SYSTEM) return null

    return Message(
        msgType = push.messageType,
        // Blank TEXT shows "You have new messages", the other types show their type word
        content = text.orEmpty(),
        senderId = push.senderId,
        // A group chat is identified by groupId, not the push's receiverId (the recipient user)
        receiverId = if (push.groupMessage) push.groupId else push.receiverId,
        groupMessage = push.groupMessage,
        myMessage = false,
        readByMe = false,
        readers = emptyList(),
        id = push.msgId,
        sendDate = push.sendDate.takeIf { it > 0 }?.toString() ?: "",
    ).toNotificationContent(senderName = push.senderName, fallbackGroupName = push.groupName.ifEmpty { null })
}

/** Plain last-resort banner for a socket message whose normal banner failed. Never throws (except cancellation). */
private suspend fun showFallbackMessageNotification(message: Message, senderName: String, groupName: String) =
    showFallbackNotification(what = "message ${message.id}") {
        messageFallbackContent(
            msgId = message.id.orEmpty(),
            chatId = (if (message.groupMessage) message.receiverId else message.senderId).ifBlank { null },
            groupMessage = message.groupMessage,
            senderName = senderName,
            groupName = groupName,
            messageType = message.msgType,
            text = message.content,
            reaction = false,
        )
    }

/** Plain last-resort banner for a socket reaction whose normal banner failed. Never throws (except cancellation). */
private suspend fun showFallbackReactionNotification(
    msgId: String,
    message: Message,
    reactorId: String,
    reactorName: String,
    emoji: String,
) = showFallbackNotification(what = "reaction on message $msgId") {
    messageFallbackContent(
        msgId = msgId,
        // Like the normal reaction banner: the group, or the 1:1 chat with the reactor
        chatId = (if (message.groupMessage) message.receiverId else reactorId).ifBlank { null },
        groupMessage = message.groupMessage,
        senderName = reactorName,
        groupName = "",
        messageType = message.msgType,
        text = emoji,
        reaction = true,
    )
}

private suspend fun showFallbackNotification(what: String, content: suspend () -> NotificationContent) {
    try {
        NotificationManager.showNotification(content())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        logSocketError("Fallback notification for $what failed, nothing could be shown", e)
    }
}

/** Push decisions go to the app log, so a missing banner can be traced. Never throws. */
private suspend fun logPushInfo(message: String) {
    runCatching { KoinPlatform.getKoin().get<Logger>().logInfo("[Push] $message") }
}
