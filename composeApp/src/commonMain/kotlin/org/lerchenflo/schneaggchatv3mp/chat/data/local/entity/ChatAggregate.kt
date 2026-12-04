package org.lerchenflo.schneaggchatv3mp.chat.data.local.entity

/** Per-chat message counters, aggregated in SQL instead of by loading every message into memory. */
data class ChatAggregate(
    val chatId: String,
    val unreadCount: Int,
    val unsentCount: Int,
)
