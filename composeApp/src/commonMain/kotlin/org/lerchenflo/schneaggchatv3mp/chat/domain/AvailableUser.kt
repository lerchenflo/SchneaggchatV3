package org.lerchenflo.schneaggchatv3mp.chat.domain

import org.lerchenflo.schneaggchatv3mp.tags.domain.UserTag

/**
 * A user the own user can send a friend request to, as returned by
 * [org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository.getAvailableUsers].
 * Domain copy of the network DTO `NewFriendsUserResponse`, field for field.
 */
data class AvailableUser(
    val id: String,
    val username: String,
    val commonFriendCount: Int,
    // Null: the user's privacy setting hides their picture from the own user
    val profilePicUpdatedAt: Long? = null,
    /** Their tags as the own user may see them (visibility per group). */
    val tags: List<UserTag> = emptyList(),
)
