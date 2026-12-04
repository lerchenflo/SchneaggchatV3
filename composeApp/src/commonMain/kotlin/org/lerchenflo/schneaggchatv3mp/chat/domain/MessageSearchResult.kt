package org.lerchenflo.schneaggchatv3mp.chat.domain

/**
 * A single message matching the chat selector search term, flattened for display.
 *
 * [chatId] addresses the chat the message lives in, so tapping a result can navigate
 * straight to it, and [messageId] is the message to scroll to and highlight once there.
 */
data class MessageSearchResult(
    val messageId: String,
    val chatId: String,
    val chatName: String,
    val chatProfilePictureUrl: String,
    val senderName: UserIdentityName,
    val preview: String,
    val sendDate: Long,
)
