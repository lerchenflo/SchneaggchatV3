package org.lerchenflo.schneaggchatv3mp.chat.domain

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.utilities.annotations.ComboAnnotationTypes

/**
 * True when this text mentions [userId]: a raw `@user/<userId>` annotation ([ComboAnnotationTypes.USER])
 * or a `@tag/<tagId>` of one of [userTagIds] ([ComboAnnotationTypes.TAG]; a tag mentions everyone who
 * has it, user 2026-12-05).
 */
fun String.mentionsUser(userId: String, userTagIds: Set<String>): Boolean =
    ComboAnnotationTypes.USER.regex.findAll(this).any { it.groupValues[1] == userId } ||
        userTagIds.isNotEmpty() && ComboAnnotationTypes.TAG.regex.findAll(this).any { it.groupValues[1] in userTagIds }

/** True when the poll's title, description, an option or a sub poll (at any depth) mentions [userId]. */
fun PollMessage.mentionsUser(userId: String, userTagIds: Set<String>): Boolean =
    title.mentionsUser(userId, userTagIds) ||
        description?.mentionsUser(userId, userTagIds) == true ||
        voteOptions.any { it.text.mentionsUser(userId, userTagIds) || it.subPoll?.mentionsUser(userId, userTagIds) == true }

/**
 * True when this message of a GROUP chat ([chatType]) is about [userId]: it mentions them or one of
 * their tags ([userTagIds]) in its text or poll, or it answers one of their messages ([repliedMessage]). Never in DIRECT chats, never
 * for system lines or the user's own messages (user decision 2026-11-21). The text of a
 * [Message.viewOnce] message never counts: the accent would tell what is in it.
 * Keywords: mention, about me, tag, reply, group, accent, highlight
 */
fun Message.isAboutUser(userId: String, userTagIds: Set<String>, repliedMessage: Message?, chatType: ChatType): Boolean {
    return !(chatType != ChatType.GROUP || deleted || senderId == userId || msgType == MessageType.SYSTEM) && (!viewOnce && content.mentionsUser(userId, userTagIds) ||
            poll?.mentionsUser(userId, userTagIds) == true ||
            repliedMessage?.senderId == userId)
}

/**
 * The tag ids of the own user, from their row in the local users table; empty while logged out
 * ([ownUserIdFlow] null). A `@tag` mention of one of them mentions the own user: each device checks
 * its own tags, so nobody else learns who has a tag (user, 2026-12-05).
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun UserRepository.observeOwnTagIds(ownUserIdFlow: Flow<String?>): Flow<Set<String>> = ownUserIdFlow
    .flatMapLatest { ownId -> if (ownId == null) flowOf(null) else getUserByIdFlow(ownId) }
    .map { ownUser -> ownUser?.tags.orEmpty().mapTo(HashSet()) { it.tagId } }
    .distinctUntilChanged()
