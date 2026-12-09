package org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto

import org.lerchenflo.schneaggchatv3mp.chat.domain.Chat
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatForkInfo
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMember
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMemberAction
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.MembershipState
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.ChatResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.ForkInfoResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.NetworkChatRole

// ─── Chat member action ──────────────────────────────────────────────────────

fun ChatMemberAction.toNetworkChatMemberAction(): NetworkChatMemberAction = when (this) {
    ChatMemberAction.ADD_USER -> NetworkChatMemberAction.ADD_USER
    ChatMemberAction.REMOVE_USER -> NetworkChatMemberAction.REMOVE_USER
    ChatMemberAction.MAKE_ADMIN -> NetworkChatMemberAction.MAKE_ADMIN
    ChatMemberAction.REMOVE_ADMIN -> NetworkChatMemberAction.REMOVE_ADMIN
}

// ─── Chat ────────────────────────────────────────────────────────────────────

/**
 * The server's chat as a domain [Chat], one the own user is a member of (ACTIVE). [ownId] finds the
 * partner of a DIRECT chat (always two members). The local picture path comes from [existing].
 */
fun ChatResponse.toChat(ownId: String, existing: Chat? = null): Chat = Chat(
    id = id,
    type = type,
    partnerUserId = if (type == ChatType.DIRECT) members.firstOrNull { it.userId != ownId }?.userId else null,
    name = name.orEmpty(),
    profilePictureUrl = existing?.profilePictureUrl ?: "",
    description = description.orEmpty(),
    createDate = createdAt,
    updatedAt = updatedAt,
    profilePicUpdatedAt = profilePicUpdatedAt ?: 0L,
    expiresAt = expiresAt,
    membersCanAdd = membersCanAdd ?: false,
    membershipVersion = membershipVersion,
    historyVisibility = historyVisibility,
    muted = ownMuted,
    membershipState = MembershipState.ACTIVE,
    forkInfo = forkInfo?.toChatForkInfo(),
    members = members.map { member ->
        ChatMember(
            chatId = id,
            userId = member.userId,
            joinDate = member.joinedAt,
            admin = member.role == NetworkChatRole.ADMIN,
            color = member.color ?: 0,
        )
    },
)

private fun ForkInfoResponse.toChatForkInfo(): ChatForkInfo = ChatForkInfo(
    parentChatId = parentChatId,
    parentName = parentName,
    forkedAt = forkedAt,
    forkedBy = forkedBy,
)
