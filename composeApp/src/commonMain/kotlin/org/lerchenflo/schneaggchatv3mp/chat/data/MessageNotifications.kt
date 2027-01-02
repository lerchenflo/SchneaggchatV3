package org.lerchenflo.schneaggchatv3mp.chat.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.OpenChatTracker
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.chat.data.local.ChatLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.domain.Chat
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.previewText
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
 * Banner for a new message of someone else: the server sends an own message to the own devices too,
 * so the others show it, but nobody needs a banner for it. Never throws (except cancellation): a failure here must not skip the ack, or the server
 * pushes the message and the push path drops it as already stored - nothing would show. A chat the
 * own user muted gets no banner; the server skips its push too.
 */
suspend fun showMessageNotification(
    message: Message,
    chatLocalDataSource: ChatLocalDataSource,
    applicationScope: ApplicationScope,
) {
    if (message.myMessage) return

    // Outside the try, so the plain fallback below still has the names if they were resolved
    var senderName = ""
    var inGroupChat = false
    var groupName = ""
    try {
        val chat = chatLocalDataSource.getChatById(message.chatId)
        if (chat?.muted == true) return
        inGroupChat = chat?.type == ChatType.GROUP
        groupName = chat.groupNameOrEmpty()
        senderName = message.senderId?.let { notificationNameOf(it) }.orEmpty()
        val shownSenderName = senderName
        val shownInGroupChat = inGroupChat
        val shownGroupName = groupName

        // The same id ChatScreen registers with OpenChatTracker (and Message.toNotificationContent() uses)
        val chatId = message.chatId
        if (OpenChatTracker.isSeen(chatId = chatId)) {
            // Chat is on screen - but the user may be mid-way leaving the app. Only stay
            // silent if it is still on screen after the confirm delay. Own scope, so the ack
            // and the media fetch are not held up by the wait.
            applicationScope.launch {
                try {
                    if (!OpenChatTracker.isSeenAfterConfirmDelay(chatId = chatId)) {
                        NotificationManager.showNotification(message, shownSenderName, shownInGroupChat, shownGroupName)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    logSocketError("Delayed notification for message ${message.id} failed, showing a plain one", e)
                    showFallbackMessageNotification(message, shownSenderName, shownInGroupChat, shownGroupName)
                }
            }
        } else {
            NotificationManager.showNotification(message, shownSenderName, shownInGroupChat, shownGroupName)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        logSocketError("Notification for message ${message.id} failed, showing a plain one", e)
        showFallbackMessageNotification(message, senderName, inGroupChat, groupName)
    }
}

/** The name a banner shows next to the sender: the group's, "" for a DIRECT or unknown chat. */
private fun Chat?.groupNameOrEmpty(): String = if (this?.type == ChatType.GROUP) name else ""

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
    chatLocalDataSource: ChatLocalDataSource,
    applicationScope: ApplicationScope,
) {
    if (after.senderId != ownId) return

    val previous = before.reactions.map { it.userId to it.content }.toSet()
    val added = after.reactions.filter { it.userId != ownId && (it.userId to it.content) !in previous }
    if (added.isEmpty()) return

    // A failed read shows the banners anyway, only a muted chat stays silent
    val chat = try {
        chatLocalDataSource.getChatById(after.chatId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        logSocketError("Reading the chat of reacted message $msgId failed, showing the banner", e)
        null
    }
    if (chat?.muted == true) return
    val inGroupChat = chat?.type == ChatType.GROUP

    added.forEach { reaction ->
        // Outside the try, so the plain fallback below still has the name if it was resolved
        var reactorName = ""
        try {
            reactorName = notificationNameOf(reaction.userId)
            val content = reactionNotificationContent(
                msgId = msgId,
                chatId = after.chatId,
                inGroupChat = inGroupChat,
                reactorId = reaction.userId,
                reactorName = reactorName,
                emoji = reaction.content,
                messageType = after.msgType,
            )
            val chatId = content.chatId
            if (chatId != null && OpenChatTracker.isSeen(chatId = chatId)) {
                applicationScope.launch {
                    try {
                        if (!OpenChatTracker.isSeenAfterConfirmDelay(chatId = chatId)) {
                            NotificationManager.showNotification(content)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        logSocketError("Delayed reaction notification for message $msgId failed, showing a plain one", e)
                        showFallbackReactionNotification(msgId, after, inGroupChat, reactorName, reaction.content)
                    }
                }
            } else {
                NotificationManager.showNotification(content)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logSocketError("Reaction notification for message $msgId failed, showing a plain one", e)
            showFallbackReactionNotification(msgId, after, inGroupChat, reactorName, reaction.content)
        }
    }
}

/**
 * Banner for a pushed message or reaction (Android). Stores the push through [MessageHandler.applyPush]
 * first, like the socket path, then shows the banner unless the message was stored already (the
 * socket or a sync was first and showed it), its chat is muted (the server skips the push
 * too, this covers a mute that crossed it), the own user sent it, or its chat is still on screen after
 * the confirm delay. Returns once the banner is posted or skipped: the push service holds the process until then.
 * [markHandled] runs once the banner is posted or deliberately skipped, so a failure after that adds
 * no second, fallback banner. Throws when it fails before; the push service then shows the fallback.
 */
suspend fun showPushMessageNotification(
    push: DecodedNotification.Message,
    messageHandler: MessageHandler,
    chatLocalDataSource: ChatLocalDataSource,
    markHandled: () -> Unit,
) {
    // The server pushes to everyone but the sender: an own message only arrives here when the server
    // still has this phone registered for another account. The sync brings the message itself.
    val ownId = SessionCache.requireLoggedIn()?.userId
    if (push.senderId == ownId) {
        markHandled()
        logPushInfo("Push for message ${push.msgId} skipped, it is an own message (phone still registered for another account?)")
        return
    }

    // Without a session nothing is stored; the banner still shows, without the text
    val stored = if (ownId != null) messageHandler.applyPush(push) else null
    // Not for reactions: their msgId is the existing message they react to
    if (!push.reaction && stored?.alreadyStored == true) {
        markHandled()
        logPushInfo("Push for message ${push.msgId} skipped, the message is already stored (socket or sync was first)")
        return
    }

    if (isMutedChat(push.chatId, chatLocalDataSource)) {
        markHandled()
        logPushInfo("Push for message ${push.msgId} skipped, its chat is muted")
        return
    }

    val content = if (push.reaction) {
        reactionNotificationContent(
            msgId = push.msgId,
            chatId = push.chatId,
            inGroupChat = push.inGroupChat,
            reactorId = push.senderId,
            reactorName = push.senderName,
            emoji = push.content,
            messageType = push.messageType,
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
    val chatId = push.chatId
    if (chatId != null && OpenChatTracker.isSeenAfterConfirmDelay(chatId = chatId)) {
        markHandled()
        logPushInfo("Push for an open chat, no notification")
        return
    }

    // Handled only once posted: a failure inside the call still gets the fallback, which has the
    // same id and replaces whatever was posted
    NotificationManager.showNotification(content)
    markHandled()
}

/** True only when the stored chat is muted; a failed read counts as not muted, so the banner shows. */
private suspend fun isMutedChat(chatId: String?, chatLocalDataSource: ChatLocalDataSource): Boolean {
    if (chatId == null) return false
    return try {
        chatLocalDataSource.getChatById(chatId)?.muted == true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        logPushInfo("Reading chat $chatId for the mute check failed, showing the banner: ${e.message}")
        false
    }
}

/**
 * The banner of a pushed message, null for a system message. A null [text] shows the generic body, a
 * view-once message only its type.
 * Keywords: push, message, notification, banner, body, view once
 */
private suspend fun pushMessageContent(push: DecodedNotification.Message, text: String?): NotificationContent? {
    // Server-authored SYSTEM messages never push - kept honest in case that ever changes
    if (push.messageType == MessageType.SYSTEM) return null

    return Message(
        msgType = push.messageType,
        // Blank TEXT shows "You have new messages", the other types show their type word
        content = text.orEmpty(),
        senderId = push.senderId,
        // "" without a chat id: the banner then has no chat to open, it still shows
        chatId = push.chatId.orEmpty(),
        myMessage = false,
        readByMe = false,
        readers = emptyList(),
        id = push.msgId,
        sendDate = push.sendDate.takeIf { it > 0 }?.toString() ?: "",
        viewOnce = push.viewOnce,
    ).toNotificationContent(senderName = push.senderName, inGroupChat = push.inGroupChat, groupName = push.chatName)
}

/** Plain last-resort banner for a socket message whose normal banner failed. Never throws (except cancellation). */
private suspend fun showFallbackMessageNotification(message: Message, senderName: String, inGroupChat: Boolean, groupName: String) =
    showFallbackNotification(what = "message ${message.id}") {
        messageFallbackContent(
            msgId = message.id.orEmpty(),
            chatId = message.chatId.ifBlank { null },
            inGroupChat = inGroupChat,
            senderName = senderName,
            groupName = groupName,
            text = runCatching { message.previewText().load() }.getOrDefault(""),
            reaction = false,
        )
    }

/** Plain last-resort banner for a socket reaction whose normal banner failed. Never throws (except cancellation). */
private suspend fun showFallbackReactionNotification(
    msgId: String,
    message: Message,
    inGroupChat: Boolean,
    reactorName: String,
    emoji: String,
) = showFallbackNotification(what = "reaction on message $msgId") {
    messageFallbackContent(
        msgId = msgId,
        chatId = message.chatId.ifBlank { null },
        inGroupChat = inGroupChat,
        senderName = reactorName,
        groupName = "",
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
