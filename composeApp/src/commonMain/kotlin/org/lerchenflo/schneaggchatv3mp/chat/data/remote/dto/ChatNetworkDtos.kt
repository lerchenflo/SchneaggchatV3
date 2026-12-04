package org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.ChatResponse

/** `/chats/sync`. */
@Serializable
data class ChatSyncResponse(
    /** New or changed since the sent timestamps. */
    val updatedChats: List<ChatResponse> = emptyList(),
    /** Still there, but the own user left or was removed: keep read-only. */
    val leftChats: List<String> = emptyList(),
    /** Deleted or unknown: wipe. */
    val deletedChats: List<String> = emptyList(),
)

enum class NetworkChatMemberAction {
    ADD_USER,
    REMOVE_USER,
    MAKE_ADMIN,
    REMOVE_ADMIN
}

/** `/chats/changemembers` (GROUP chats only). For REMOVE_USER with the own id: leave. */
@Serializable
data class ChatMemberActionRequest(
    val action: NetworkChatMemberAction,
    val chatId: String,
    val userId: String,
)

/**
 * `/chats/settings`: partial update, null = unchanged. [muted]: both chat types, own row only.
 * [name], [description]: GROUP, any member. [expiresAt], [clearExpiresAt], [membersCanAdd]: GROUP, admins.
 */
@Serializable
data class ChatSettingsRequest(
    val chatId: String,
    val name: String? = null,
    val description: String? = null,
    val expiresAt: Long? = null,
    val clearExpiresAt: Boolean? = null,
    val membersCanAdd: Boolean? = null,
    val muted: Boolean? = null,
)
