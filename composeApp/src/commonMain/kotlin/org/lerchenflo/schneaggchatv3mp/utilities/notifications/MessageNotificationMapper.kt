package org.lerchenflo.schneaggchatv3mp.utilities.notifications

import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.previewText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.new_message_noti_group_title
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
    // Blank for a text message whose text is not readable here. Only notifications have this
    // fallback, a banner must never be empty.
    val body = previewText().load().ifBlank { getString(Res.string.you_have_new_messages) }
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
