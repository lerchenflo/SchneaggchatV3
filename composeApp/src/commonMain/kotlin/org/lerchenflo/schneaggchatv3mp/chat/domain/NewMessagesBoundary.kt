package org.lerchenflo.schneaggchatv3mp.chat.domain

/**
 * The message the "new messages" divider goes above, null when nothing is unread. The list is one
 * chat's messages, newest first.
 *
 * It is the oldest unread message, or the system lines ("X added Y") right before it: the server
 * marks those as read for every member, so only the dates tell whether they are new. They are when
 * the own user ([ownId]) read nothing after them.
 */
fun List<Message>.firstNewMessage(ownId: String): Message? {
    val oldestUnreadIndex = indexOfLast { !it.myMessage && !it.readByMe }
    if (oldestUnreadIndex < 0) return null

    val lastReadAt = lastReadAt(ownId)
    return drop(oldestUnreadIndex + 1)
        .takeWhile { it.msgType == MessageType.SYSTEM && it.getSendDateAsLong() > lastReadAt }
        .lastOrNull()
        ?: this[oldestUnreadIndex]
}

/**
 * The "new messages" divider of an open chat: above [messageId]. [lastReadAt] is when the own user
 * last read this chat before opening it.
 */
data class NewMessagesBoundary(
    val messageId: String?,
    val sendDate: Long,
    val lastReadAt: Long,
)

/** The divider for a chat that just opened, see [firstNewMessage]; null when nothing is unread. */
fun List<Message>.newMessagesBoundary(ownId: String): NewMessagesBoundary? =
    firstNewMessage(ownId)?.let { message ->
        NewMessagesBoundary(
            messageId = message.id,
            sendDate = message.getSendDateAsLong(),
            lastReadAt = lastReadAt(ownId),
        )
    }

/**
 * Moves the divider above an older message that arrived after the chat opened and that the own
 * user has not seen (sent after [NewMessagesBoundary.lastReadAt]). Android stores only text pushes,
 * so the pictures, voice messages and polls of an unread batch come later, with the sync. Without a
 * known last read (e.g. the history is still syncing) only unread messages count, else the whole
 * synced history would be "new".
 */
fun NewMessagesBoundary.withLateNewMessages(messages: List<Message>): NewMessagesBoundary {
    val oldestLateMessage = messages.lastOrNull { message ->
        !message.myMessage &&
            message.msgType != MessageType.SYSTEM &&
            message.getSendDateAsLong() in (lastReadAt + 1) until sendDate &&
            (lastReadAt > 0L || !message.readByMe)
    } ?: return this
    return copy(messageId = oldestLateMessage.id, sendDate = oldestLateMessage.getSendDateAsLong())
}

/** When [userId] last read (or sent) a message here; system lines don't count, nobody really read them. */
private fun List<Message>.lastReadAt(userId: String): Long =
    filter { it.msgType != MessageType.SYSTEM }
        .flatMap { it.readers }
        .filter { it.readerId == userId }
        .maxOfOrNull { it.getReadDateAsLong() } ?: 0L
