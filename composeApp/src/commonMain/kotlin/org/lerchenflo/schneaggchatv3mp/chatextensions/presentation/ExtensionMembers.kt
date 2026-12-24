package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation

import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.userIdentityNameText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.split_member_me

/** A person in an extension: a current chat member, or someone an older entry still refers to. */
data class ExtensionMemberUi(
    val userId: String,
    val name: String,
    val isMe: Boolean,
    val profilePictureUrl: String,
)

/**
 * Resolves [userIds] to display names through [userIdentityRepository] (names known right now; an
 * id not looked up yet shows as "Unknown user") and marks the own user. Sorted with the own user
 * first, then by name.
 */
suspend fun resolveExtensionMembers(
    userIds: List<String>,
    userIdentityRepository: UserIdentityRepository,
    ownId: String?,
): List<ExtensionMemberUi> {
    val users = userIdentityRepository.observeUsers(userIds.distinct()).first()
    val nameText = userIdentityNameText()

    return userIds.distinct().map { userId ->
        val user = users[userId]
        val name = nameText(user?.name)
        val isMe = userId == ownId

        ExtensionMemberUi(
            userId = userId,
            name = if (isMe) getString(Res.string.split_member_me, name) else name,
            isMe = isMe,
            profilePictureUrl = user?.profilePictureUrl.orEmpty(),
        )
    }.sortedWith(compareByDescending<ExtensionMemberUi> { it.isMe }.thenBy { it.name.lowercase() })
}
