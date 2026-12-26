package org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails

import androidx.compose.ui.text.input.TextFieldValue
import io.github.ismoy.imagepickerkmp.picker.GalleryPhotoResult
import org.jetbrains.compose.resources.StringResource
import org.lerchenflo.schneaggchatv3mp.chat.domain.Chat
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMember
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendshipStatus
import org.lerchenflo.schneaggchatv3mp.chat.domain.MembershipState
import org.lerchenflo.schneaggchatv3mp.chat.domain.User
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.chat.domain.canAddMembers
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails.sharedcontent.SharedContentTab
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtension
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionType
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.ExtensionMemberUi
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.ExtensionListAction
import org.lerchenflo.schneaggchatv3mp.events.domain.Event
import org.lerchenflo.schneaggchatv3mp.tags.domain.ProfileTags
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.event_group_add_info_admin
import schneaggchatv3mp.composeapp.generated.resources.event_group_add_info_creator
import schneaggchatv3mp.composeapp.generated.resources.event_group_add_info_member

data class GroupMemberWithUser(
    val groupMember: ChatMember,
    // Null when the member is not in the users table (not a friend or request)
    val user: User?,
    val identity: UserIdentity,
)

/** Where a forked group comes from, as the screen shows it. */
data class ForkOrigin(
    val parentChatId: String,
    val parentName: String,
    val forkedBy: UserIdentityName,
    /** False: the own user was never in the parent, or it was deleted. */
    val parentOnDevice: Boolean,
)

/** The chat the screen shows: the enriched user or group, or Loading until it is read. */
sealed interface ChatDetailsChat {
    val name: String
    val profilePictureUrl: String
    val description: String?
    val status: String?

    data object Loading : ChatDetailsChat {
        override val name: String = ""
        override val profilePictureUrl: String = ""
        override val description: String? = null
        override val status: String? = null
    }

    data class UserDetails(
        val user: User,
        val commonGroups: List<Chat> = emptyList()
    ) : ChatDetailsChat {
        override val name: String get() = user.name
        override val profilePictureUrl: String get() = user.profilePictureUrl
        override val description: String? get() = user.description
        override val status: String? get() = user.status
    }

    data class GroupDetails(
        val group: Chat,
        val members: List<GroupMemberWithUser> = emptyList(),
        /** Null: not a fork. */
        val forkOrigin: ForkOrigin? = null,
    ) : ChatDetailsChat {
        override val name: String get() = group.name
        override val profilePictureUrl: String get() = group.profilePictureUrl
        override val description: String get() = group.description
        override val status: String? get() = null
    }
}

/** The one dialog the screen shows at a time. */
sealed interface ChatDetailsDialog {
    data object GroupSettings : ChatDetailsDialog
    data object Nickname : ChatDetailsDialog
    data object Description : ChatDetailsDialog
    data object WakeReason : ChatDetailsDialog
    data object PicturePicker : ChatDetailsDialog
    data object ExpiryPicker : ChatDetailsDialog
    data object RemoveExpiry : ChatDetailsDialog
    data object AddMembers : ChatDetailsDialog
    data class AddExtension(val type: ChatExtensionType, val members: List<ExtensionMemberUi>) : ChatDetailsDialog
    data object LeaveGroup : ChatDetailsDialog
    data object DeleteGroup : ChatDetailsDialog
    data object DeleteLeftChat : ChatDetailsDialog
    data object DeleteEvent : ChatDetailsDialog
    data object RemoveFriend : ChatDetailsDialog
    data object AllTags : ChatDetailsDialog
}

data class ChatDetailsState(
    /** From the stored chat's type; false until it is read. */
    val isGroupChat: Boolean = false,
    /** Null until the session is known (autologin may still run when the screen opens). */
    val ownId: String? = null,
    val chat: ChatDetailsChat = ChatDetailsChat.Loading,
    /** The event this group was created for, if any. */
    val connectedEvent: Event? = null,
    /** Null hides the map preview. */
    val mapPreview: ChatMapPreviewState? = null,
    val sharedImageCount: Int = 0,
    val sharedLinkCount: Int = 0,
    val messageCount: Int = 0,
    val chatExtensions: List<ChatExtension> = emptyList(),
    val dialog: ChatDetailsDialog? = null,
    val groupNameError: UiText? = null,
    val descriptionDraft: TextFieldValue = TextFieldValue(""),
    val newMemberSearchTerm: String = "",
    /** Friends and other groups that can be picked to add to the group; a group stands for its member friends. */
    val availableNewMembers: List<ChatListItem> = emptyList(),
    /** For each group in [availableNewMembers]: the ids of its member friends in that list. */
    val newMemberIdsByGroup: Map<String, Set<String>> = emptyMap(),
    val selectedNewMembers: List<ChatListItem> = emptyList(),
    /** The user's tags (empty for groups, or when hidden by their privacy setting). */
    val tags: ProfileTags = ProfileTags(),
) {
    val groupDetails: ChatDetailsChat.GroupDetails? get() = chat as? ChatDetailsChat.GroupDetails
    val userDetails: ChatDetailsChat.UserDetails? get() = chat as? ChatDetailsChat.UserDetails

    /** A group the own user left or was removed from: read-only, only "Delete chat". */
    val isLeft: Boolean get() = groupDetails?.group?.membershipState == MembershipState.LEFT

    /**
     * Extensions can be added in a group the own user is still in, or in a direct chat with a
     * friend; any other direct chat is read-only (the server refuses with 403 CHAT_NOT_FRIENDS).
     */
    val canAddExtension: Boolean
        get() = if (isGroupChat) !isLeft else (chat as? ChatDetailsChat.UserDetails)?.user?.friendshipStatus == FriendshipStatus.ACCEPTED

    val canWakeFriend: Boolean get() = userDetails?.user?.canWakeThisFriend == true

    val iAmAdmin: Boolean
        get() = !isLeft && groupDetails?.members.orEmpty().any { it.groupMember.userId == ownId && it.groupMember.admin }

    val groupExpiresAt: Long? get() = groupDetails?.group?.expiresAt

    val canAddMembers: Boolean get() = !isLeft && ownId != null && groupDetails?.group?.canAddMembers(ownId) == true

    /** A non-admin's add in an event group only invites the friend to the event; they join the group on accept. */
    val addInvitesToEvent: Boolean get() = !iAmAdmin && connectedEvent != null

    val isEventCreator: Boolean get() = ownId != null && connectedEvent?.creatorId == ownId

    /** In an event group: whether adding somebody invites them or puts them in at once. Null in any other group. */
    val addMembersInfo: StringResource?
        get() = when {
            connectedEvent == null -> null
            addInvitesToEvent -> Res.string.event_group_add_info_member
            isEventCreator -> Res.string.event_group_add_info_creator
            else -> Res.string.event_group_add_info_admin
        }

    /** True for a picked friend, or a group whose member friends are all picked. */
    fun isNewMemberSelected(item: ChatListItem): Boolean {
        val selectedIds = selectedNewMembers.map { it.id }.toSet()
        if (item.type != ChatType.GROUP) return item.id in selectedIds
        val memberIds = newMemberIdsByGroup[item.id].orEmpty()
        return memberIds.isNotEmpty() && memberIds.all { it in selectedIds }
    }
}

sealed interface ChatDetailsAction {
    data object OnBackClick : ChatDetailsAction
    data object OnDialogDismiss : ChatDetailsAction

    // ⋮ menu
    data object OnGroupSettingsClick : ChatDetailsAction
    data object OnNicknameClick : ChatDetailsAction
    data class OnAddExtensionClick(val type: ChatExtensionType) : ChatDetailsAction
    data object OnForkGroupClick : ChatDetailsAction
    data object OnSetGroupTimerClick : ChatDetailsAction
    data object OnRemoveGroupTimerClick : ChatDetailsAction
    data object OnWakeClick : ChatDetailsAction
    data object OnLeaveGroupClick : ChatDetailsAction
    data object OnDeleteGroupClick : ChatDetailsAction
    data object OnDeleteLeftChatClick : ChatDetailsAction
    data object OnDeleteEventClick : ChatDetailsAction
    data object OnRemoveFriendClick : ChatDetailsAction

    // Page
    data object OnEditPictureClick : ChatDetailsAction
    data class OnPicturePicked(val photo: GalleryPhotoResult) : ChatDetailsAction
    data object OnBirthdayClick : ChatDetailsAction
    data object OnShowAllTagsClick : ChatDetailsAction
    data object OnEditDescriptionClick : ChatDetailsAction
    data object OnMapPreviewClick : ChatDetailsAction
    data object OnConnectedEventClick : ChatDetailsAction
    data class OnExtensionAction(val action: ExtensionListAction) : ChatDetailsAction
    data class OnSharedContentClick(val tab: SharedContentTab) : ChatDetailsAction
    data class OnOpenChat(val chatId: String) : ChatDetailsAction
    data class OnChangeAdminStatus(val member: ChatMember) : ChatDetailsAction
    data class OnRemoveMember(val memberId: String) : ChatDetailsAction
    data class OnOpenUserPopup(val userId: String, val name: String) : ChatDetailsAction

    // Add members popup
    data object OnAddMembersClick : ChatDetailsAction
    data class OnNewMemberSearchChange(val term: String) : ChatDetailsAction
    data class OnNewMemberSelected(val item: ChatListItem) : ChatDetailsAction
    data class OnNewMemberDeselected(val item: ChatListItem) : ChatDetailsAction
    data object OnAddMembersConfirm : ChatDetailsAction

    // Dialog confirmations
    /** Name, description and members-can-add of the group settings popup; only changed values go to the server. */
    data class OnGroupSettingsConfirm(val name: String, val description: String, val membersCanAdd: Boolean) : ChatDetailsAction
    /** An empty nickname removes it. */
    data class OnNicknameConfirm(val nickname: String) : ChatDetailsAction
    data class OnDescriptionDraftChange(val value: TextFieldValue) : ChatDetailsAction
    data object OnDescriptionConfirm : ChatDetailsAction
    data class OnWakeConfirm(val reason: String) : ChatDetailsAction
    data class OnGroupTimerConfirm(val expiresAt: Long) : ChatDetailsAction
    data object OnRemoveGroupTimerConfirm : ChatDetailsAction
    data object OnLeaveGroupConfirm : ChatDetailsAction
    data object OnDeleteGroupConfirm : ChatDetailsAction
    data object OnDeleteLeftChatConfirm : ChatDetailsAction
    data class OnDeleteEventConfirm(val deleteGroup: Boolean, val deleteEvent: Boolean) : ChatDetailsAction
    data object OnRemoveFriendConfirm : ChatDetailsAction
}
