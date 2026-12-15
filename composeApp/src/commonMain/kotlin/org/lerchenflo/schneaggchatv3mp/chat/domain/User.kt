package org.lerchenflo.schneaggchatv3mp.chat.domain

import org.lerchenflo.schneaggchatv3mp.tags.domain.UserTag
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val OUTDATED_LOCATION_AGE = 10.minutes

data class User(
    val id: String,
    val lastChanged: Long = 0L,
    val name: String = "",
    val nickName: String? = null,
    val description: String?,
    val status: String?,
    val location: UserLocation? = null,
    val locationShared: Boolean = false,
    // Per-friend advanced-location settings (what we share TOWARDS this friend)
    val shareSpeedHeading: Boolean = false,
    val snailTrail: Boolean = false,
    // A friend: may they wake the own user. The own user: the master switch
    val wakeupEnabled: Boolean = false,
    // The other direction: may the own user wake this friend
    val canWakeThisFriend: Boolean = true,
    val profilePictureUrl: String = "",
    val friendshipStatus: FriendshipStatus?,
    val requesterId: String? = null,
    // Epoch millis this friend was last seen online, null if unknown/never. Not to be confused
    // with "online right now", which lives in UserLocalDataSource.onlineFriendIdsFlow and is never
    // persisted.
    val lastSeen: Long? = null,
    val birthDate: String? = null, //YYYY-MM-dd

    // Optional phone number, shared with accepted friends
    val phoneNumber: String? = null,

    val email: String? = null,
    val emailVerifiedAt: Long?,

    val createdAt: Long?,

    // Null: this user's privacy setting hides their picture from the own user
    val profilePicUpdatedAt: Long?,

    // Empty when none, or hidden from the own user by their tag privacy setting
    val tags: List<UserTag> = emptyList(),
) {
    fun isEmailVerified() : Boolean {
        return emailVerifiedAt != null
    }

    fun isLocationValid() : Boolean {
        if (location == null) return false
        val dateI = Instant.fromEpochMilliseconds(location.date)
        return Clock.System.now() < (dateI + 24.hours)

    }

    /**
     * The position is [OUTDATED_LOCATION_AGE] or more older than the last time online, so the user
     * may be somewhere else by now. [isOnline]: online right now.
     */
    fun isLocationOutdated(isOnline: Boolean): Boolean {
        val locationDate = location?.date ?: return false
        val lastOnline = if (isOnline) Clock.System.now() else Instant.fromEpochMilliseconds(lastSeen ?: return false)
        return lastOnline - Instant.fromEpochMilliseconds(locationDate) >= OUTDATED_LOCATION_AGE
    }

    val displayName: String get() = nickName?.takeIf { it.isNotBlank() } ?: name

    /**
     * With the own friend request step that still waits for the connection (offline queue):
     * accepting their request makes a friend (the chat comes with the next sync), sending shows the
     * request as sent, declining or taking it back closes the open request.
     */
    fun withWaitingFriendRequest(ownUserId: String, approve: Boolean): User = when {
        approve && friendshipStatus == FriendshipStatus.PENDING && requesterId != ownUserId ->
            copy(friendshipStatus = FriendshipStatus.ACCEPTED)
        approve && (friendshipStatus == null || friendshipStatus == FriendshipStatus.DECLINED) ->
            copy(friendshipStatus = FriendshipStatus.PENDING, requesterId = ownUserId)
        !approve && friendshipStatus == FriendshipStatus.PENDING -> copy(friendshipStatus = FriendshipStatus.DECLINED)
        else -> this
    }

    override fun toString(): String {
        return """
        User(
            id='$id',
            lastChanged=$lastChanged,
            name='$name',
            nickName='$nickName',
            description=$description,
            status=$status,
            location=$location,
            locationShared=$locationShared,
            shareSpeedHeading=$shareSpeedHeading,
            snailTrail=$snailTrail,
            wakeupEnabled=$wakeupEnabled,
            canWakeThisFriend=$canWakeThisFriend,
            profilePictureUrl='$profilePictureUrl',
            friendshipStatus=$friendshipStatus,
            requesterId=$requesterId,
            lastSeen=$lastSeen,
            birthDate=$birthDate,
            phoneNumber=$phoneNumber,
            email=$email,
            emailVerifiedAt=$emailVerifiedAt,
            createdAt=$createdAt,
        )
    """.trimIndent()
    }
}
