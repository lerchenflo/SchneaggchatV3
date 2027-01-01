package org.lerchenflo.schneaggchatv3mp.chat.domain

import androidx.compose.runtime.Immutable

/** One user who read a [Message], part of [Message.readers]. */
@Immutable
data class MessageReader(
    val readerEntryId: Long = 0L,
    val messageId: String,
    val readerId: String,
    val readDate: String = "",
    /** When this user opened a [Message.viewOnce] message (epoch millis), null = not opened. */
    val openedAt: Long? = null,
) {
    fun getReadDateAsLong(): Long = readDate.toLongOrNull() ?: 0L
}
