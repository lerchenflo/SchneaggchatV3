package org.lerchenflo.schneaggchatv3mp.chat.domain

/** A chat between two friends, created only by the server, or a group. */
enum class ChatType { DIRECT, GROUP }

/** Which messages a member sees: all of them, or only the ones sent after they joined. Fixed at create. */
enum class HistoryVisibility { FULL, SINCE_JOIN }

/** LEFT: the own user left or was removed; the history stays on the device, read-only. */
enum class MembershipState { ACTIVE, LEFT }

/** Where a forked GROUP chat comes from. Written by the server only, never changed afterwards. */
data class ChatForkInfo(
    val parentChatId: String,
    /** The parent's name at fork time: shown even when the parent is not on this device. */
    val parentName: String,
    val forkedAt: Long,
    /** User id of the forker. Stays the same when they leave, so it may name a former member. */
    val forkedBy: String,
)

/**
 * One chat, DIRECT or GROUP. Every message belongs to exactly one chat ([Message.chatId]).
 * A DIRECT chat has no name, description or picture of its own: the UI shows its partner's.
 */
data class Chat(
    val id: String,
    val type: ChatType,
    /** DIRECT: the other member. Null for GROUP. */
    val partnerUserId: String? = null,
    /** GROUP only, empty for DIRECT. */
    val name: String = "",
    val profilePictureUrl: String = "",
    val description: String = "",
    val createDate: Long,
    val updatedAt: Long,
    val profilePicUpdatedAt: Long = 0L,
    val expiresAt: Long? = null,
    /** On: every member may add their own friends (in an event group: invite them to the event). Off: only admins add. */
    val membersCanAdd: Boolean = false,
    /** Counts the member changes of a GROUP chat; always 0 on DIRECT chats. */
    val membershipVersion: Long = 0L,
    val historyVisibility: HistoryVisibility = HistoryVisibility.FULL,
    /** The own mute flag: no notification for this chat. Private, synced through the server. */
    val muted: Boolean = false,
    val membershipState: MembershipState = MembershipState.ACTIVE,
    /** Set when this GROUP chat was forked from another one. */
    val forkInfo: ChatForkInfo? = null,
    val members: List<ChatMember>,
)

/** Admins always add members; everyone else only while [Chat.membersCanAdd] is on. Never in a DIRECT chat. */
fun Chat.canAddMembers(userId: String): Boolean =
    type == ChatType.GROUP && (membersCanAdd || members.any { it.userId == userId && it.admin })

/** Per user id: the names of the groups the own user is in together with them. Groups the own user left don't count. */
fun List<Chat>.commonGroupNamesByUser(): Map<String, List<String>> =
    filter { it.type == ChatType.GROUP && it.membershipState == MembershipState.ACTIVE }
        .flatMap { group -> group.members.map { member -> member.userId to group.name } }
        .groupBy(keySelector = { (userId, _) -> userId }, valueTransform = { (_, groupName) -> groupName })
