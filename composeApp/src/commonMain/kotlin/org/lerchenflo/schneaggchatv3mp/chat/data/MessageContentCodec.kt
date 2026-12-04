package org.lerchenflo.schneaggchatv3mp.chat.data

import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.MessageResponse
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.DecodedNotification

/**
 * The only place message text is turned into what the server sees, and back. End-to-end
 * encryption replaces the binding (plans/E2E_ROADMAP_PLAN.md section 4); nothing else reads
 * [MessageResponse.content] or writes a text to the server.
 */
interface MessageContentCodec {
    /** Text to store for a server message. [stored] is the row the client has now, null for a new message. */
    suspend fun decode(response: MessageResponse, stored: Message?): String

    /** Text of a pushed message. Null when it cannot be read yet; the sync brings the message then. */
    suspend fun decodePush(push: DecodedNotification.Message): String?

    /** What is sent to the server as `content` for [text]. Called by send, edit and the stuck-edit retry. */
    suspend fun encode(text: String, receiverId: String, isGroup: Boolean): String
}

/** Plain text in, plain text out. */
class PlainMessageContentCodec : MessageContentCodec {
    override suspend fun decode(response: MessageResponse, stored: Message?): String = response.content
    override suspend fun decodePush(push: DecodedNotification.Message): String? = push.content.ifBlank { null }
    override suspend fun encode(text: String, receiverId: String, isGroup: Boolean): String = text
}
