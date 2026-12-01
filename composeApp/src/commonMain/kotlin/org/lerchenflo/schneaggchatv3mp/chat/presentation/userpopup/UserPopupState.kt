package org.lerchenflo.schneaggchatv3mp.chat.presentation.userpopup

import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendRequestState
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.ProfileHobbies
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.ProfileHobby

data class UserPopupState(
    /** Resolved through the one name path; "Unknown user" until it is known. */
    val name: UserIdentityName = UserIdentityName.Unknown,
    /** Stored picture file (users table or looked-up users); the popup shows a placeholder when empty. */
    val profilePictureFilePath: String = "",
    /** Only known when opened from the user search. */
    val commonFriendCount: Int? = null,
    /** Null while the user is being loaded, and for a friend; the popup shows no request button then. */
    val requestState: FriendRequestState? = null,
    /** A friend gets Message, Call and Info instead of the request button. */
    val isFriend: Boolean = false,
    /** The own user: only picture and name, no buttons (user, 2026-11-29). */
    val isOwnUser: Boolean = false,
    /** Only a friend shares it; the Call button shows only with a number. */
    val phoneNumber: String? = null,
    /** Empty for the own user, while loading, or when hidden by the user's privacy setting. */
    val hobbies: ProfileHobbies = ProfileHobbies(),
    /** "+N" was tapped: every hobby shows inside the popup instead of the short list. */
    val showAllHobbies: Boolean = false,
) {
    val visibleHobbies: List<ProfileHobby> get() = if (showAllHobbies) hobbies.all else hobbies.shown
    val hiddenHobbyCount: Int get() = if (showAllHobbies) 0 else hobbies.moreCount
}

sealed interface UserPopupAction {
    /** Sends a request, or accepts the one the other user sent - the same call. */
    data object OnSendRequestClick : UserPopupAction
    /** Friend only: opens the chat with them. */
    data object OnMessageClick : UserPopupAction
    /** Friend with a shared phone number only: opens the phone dialer. */
    data object OnCallClick : UserPopupAction
    /** Friend only: opens their chat details. */
    data object OnInfoClick : UserPopupAction
    data object OnDismissClick : UserPopupAction
    /** The "+N" badge: shows every hobby. */
    data object OnShowAllHobbiesClick : UserPopupAction
}
