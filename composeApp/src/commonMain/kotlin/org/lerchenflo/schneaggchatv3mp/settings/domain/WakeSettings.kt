package org.lerchenflo.schneaggchatv3mp.settings.domain

import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.chat.domain.User
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository

/** One friend's "may wake me" while it is edited, sent to the server only by [saveWakeSettings]. */
data class WakePermissionDraft(
    val friendId: String,
    val allowWake: Boolean,
)

/**
 * Who may wake the user while it is edited (settings dialog, setup card): the global switch (off =
 * nobody, whatever the friends say) and one draft per friend.
 */
data class WakeSettingsDraft(
    val global: Boolean,
    val friends: List<WakePermissionDraft>,
) {
    fun withFriend(updated: WakePermissionDraft): WakeSettingsDraft =
        copy(friends = friends.map { if (it.friendId == updated.friendId) updated else it })

    fun friendDraft(friendId: String): WakePermissionDraft? = friends.firstOrNull { it.friendId == friendId }

    companion object {
        fun from(global: Boolean, friends: List<User>): WakeSettingsDraft =
            WakeSettingsDraft(global = global, friends = friends.map { WakePermissionDraft(it.id, it.wakeupEnabled) })
    }
}

/**
 * Sends edited wake settings to the server: the global switch when it changed, then every friend
 * whose draft differs from [friends] (what is set now). Returns every write's result.
 */
suspend fun UserRepository.saveWakeSettings(
    wasGlobal: Boolean,
    newGlobal: Boolean,
    friendDrafts: List<WakePermissionDraft>,
    friends: List<User>,
): List<EmptyDataResult<DataError>> {
    val globalResult = if (newGlobal != wasGlobal) setWakeGlobal(newGlobal) else null
    val currentByFriendId = friends.associate { it.id to it.wakeupEnabled }
    val friendResults = friendDrafts.mapNotNull { draft ->
        if (currentByFriendId[draft.friendId] != draft.allowWake) setWakePermission(draft.friendId, draft.allowWake) else null
    }
    return listOfNotNull(globalResult) + friendResults
}
