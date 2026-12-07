package org.lerchenflo.schneaggchatv3mp.chat.data.local.entity

import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.relations.ChatWithMembers
import org.lerchenflo.schneaggchatv3mp.chat.domain.Chat
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatForkInfo
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMember

fun ChatWithMembers.toChat(): Chat = Chat(
    id = chat.id,
    type = chat.type,
    partnerUserId = chat.partnerUserId,
    name = chat.name,
    profilePictureUrl = chat.profilePictureUrl,
    description = chat.description,
    createDate = chat.createDate,
    updatedAt = chat.updatedAt,
    profilePicUpdatedAt = chat.profilePicUpdatedAt,
    expiresAt = chat.expiresAt,
    membersCanAdd = chat.membersCanAdd,
    membershipVersion = chat.membershipVersion,
    historyVisibility = chat.historyVisibility,
    muted = chat.muted,
    membershipState = chat.membershipState,
    forkInfo = chat.toForkInfo(),
    members = members.map { it.toChatMember() },
)

private fun ChatEntity.toForkInfo(): ChatForkInfo? = forkParentChatId?.let { parentChatId ->
    ChatForkInfo(
        parentChatId = parentChatId,
        parentName = forkParentName.orEmpty(),
        forkedAt = forkedAt ?: 0L,
        forkedBy = forkedBy.orEmpty(),
    )
}

/** Domain chat -> persistence (chat row plus member rows). */
fun Chat.toEntity(): ChatWithMembers = ChatWithMembers(
    chat = ChatEntity(
        id = id,
        type = type,
        partnerUserId = partnerUserId,
        name = name,
        profilePictureUrl = profilePictureUrl,
        description = description,
        createDate = createDate,
        updatedAt = updatedAt,
        profilePicUpdatedAt = profilePicUpdatedAt,
        expiresAt = expiresAt,
        membersCanAdd = membersCanAdd,
        membershipVersion = membershipVersion,
        historyVisibility = historyVisibility,
        muted = muted,
        membershipState = membershipState,
        forkParentChatId = forkInfo?.parentChatId,
        forkParentName = forkInfo?.parentName,
        forkedAt = forkInfo?.forkedAt,
        forkedBy = forkInfo?.forkedBy,
    ),
    members = members.map { it.toEntity() },
)

fun ChatMemberEntity.toChatMember(): ChatMember = ChatMember(
    localPk = localPk,
    chatId = chatId,
    userId = userId,
    joinDate = joinDate,
    admin = admin,
    color = color,
)

fun ChatMember.toEntity(): ChatMemberEntity = ChatMemberEntity(
    localPk = localPk,
    chatId = chatId,
    userId = userId,
    joinDate = joinDate,
    admin = admin,
    color = color,
)
