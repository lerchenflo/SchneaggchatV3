package org.lerchenflo.schneaggchatv3mp.chat.data.local.entity

import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.toFriendshipStatus
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.MembershipState
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.NetworkFriendshipStatus

/**
 * One chat selector row as `ChatDao.getChatListRowsFlow` reads it in one query: the chat, its
 * DIRECT partner's user columns (null for GROUP), the counters and the badges. Only the columns
 * the row shows, so a write to another user column (a location tick) yields an equal row.
 */
data class ChatListRow(
    val chatId: String,
    val type: ChatType,
    val partnerUserId: String?,
    val chatName: String,
    val chatPictureUrl: String,
    val chatDescription: String,
    val membershipState: MembershipState,
    val partnerName: String?,
    val partnerNickName: String?,
    val partnerPictureUrl: String?,
    val partnerStatus: String?,
    val partnerDescription: String?,
    val partnerFriendshipStatus: NetworkFriendshipStatus?,
    val partnerRequesterId: String?,
    val partnerBirthDate: String?,
    val partnerPhoneNumber: String?,
    val partnerLastSeen: Long?,
    val unreadCount: Int,
    val unsentCount: Int,
    val hasUnreadMention: Boolean,
    val hasEvent: Boolean,
    val isFork: Boolean,
    val expiresAt: Long?,
)

/**
 * The row as the chat list shows it, with its last message and when it was pinned (0 = not pinned).
 * Keywords: map, chat, row, list, selector, direct, group
 */
fun ChatListRow.toChatListItem(
    lastMessage: Message?,
    lastMessageNames: Map<String, UserIdentityName>,
    pinned: Long,
): ChatListItem = when (type) {
    ChatType.DIRECT -> ChatListItem(
        id = chatId,
        type = ChatType.DIRECT,
        partnerUserId = partnerUserId,
        name = partnerName.orEmpty(),
        nickName = partnerNickName,
        profilePictureUrl = partnerPictureUrl.orEmpty(),
        status = partnerStatus,
        description = partnerDescription,
        friendshipStatus = partnerFriendshipStatus?.toFriendshipStatus(),
        requesterId = partnerRequesterId,
        unreadMessageCount = unreadCount,
        unsentMessageCount = unsentCount,
        lastMessage = lastMessage,
        lastMessageNames = lastMessageNames,
        pinned = pinned,
        birthDate = partnerBirthDate,
        phoneNumber = partnerPhoneNumber,
        lastSeen = partnerLastSeen,
    )
    ChatType.GROUP -> ChatListItem(
        id = chatId,
        type = ChatType.GROUP,
        name = chatName,
        profilePictureUrl = chatPictureUrl,
        description = chatDescription,
        unreadMessageCount = unreadCount,
        unsentMessageCount = unsentCount,
        hasUnreadMention = hasUnreadMention,
        lastMessage = lastMessage,
        lastMessageNames = lastMessageNames,
        pinned = pinned,
        hasEvent = hasEvent,
        isFork = isFork,
        expiresAt = expiresAt,
        left = membershipState == MembershipState.LEFT,
    )
}
