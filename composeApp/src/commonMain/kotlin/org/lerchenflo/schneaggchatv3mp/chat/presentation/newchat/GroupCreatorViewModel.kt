@file:OptIn(ExperimentalCoroutinesApi::class)

package org.lerchenflo.schneaggchatv3mp.chat.presentation.newchat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ismoy.imagepickerkmp.extensions.loadBytes
import io.github.ismoy.imagepickerkmp.picker.GalleryPhotoResult
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.GROUPPROFILEPICTURE_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncCoordinator
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.reportErrorTo
import org.lerchenflo.schneaggchatv3mp.app.domain.sendError
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.chat.domain.Chat
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.HistoryVisibility
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatselector.ChatFilter
import org.lerchenflo.schneaggchatv3mp.login.presentation.signup.InputfieldState
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.userIdentityNameText
import org.lerchenflo.schneaggchatv3mp.utilities.format.forkGroupName
import org.lerchenflo.schneaggchatv3mp.utilities.format.toStringResource
import org.lerchenflo.schneaggchatv3mp.utilities.format.validateName
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager

/** The steps of group creation, in the order they are shown. */
enum class GroupCreatorStep { MEMBERS, DETAILS, PICTURE }

data class GroupCreatorState(
    val searchterm: String,

    val groupname: InputfieldState = InputfieldState(),
    val groupdescription: InputfieldState = InputfieldState(),

    val profilepic : ByteArray?,

    val availableUsers: List<ChatListItem>,
    val selectedUsers: List<ChatListItem>,

    val creationPermitted : Boolean,

    val membersCanAdd: Boolean = false,

    val isLoading: Boolean = false

) {
    fun valid() : Boolean = GroupCreatorStep.entries.all { canContinue(it) }

    /** Ticked by user, not by whole row: a row changes while picking (new message, online state). */
    fun isSelected(member: ChatListItem): Boolean =
        selectedUsers.any { it.partnerUserId == member.partnerUserId }

    /** Whether the user may go on from [step]; the button stays greyed out until then. */
    fun canContinue(step: GroupCreatorStep): Boolean = when (step) {
        GroupCreatorStep.MEMBERS -> selectedUsers.size >= 2
        GroupCreatorStep.DETAILS -> validateName(groupname.text) == null
        GroupCreatorStep.PICTURE -> profilepic != null
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as GroupCreatorState

        if (creationPermitted != other.creationPermitted) return false
        if (isLoading != other.isLoading) return false
        if (membersCanAdd != other.membersCanAdd) return false
        if (searchterm != other.searchterm) return false
        if (groupname != other.groupname) return false
        if (groupdescription != other.groupdescription) return false
        if (!profilepic.contentEquals(other.profilepic)) return false
        if (availableUsers != other.availableUsers) return false
        if (selectedUsers != other.selectedUsers) return false

        return true
    }

    override fun hashCode(): Int {
        var result = creationPermitted.hashCode()
        result = 31 * result + isLoading.hashCode()
        result = 31 * result + membersCanAdd.hashCode()
        result = 31 * result + searchterm.hashCode()
        result = 31 * result + groupname.hashCode()
        result = 31 * result + groupdescription.hashCode()
        result = 31 * result + (profilepic?.contentHashCode() ?: 0)
        result = 31 * result + availableUsers.hashCode()
        result = 31 * result + selectedUsers.hashCode()
        return result
    }
}


sealed interface GroupCreatorAction {
    data class updateSearchterm(val newValue: String) : GroupCreatorAction
    data class updateGroupname(val newValue: String) : GroupCreatorAction
    data class updateGroupdescription(val newValue: String) : GroupCreatorAction
    data class updateProfilePic(val profilePicUri: GalleryPhotoResult) : GroupCreatorAction
    data class updateMembersCanAdd(val membersCanAdd: Boolean) : GroupCreatorAction

    data class addGroupMember(val member: ChatListItem) : GroupCreatorAction
    data class removeGroupMember(val member: ChatListItem) : GroupCreatorAction

    data object createGroup : GroupCreatorAction
    data object navigateBack: GroupCreatorAction


}

/** [forkFromChatId] set: fork mode. The group is a fork of that GROUP chat, only its members can be picked. */
class GroupCreatorViewModel (
    private val errorChannel: ErrorChannel,
    private val dataSyncCoordinator: DataSyncCoordinator,
    private val chatListRepository: ChatListRepository,
    private val chatRepository: ChatRepository,
    private val userIdentityRepository: UserIdentityRepository,
    private val pictureManager: PictureManager,

    private val navigator: Navigator,
    private val forkFromChatId: String?,
): ViewModel() {

    var state by mutableStateOf(GroupCreatorState(
        searchterm = "",
        groupname = InputfieldState(),
        groupdescription = InputfieldState(),
        profilepic = null,
        availableUsers = emptyList(),
        selectedUsers = emptyList(),
        creationPermitted = false,
        isLoading = false
    ))
        private set


    private val _searchTermFlow = MutableStateFlow("")


    init {
        if (forkFromChatId == null) observeFriends() else startFork(forkFromChatId)
    }

    private fun observeFriends() {
        viewModelScope.launch {

            combine(_searchTermFlow, SessionCache.authState) { searchTerm, authState ->
                searchTerm to authState
            }
                .flatMapLatest { (searchTerm, authState) ->
                    val loggedIn = authState as? SessionCache.AuthState.LoggedIn
                        ?: return@flatMapLatest flowOf(emptyList())

                    chatListRepository.getChatSelectorFlow(
                        searchTerm = searchTerm,
                        userId = loggedIn.userId,
                        filter = ChatFilter.NONE
                    )
                }
                .map { chats ->
                    chats.filter { it.type == ChatType.DIRECT }
                }
                .collect { filteredUsers ->
                    state = state.copy(availableUsers = filteredUsers)
                }
        }
    }

    private fun startFork(parentChatId: String) {
        viewModelScope.launch {
            val ownId = SessionCache.ownUserIdFlow.filterNotNull().first()
            val parent = chatRepository.getChatById(parentChatId)
            if (parent == null) {
                errorChannel.sendError(DataError.NotFound())
                navigator.navigateBack()
                return@launch
            }

            prefillFromParent(parent)
            observeParentMembers(memberIds = parent.members.map { it.userId } - ownId)
        }
    }

    private suspend fun prefillFromParent(parent: Chat) {
        // Null when the picture is not on this device: the user picks one, as for a new group
        val parentPicture = pictureManager.loadPictureFromStorage(parent.id + GROUPPROFILEPICTURE_FILE_NAME)
        state = state.copy(
            groupname = InputfieldState(text = forkGroupName(parent.name)),
            profilepic = parentPicture,
        )
    }

    /** Lists the parent's members, friends or not. All start ticked; later name or picture updates keep the ticks. */
    private suspend fun observeParentMembers(memberIds: List<String>) {
        val nameText = userIdentityNameText()
        val memberRows = userIdentityRepository.observeUsers(memberIds).map { users ->
            users.values
                .map { user ->
                    ChatListItem(
                        id = user.userId,
                        type = ChatType.DIRECT,
                        partnerUserId = user.userId,
                        name = nameText(user.name),
                        profilePictureUrl = user.profilePictureUrl,
                    )
                }
                .sortedBy { it.name.lowercase() }
        }

        val allMembers = memberRows.first()
        state = state.copy(selectedUsers = allMembers)
        combine(memberRows, _searchTermFlow) { members, searchTerm -> members to searchTerm }
            .collect { (members, searchTerm) ->
                val tickedIds = state.selectedUsers.map { it.id }
                state = state.copy(
                    availableUsers = members.filter { it.name.contains(searchTerm.trim(), ignoreCase = true) },
                    selectedUsers = members.filter { it.id in tickedIds },
                )
                updateCreationPermitted()
            }
    }



    fun onAction(action: GroupCreatorAction) {
        // State is written synchronously, so the next action (e.g. tapping create) always sees it.
        // Only the error text and the picture load suspend; they write their result afterwards.
        when (action) {
            is GroupCreatorAction.updateGroupdescription -> {
                state = state.copy(
                    groupdescription = state.groupdescription.copy(
                        text = action.newValue,
                    )
                )
            }
            is GroupCreatorAction.updateGroupname -> {
                val newtext = action.newValue
                state = state.copy(
                    groupname = state.groupname.copy(
                        text = newtext
                    )
                )
                viewModelScope.launch {
                    val errorMessage = validateName(newtext)?.let { getString(it.toStringResource()) }
                    // Typed on meanwhile: that newer name's own coroutine sets its error text
                    if (state.groupname.text != newtext) return@launch
                    state = state.copy(
                        groupname = state.groupname.copy(
                            errorMessage = errorMessage
                        )
                    )
                }
            }
            is GroupCreatorAction.updateSearchterm -> {
                state = state.copy(
                    searchterm = action.newValue
                )
                _searchTermFlow.value = action.newValue
            }
            is GroupCreatorAction.updateProfilePic -> {
                viewModelScope.launch {
                    val bytearray = action.profilePicUri
                        .loadBytes()

                    println("Unscaled image size: ${bytearray.size}")

                    val downscaledimage = pictureManager.downscaleImage(bytearray)

                    println("Downscaled image size: ${downscaledimage.size}")

                    state = state.copy(
                        profilepic = downscaledimage
                    )
                    updateCreationPermitted()
                }
            }

            is GroupCreatorAction.updateMembersCanAdd -> {
                state = state.copy(membersCanAdd = action.membersCanAdd)
            }

            is GroupCreatorAction.addGroupMember -> {
                if (!state.isSelected(action.member)) {
                    state = state.copy(
                        selectedUsers = state.selectedUsers + action.member
                    )
                }
            }
            is GroupCreatorAction.removeGroupMember -> {
                state = state.copy(
                    selectedUsers = state.selectedUsers.filterNot { it.partnerUserId == action.member.partnerUserId }
                )
            }
            GroupCreatorAction.createGroup -> {
                onCreateGroup()
            }

            GroupCreatorAction.navigateBack -> {
                onBackClick()
            }
        }

        updateCreationPermitted()
    }

    private fun updateCreationPermitted() {
        state = state.copy(
            creationPermitted = state.valid()
        )
    }


    fun onCreateGroup() {

        if (!state.valid()) return

        viewModelScope.launch {
            // Guard set synchronously, before any suspend call, so a second
            // near-simultaneous tap can't slip through while this coroutine is
            // still suspended inside createGroup() below.
            if (state.isLoading) return@launch
            state = state.copy(isLoading = true)

            try {
                chatRepository.createGroup(
                    name = state.groupname.text,
                    description = state.groupdescription.text,
                    // The picked rows are DIRECT chats (fork: plain user rows): the members are their partners
                    memberIds = state.selectedUsers.mapNotNull { member -> member.partnerUserId },
                    profilePic = state.profilepic!!,
                    membersCanAdd = state.membersCanAdd,
                    // The server default until the creator can pick it (phase 2c)
                    historyVisibility = HistoryVisibility.SINCE_JOIN,
                    forkedFromChatId = forkFromChatId,
                ).reportErrorTo(errorChannel).onSuccess { groupId ->
                    println("Group created: groupid: $groupId")

                    //Launch sync. UNDISPATCHED: it is started before the navigation below can clear
                    //this ViewModel; it then runs in the app-wide scope (plan R2).
                    viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
                        dataSyncCoordinator.dataSync(reason = "groupCreated")
                    }

                    //Navigate directly into the new group chat, keeping only the chat selector below it
                    navigator.navigate(
                        Route.Chat(chatId = groupId),
                        navigationOptions = Navigator.NavigationOptions(removeAllExceptByRoute = Route.ChatSelector)
                    )
                }
            } finally {
                state = state.copy(isLoading = false)
            }
        }
    }


    fun onBackClick(){
        viewModelScope.launch {
            navigator.navigateBack()
        }
    }

}
