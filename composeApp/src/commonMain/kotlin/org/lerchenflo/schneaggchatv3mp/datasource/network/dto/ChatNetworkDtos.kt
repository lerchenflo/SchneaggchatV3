package org.lerchenflo.schneaggchatv3mp.datasource.network.dto

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.HistoryVisibility

/**
 * One chat as the server sends it (`/chats/create`, `/chats/sync`, socket `chatchange`), built per
 * viewer: [ownMuted] is the own setting. GROUP-only fields are null on DIRECT chats.
 */
@Serializable
data class ChatResponse(
    val id: String,
    val type: ChatType,
    val name: String? = null,
    val description: String? = null,
    val updatedAt: Long,
    val profilePicUpdatedAt: Long? = null,
    val createdAt: Long,
    val creatorId: String? = null,
    val expiresAt: Long? = null,
    val membersCanAdd: Boolean? = null,
    val membershipVersion: Long = 0L,
    val historyVisibility: HistoryVisibility = HistoryVisibility.FULL,
    val ownMuted: Boolean = false,
    val members: List<ChatMemberResponse> = emptyList(),
)

/** Only the user id: names come from the user rows or `/users/lookup`. */
@Serializable
data class ChatMemberResponse(
    val userId: String,
    /** Epoch millis. A changed own value means a rejoin (fresh chat). */
    val joinedAt: Long,
    val role: NetworkChatRole = NetworkChatRole.MEMBER,
    val color: Int? = null,
)

enum class NetworkChatRole { MEMBER, ADMIN }
