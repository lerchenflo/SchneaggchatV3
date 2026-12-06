package org.lerchenflo.schneaggchatv3mp.settings.domain

import org.lerchenflo.schneaggchatv3mp.chat.domain.User
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult

/** One friend's location sharing while it is edited, sent to the server only by [saveLocationSharing]. */
data class FriendShareDraft(
    val friendId: String,
    val share: Boolean,
    val shareSpeedHeading: Boolean,
    val snailTrail: Boolean,
)

/**
 * The location sharing settings while they are edited (settings dialog, setup card): the global
 * switch ("share with anyone at all"), the advanced switch (speed, heading and trail) and one
 * draft per friend.
 */
data class LocationSharingDraft(
    val globalShare: Boolean,
    val advanced: Boolean,
    val friends: List<FriendShareDraft>,
) {
    /** Turning sharing on shares with every friend (with speed and trail when advanced is on). */
    fun withGlobalShare(on: Boolean): LocationSharingDraft = copy(
        globalShare = on,
        friends = if (on) friends.map { it.copy(share = true, shareSpeedHeading = advanced, snailTrail = advanced) } else friends,
    )

    /** Advanced on adds speed and trail for every shared friend, off removes them from everyone. */
    fun withAdvanced(on: Boolean): LocationSharingDraft = copy(
        advanced = on,
        friends = friends.map {
            when {
                !on -> it.copy(shareSpeedHeading = false, snailTrail = false)
                it.share -> it.copy(shareSpeedHeading = true, snailTrail = true)
                else -> it
            }
        },
    )

    fun withFriend(updated: FriendShareDraft): LocationSharingDraft =
        copy(friends = friends.map { if (it.friendId == updated.friendId) updated else it })

    fun friendDraft(friendId: String): FriendShareDraft? = friends.firstOrNull { it.friendId == friendId }

    companion object {
        /** The draft of what is set now; advanced starts on when any friend gets speed or trail. */
        fun from(globalShare: Boolean, friends: List<User>): LocationSharingDraft = LocationSharingDraft(
            globalShare = globalShare,
            advanced = friends.any { it.shareSpeedHeading || it.snailTrail },
            friends = friends.map { FriendShareDraft(it.id, it.locationShared, it.shareSpeedHeading, it.snailTrail) },
        )
    }
}

/**
 * Sends edited location sharing to the server. Global switch off → on: every friend is shared
 * (with their drafted speed and trail); on → off: sharing stops for every friend; otherwise only
 * the friends whose draft differs from [friends] (what is set now) are written. Returns every
 * write's result.
 */
suspend fun UserRepository.saveLocationSharing(
    wasGlobalShared: Boolean,
    newGlobalShare: Boolean,
    friendDrafts: List<FriendShareDraft>,
    friends: List<User>,
): List<EmptyDataResult<DataError>> = when {
    newGlobalShare && !wasGlobalShared -> friendDrafts.map { draft ->
        setLocationSharing(draft.friendId, share = true, draft.shareSpeedHeading, draft.snailTrail)
    }
    !newGlobalShare && wasGlobalShared -> listOf(disableLocationSharingForAllFriends())
    else -> friendDrafts.mapNotNull { draft ->
        val friend = friends.find { it.id == draft.friendId } ?: return@mapNotNull null
        if (draft.differsFrom(friend)) setLocationSharing(draft.friendId, draft.share, draft.shareSpeedHeading, draft.snailTrail) else null
    }
}

private fun FriendShareDraft.differsFrom(friend: User): Boolean =
    friend.locationShared != share || friend.shareSpeedHeading != shareSpeedHeading || friend.snailTrail != snailTrail
