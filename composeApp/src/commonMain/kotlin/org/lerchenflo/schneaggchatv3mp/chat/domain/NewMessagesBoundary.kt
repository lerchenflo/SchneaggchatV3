package org.lerchenflo.schneaggchatv3mp.chat.domain

// Only send times are compared here, never read times: a read time comes from the reader's clock
// (the `setread` timestamp, accepted within a minute of the server's) and the server marks every
// message unread at that moment, so a message read live can carry a read time before its own send
// time. The list order tells what was read instead: one read covers every older message.

/**
 * The "new messages" divider of an open chat: above [messageId]. [lastSeenSendDate] is the send
 * time of the newest message the own user had seen when the chat opened (0 when none is loaded).
 */
data class NewMessagesBoundary(
    val messageId: String?,
    val sendDate: Long,
    val lastSeenSendDate: Long,
)

/**
 * The divider for a chat that just opened; null when nothing is unread. The list is one chat's
 * messages, newest first.
 *
 * It goes above the oldest unread message, or above the system lines ("X added Y") right before
 * it: the server marks those as read for every member, but they came after the last seen message.
 */
fun List<Message>.newMessagesBoundary(): NewMessagesBoundary? {
    val oldestUnreadIndex = indexOfLast { !it.myMessage && !it.readByMe }
    if (oldestUnreadIndex < 0) return null

    val olderMessages = drop(oldestUnreadIndex + 1)
    val firstNew = olderMessages.takeWhile { it.msgType == MessageType.SYSTEM }.lastOrNull()
        ?: this[oldestUnreadIndex]
    val lastSeen = olderMessages.firstOrNull { it.msgType != MessageType.SYSTEM }
    return NewMessagesBoundary(
        messageId = firstNew.id,
        sendDate = firstNew.getSendDateAsLong(),
        lastSeenSendDate = lastSeen?.getSendDateAsLong() ?: 0L,
    )
}

/**
 * Moves the divider above an older message that arrived after the chat opened and that the own
 * user has not seen (sent after [NewMessagesBoundary.lastSeenSendDate]). Android stores only text
 * pushes, so the pictures, voice messages and polls of an unread batch come later, with the sync.
 * Without a known last seen message (e.g. the history is still syncing) only unread messages count,
 * else the whole synced history would be "new".
 */
fun NewMessagesBoundary.withLateNewMessages(messages: List<Message>): NewMessagesBoundary {
    val oldestLateMessage = messages.lastOrNull { message ->
        !message.myMessage &&
            message.msgType != MessageType.SYSTEM &&
            message.getSendDateAsLong() in (lastSeenSendDate + 1) until sendDate &&
            (lastSeenSendDate > 0L || !message.readByMe)
    } ?: return this
    return copy(messageId = oldestLateMessage.id, sendDate = oldestLateMessage.getSendDateAsLong())
}
