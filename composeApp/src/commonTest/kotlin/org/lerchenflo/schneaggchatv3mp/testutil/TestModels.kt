package org.lerchenflo.schneaggchatv3mp.testutil

import org.lerchenflo.schneaggchatv3mp.chat.domain.Chat
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMember
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendshipStatus
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.User

// Builders for the domain models the tests need, with every field a test usually doesn't care
// about filled in. Ids double as names unless a name is given.

/** A user; an accepted friend unless [friendshipStatus] says otherwise. */
fun testUser(
    id: String,
    name: String = id,
    friendshipStatus: FriendshipStatus? = FriendshipStatus.ACCEPTED,
    requesterId: String? = null,
    nickName: String? = null,
) = User(
    id = id,
    name = name,
    nickName = nickName,
    description = null,
    status = null,
    friendshipStatus = friendshipStatus,
    requesterId = requesterId,
    emailVerifiedAt = null,
    createdAt = null,
    profilePicUpdatedAt = 0L,
)

/** A GROUP chat with one non-admin member per id in [memberIds], except the ids in [adminIds]. */
fun testGroup(
    id: String,
    name: String = id,
    memberIds: List<String> = emptyList(),
    adminIds: List<String> = emptyList(),
    description: String = "",
) = Chat(
    id = id,
    type = ChatType.GROUP,
    name = name,
    description = description,
    createDate = 0L,
    updatedAt = 0L,
    members = memberIds.mapIndexed { index, userId ->
        ChatMember(
            chatId = id,
            userId = userId,
            joinDate = 0L,
            admin = userId in adminIds,
            color = index,
        )
    },
)

/** The DIRECT chat [id] of [ownId] with [partnerUserId]. */
fun testDirectChat(id: String, ownId: String, partnerUserId: String) = Chat(
    id = id,
    type = ChatType.DIRECT,
    partnerUserId = partnerUserId,
    createDate = 0L,
    updatedAt = 0L,
    members = listOf(ownId, partnerUserId).mapIndexed { index, userId ->
        ChatMember(chatId = id, userId = userId, joinDate = 0L, admin = false, color = index)
    },
)

/** A sent text message in the chat [chatId]. */
fun testMessage(
    id: String?,
    senderId: String,
    chatId: String,
    sendDate: Long,
    content: String = "message $id",
    myMessage: Boolean = false,
    readByMe: Boolean = myMessage,
    sent: Boolean = true,
    localPK: Long = 0L,
    msgType: MessageType = MessageType.TEXT,
) = Message(
    localPK = localPK,
    id = id,
    msgType = msgType,
    content = content,
    senderId = senderId,
    chatId = chatId,
    sendDate = sendDate.toString(),
    changeDate = sendDate.toString(),
    sent = sent,
    myMessage = myMessage,
    readByMe = readByMe,
    readers = emptyList(),
)

/** A chat row as the chat list shows it. A DIRECT row's partner defaults to [id]. */
fun testChatListItem(
    id: String,
    isGroupChat: Boolean = false,
    name: String = id,
    unreadMessageCount: Int = 0,
    pinned: Long = 0L,
    friendshipStatus: FriendshipStatus? = if (isGroupChat) null else FriendshipStatus.ACCEPTED,
    requesterId: String? = null,
    partnerUserId: String? = if (isGroupChat) null else id,
) = ChatListItem(
    id = id,
    type = if (isGroupChat) ChatType.GROUP else ChatType.DIRECT,
    partnerUserId = partnerUserId,
    name = name,
    unreadMessageCount = unreadMessageCount,
    pinned = pinned,
    friendshipStatus = friendshipStatus,
    requesterId = requesterId,
)
