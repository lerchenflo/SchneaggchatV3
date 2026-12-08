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

/** When [userId] last read (or sent) a message here; system lines don't count, nobody really read them. */
private fun List<Message>.lastReadAt(userId: String): Long =
    filter { it.msgType != MessageType.SYSTEM }
        .flatMap { it.readers }
        .filter { it.readerId == userId }
        .maxOfOrNull { it.getReadDateAsLong() } ?: 0L
