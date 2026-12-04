package org.lerchenflo.schneaggchatv3mp.chat.domain

data class ChatMember(
    val localPk: Long = 0L,
    val chatId: String,
    val userId: String,
    /** Epoch millis. A change of the own value means a rejoin: the chat starts fresh. */
    val joinDate: Long,
    val admin: Boolean,
    val color: Int,
)
