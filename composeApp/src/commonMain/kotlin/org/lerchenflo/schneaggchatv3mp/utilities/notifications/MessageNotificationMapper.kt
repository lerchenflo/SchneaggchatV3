package org.lerchenflo.schneaggchatv3mp.utilities.notifications

import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.audio
import schneaggchatv3mp.composeapp.generated.resources.image
import schneaggchatv3mp.composeapp.generated.resources.new_message_noti_group_title
import schneaggchatv3mp.composeapp.generated.resources.poll
import schneaggchatv3mp.composeapp.generated.resources.you_have_new_messages
import kotlin.math.absoluteValue

/**
 * [senderName]: the name the notification shows for the sender (resolved by the caller, e.g. from
 * the push). [inGroupChat] with the [groupName] when known ("" or null: the sender alone).
 * Keywords: message, notification, title, body, sender, group, banner
 */
suspend fun Message.toNotificationContent(senderName: String, inGroupChat: Boolean, groupName: String? = null): NotificationContent {
    // WhatsApp style: the sender alone, in groups "Sender @ Group"; the message goes into the body
    val title = if (inGroupChat && !groupName.isNullOrEmpty())
        getString(Res.string.new_message_noti_group_title, senderName, groupName)
    else
        senderName
    val body = when (msgType) {
        MessageType.TEXT  -> content.ifBlank { getString(Res.string.you_have_new_messages) }
        MessageType.IMAGE -> getString(Res.string.image)
        MessageType.AUDIO -> getString(Res.string.audio)
        MessageType.POLL  -> getString(Res.string.poll)
        // SYSTEM is unreachable in practice - the socket handler skips showNotification() for SYSTEM
        // messages entirely (see SocketConnectionMessage.kt). Kept exhaustive for the compiler.
        MessageType.SYSTEM, MessageType.UNKNOWN -> getString(Res.string.you_have_new_messages)
    }
    //Keyed by chat, not by message, so multiple messages from the same chat coalesce into one
    //updating MessagingStyle notification instead of stacking a separate one per message.
    val notifId = chatId.hashCode().absoluteValue

    return NotificationContent(
        id = notifId,
        title = title,
        body = body,
        chatId = chatId.ifBlank { null },
        inGroupChat = inGroupChat,
        senderId = senderId?.ifBlank { null },
        senderName = senderName,
        timestampMillis = getSendDateAsLong(),
        groupName = groupName?.ifEmpty { null },
        conversation = true,
        kind = NotificationKind.MESSAGE,
    )
}
