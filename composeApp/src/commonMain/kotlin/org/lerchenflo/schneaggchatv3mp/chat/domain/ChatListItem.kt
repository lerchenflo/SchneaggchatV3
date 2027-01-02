package org.lerchenflo.schneaggchatv3mp.chat.domain


/**
 * Flat presentation model for a chat row (chat selector, member pickers, chat header).
 * Works for DIRECT and GROUP chats and for plain user rows; user-only fields are null/false for groups.
 */
data class ChatListItem(
    /**
     * The chat id. A plain user row (member pickers, birthdays: a user, not a chat) carries the
     * user id here; read the user from [partnerUserId], never from [id].
     */
    val id: String,
    val type: ChatType,
    /** DIRECT chats and plain user rows: the user. Null for GROUP. */
    val partnerUserId: String? = null,
    val name: String,
    val nickName: String? = null,
    val profilePictureUrl: String = "",
    val status: String? = null,
    val description: String? = null,
    val friendshipStatus: FriendshipStatus? = null,
    val requesterId: String? = null, //Requester of the friendship

    val unreadMessageCount: Int = 0,
    val unsentMessageCount: Int = 0,
    /** A group with an unread message that mentions me or answers me: "@" badge in the chat selector. */
    val hasUnreadMention: Boolean = false,
    val lastMessage: Message? = null,
    // Names of the users the last message preview names (see Message.previewUserIds)
    val lastMessageNames: Map<String, UserIdentityName> = emptyMap(),
    val pinned: Long = 0L,

    val birthDate: String? = null, //YYYY-MM-dd

    // Optional phone number, shared with accepted friends. Null for groups.
    val phoneNumber: String? = null,

    // Live "online right now" (never persisted, see UserLocalDataSource.onlineFriendIdsFlow) and the
    // persisted last-seen timestamp (epoch millis) - both null/false when unknown.
    val isOnline: Boolean = false,
    val lastSeen: Long? = null,

    // Group connected to an event, marked on its picture. Always false for users.
    val hasEvent: Boolean = false,
    /** Group forked from another one, marked on its picture. Always false for users. */
    val isFork: Boolean = false,
    /** When the delete timer of a group runs out (epoch ms), null without a timer. Always null for users. */
    val expiresAt: Long? = null,
    /** A group the own user left or was removed from: shown read-only with its history. */
    val left: Boolean = false,
) {
    val displayName: String get() = nickName?.takeIf { it.isNotBlank() } ?: name
}

/**
 * First chat with an accepted friend whose last message is a real message, not a system line (e.g. for
 * the tour to open and point at that message), or null.
 */
fun List<ChatListItem>.firstFriendChatWithMessages(): ChatListItem? =
    firstOrNull { chat ->
        chat.type == ChatType.DIRECT &&
            chat.friendshipStatus == FriendshipStatus.ACCEPTED &&
            chat.lastMessage.let { it != null && it.msgType != MessageType.SYSTEM }
    }

/**
 * A DIRECT chat row with this user when [chatId] is given (chat list, chat header), else a plain
 * user row whose [ChatListItem.id] is the user id (member pickers, birthdays).
 */
fun User.toChatListItem(
    chatId: String? = null,
    unreadCount: Int = 0,
    unsentCount: Int = 0,
    lastMessage: Message? = null,
    lastMessageNames: Map<String, UserIdentityName> = emptyMap(),
    pinned: Long = 0L,
    isOnline: Boolean = false,
): ChatListItem = ChatListItem(
    id = chatId ?: this.id,
    type = ChatType.DIRECT,
    partnerUserId = this.id,
    name = this.name,
    nickName = this.nickName,
    profilePictureUrl = this.profilePictureUrl,
    status = this.status,
    description = this.description,
    friendshipStatus = this.friendshipStatus,
    requesterId = this.requesterId,
    unreadMessageCount = unreadCount,
    unsentMessageCount = unsentCount,
    lastMessage = lastMessage,
    lastMessageNames = lastMessageNames,
    pinned = pinned,
    birthDate = this.birthDate,
    phoneNumber = this.phoneNumber,
    isOnline = isOnline,
    lastSeen = this.lastSeen,
)

/**
 * Row of a GROUP chat.
 * Keywords: map, chat, row, list, group, header
 */
fun Chat.toChatListItem(
    unreadCount: Int = 0,
    unsentCount: Int = 0,
    lastMessage: Message? = null,
    lastMessageNames: Map<String, UserIdentityName> = emptyMap(),
    pinned: Long = 0L,
    hasEvent: Boolean = false,
    hasUnreadMention: Boolean = false,
): ChatListItem = ChatListItem(
    id = this.id,
    type = ChatType.GROUP,
    hasUnreadMention = hasUnreadMention,
    name = this.name,
    profilePictureUrl = this.profilePictureUrl,
    description = this.description,
    unreadMessageCount = unreadCount,
    unsentMessageCount = unsentCount,
    lastMessage = lastMessage,
    lastMessageNames = lastMessageNames,
    pinned = pinned,
    hasEvent = hasEvent,
    isFork = forkInfo != null,
    expiresAt = expiresAt,
    left = membershipState == MembershipState.LEFT,
)
