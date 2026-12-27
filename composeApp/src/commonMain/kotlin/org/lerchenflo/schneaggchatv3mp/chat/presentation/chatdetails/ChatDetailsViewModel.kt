@file:OptIn(ExperimentalCoroutinesApi::class)

package org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails

import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ismoy.imagepickerkmp.extensions.loadBytes
import io.github.ismoy.imagepickerkmp.picker.GalleryPhotoResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.MAX_GROUP_DESCRIPTION_LENGTH
import org.lerchenflo.schneaggchatv3mp.MAX_USER_DESCRIPTION_LENGTH
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.isSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.reportErrorTo
import org.lerchenflo.schneaggchatv3mp.app.domain.sendError
import org.lerchenflo.schneaggchatv3mp.app.launchOnMain
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.chat.domain.isViewableImage
import org.lerchenflo.schneaggchatv3mp.chat.domain.Chat
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatForkInfo
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMember
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMemberAction
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.MembershipState
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.WakeOutcome
import org.lerchenflo.schneaggchatv3mp.chat.domain.toChatListItem
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionRepository
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionType
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.resolveExtensionMembers
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.ExtensionListAction
import org.lerchenflo.schneaggchatv3mp.events.domain.EventRepository
import org.lerchenflo.schneaggchatv3mp.events.domain.statusOf
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.profileTagsFlow
import org.lerchenflo.schneaggchatv3mp.utilities.format.extractLinks
import org.lerchenflo.schneaggchatv3mp.utilities.format.toStringResource
import org.lerchenflo.schneaggchatv3mp.utilities.format.validateName
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.event_friends_invited
import schneaggchatv3mp.composeapp.generated.resources.network_error_no_internet
import schneaggchatv3mp.composeapp.generated.resources.network_error_timeout
import schneaggchatv3mp.composeapp.generated.resources.wake_failed
import schneaggchatv3mp.composeapp.generated.resources.wake_no_devices
import schneaggchatv3mp.composeapp.generated.resources.wake_not_allowed_group
import schneaggchatv3mp.composeapp.generated.resources.wake_not_allowed_user
import schneaggchatv3mp.composeapp.generated.resources.wake_not_friends
import schneaggchatv3mp.composeapp.generated.resources.wake_sent_skipped
import schneaggchatv3mp.composeapp.generated.resources.wake_sent_user
import schneaggchatv3mp.composeapp.generated.resources.wake_sent_users
import kotlin.time.Clock

/**
 * Backs the details of one user or group chat: keeps [state] up to date from the database and
 * handles every [ChatDetailsAction]. Server changes run in the [ApplicationScope], so they finish
 * even when the screen is left right after the tap.
 */
class ChatDetailsViewModel(
    private val errorChannel: ErrorChannel,
    private val chatRepository: ChatRepository,
    private val navigator: Navigator,
    private val userRepository: UserRepository,
    private val userIdentityRepository: UserIdentityRepository,
    private val pictureManager: PictureManager,
    private val eventRepository: EventRepository,
    private val messageRepository: MessageRepository,
    private val chatExtensionRepository: ChatExtensionRepository,
    private val settingsRepository: SettingsRepository,
    private val tagRepository: TagRepository,
    private val applicationScope: ApplicationScope,

    private val chatId: String,
) : ViewModel() {

    private val _state = MutableStateFlow(ChatDetailsState())
    val state = _state.asStateFlow()

    private val isGroupChat: Boolean get() = _state.value.isGroupChat

    /** DIRECT chats: the other user, set once the chat is read. */
    private var partnerUserId: String? = null

    private val ownIdFlow: Flow<String?> = SessionCache.authState
        .map { (it as? SessionCache.AuthState.LoggedIn)?.userId }
        .distinctUntilChanged()

    init {
        ownIdFlow.onEach { ownId -> _state.update { it.copy(ownId = ownId) } }.launchIn(viewModelScope)
        // The chat's type decides what the screen observes. Not stored (deleted meanwhile): stays Loading.
        viewModelScope.launch {
            val chat = chatRepository.getChatById(chatId) ?: return@launch
            observeChat(chat)
        }
    }

    private fun observeChat(chat: Chat) {
        val partnerId = chat.partnerUserId
        partnerUserId = partnerId
        _state.update { it.copy(isGroupChat = chat.type == ChatType.GROUP) }
        chatFlow(chat.type, partnerId).onEach { details -> _state.update { it.copy(chat = details) } }.launchIn(viewModelScope)
        observeCounts()
        observeMapPreview()
        observeExtensions()
        when {
            chat.type == ChatType.GROUP -> observeGroupOnly()
            partnerId != null -> observeTags(partnerId)
        }
    }

    fun onAction(action: ChatDetailsAction) {
        when (action) {
            ChatDetailsAction.OnBackClick -> navigate { navigator.navigateBack() }
            ChatDetailsAction.OnDialogDismiss -> closeDialog()

            ChatDetailsAction.OnGroupSettingsClick -> openDialog(ChatDetailsDialog.GroupSettings)
            ChatDetailsAction.OnNicknameClick -> openDialog(ChatDetailsDialog.Nickname)
            is ChatDetailsAction.OnAddExtensionClick -> openAddExtensionDialog(action.type)
            ChatDetailsAction.OnForkGroupClick -> navigate { navigator.navigate(Route.GroupCreator(forkFromChatId = chatId)) }
            ChatDetailsAction.OnSetGroupTimerClick -> openDialog(ChatDetailsDialog.ExpiryPicker)
            ChatDetailsAction.OnRemoveGroupTimerClick -> openDialog(ChatDetailsDialog.RemoveExpiry)
            ChatDetailsAction.OnWakeClick -> openDialog(ChatDetailsDialog.WakeReason)
            ChatDetailsAction.OnLeaveGroupClick -> openDialog(ChatDetailsDialog.LeaveGroup)
            ChatDetailsAction.OnDeleteGroupClick -> openDialog(ChatDetailsDialog.DeleteGroup)
            ChatDetailsAction.OnDeleteLeftChatClick -> openDialog(ChatDetailsDialog.DeleteLeftChat)
            ChatDetailsAction.OnDeleteEventClick -> openDialog(ChatDetailsDialog.DeleteEvent)
            ChatDetailsAction.OnRemoveFriendClick -> openDialog(ChatDetailsDialog.RemoveFriend)

            ChatDetailsAction.OnEditPictureClick -> openDialog(ChatDetailsDialog.PicturePicker)
            is ChatDetailsAction.OnPicturePicked -> {
                closeDialog()
                updateGroupPicture(action.photo)
            }
            ChatDetailsAction.OnBirthdayClick -> navigate { navigator.navigate(Route.Birthdays) }
            ChatDetailsAction.OnShowAllTagsClick -> openDialog(ChatDetailsDialog.AllTags)
            ChatDetailsAction.OnEditDescriptionClick -> _state.update {
                it.copy(
                    dialog = ChatDetailsDialog.Description,
                    descriptionDraft = TextFieldValue(it.chat.description.orEmpty())
                )
            }
            ChatDetailsAction.OnMapPreviewClick -> openMap()
            ChatDetailsAction.OnConnectedEventClick -> _state.value.connectedEvent?.let { event ->
                navigate { navigator.navigate(Route.EventDetail(eventId = event.id)) }
            }
            is ChatDetailsAction.OnExtensionAction -> onExtensionAction(action.action)
            is ChatDetailsAction.OnSharedContentClick -> navigate {
                navigator.navigate(Route.ChatSharedContent(chatId = chatId, initialTab = action.tab))
            }
            is ChatDetailsAction.OnOpenChat -> navigate {
                navigator.navigate(
                    Route.Chat(chatId = action.chatId),
                    navigationOptions = Navigator.NavigationOptions(exitPreviousScreen = true)
                )
            }
            is ChatDetailsAction.OnChangeAdminStatus -> changeAdminStatus(action.member)
            is ChatDetailsAction.OnRemoveMember -> changeMember(ChatMemberAction.REMOVE_USER, action.memberId)
            is ChatDetailsAction.OnOpenUserPopup -> navigate {
                navigator.navigate(Route.UserPopup(userId = action.userId, name = action.name))
            }

            ChatDetailsAction.OnAddMembersClick -> _state.update {
                it.copy(dialog = ChatDetailsDialog.AddMembers, selectedNewMembers = emptyList(), newMemberSearchTerm = "")
            }
            is ChatDetailsAction.OnNewMemberSearchChange -> _state.update { it.copy(newMemberSearchTerm = action.term) }
            is ChatDetailsAction.OnNewMemberSelected -> selectNewMember(action.item)
            is ChatDetailsAction.OnNewMemberDeselected -> deselectNewMember(action.item)
            ChatDetailsAction.OnAddMembersConfirm -> addSelectedMembers()

            is ChatDetailsAction.OnGroupSettingsConfirm -> saveGroupSettings(action.name, action.description, action.membersCanAdd)
            is ChatDetailsAction.OnNicknameConfirm -> {
                closeDialog()
                partnerUserId?.let { userId ->
                    runOnServer { userRepository.changeUserDetails(userId = userId, newNickName = action.nickname) }
                }
            }
            is ChatDetailsAction.OnDescriptionDraftChange -> _state.update {
                // Cut at the server's limit, else the save fails with 400 (copy keeps the cursor inside the text)
                val maxLength = if (it.isGroupChat) MAX_GROUP_DESCRIPTION_LENGTH else MAX_USER_DESCRIPTION_LENGTH
                it.copy(descriptionDraft = action.value.copy(text = action.value.text.take(maxLength)))
            }
            ChatDetailsAction.OnDescriptionConfirm -> {
                val description = _state.value.descriptionDraft.text
                closeDialog()
                updateDescription(description)
            }
            is ChatDetailsAction.OnWakeConfirm -> {
                closeDialog()
                sendWake(action.reason)
            }
            is ChatDetailsAction.OnGroupTimerConfirm -> {
                closeDialog()
                setGroupExpiry(action.expiresAt)
            }
            ChatDetailsAction.OnRemoveGroupTimerConfirm -> {
                closeDialog()
                setGroupExpiry(null)
            }
            ChatDetailsAction.OnLeaveGroupConfirm -> leaveGroup()
            ChatDetailsAction.OnDeleteGroupConfirm -> deleteGroup()
            ChatDetailsAction.OnDeleteLeftChatConfirm -> deleteLeftChat()
            is ChatDetailsAction.OnDeleteEventConfirm -> detachConnectedEvent(action.deleteGroup, action.deleteEvent)
            ChatDetailsAction.OnRemoveFriendConfirm -> removeFriend()
        }
    }

    // ---- state from the database ------------------------------------------------------------

    /** The partner with the common groups, or the group with its resolved members. */
    private fun chatFlow(type: ChatType, partnerId: String?): Flow<ChatDetailsChat> = when {
        type == ChatType.GROUP -> chatRepository.getChatByIdFlow(chatId).flatMapLatest { group ->
            if (group == null) return@flatMapLatest flowOf(ChatDetailsChat.Loading)
            // The forker may have left the group, so they are looked up next to the members
            val shownUserIds = group.members.map { it.userId } + listOfNotNull(group.forkInfo?.forkedBy)
            userIdentityRepository.observeUsers(shownUserIds).map { identities ->
                ChatDetailsChat.GroupDetails(
                    group = group,
                    members = membersWithUsers(group.members, identities),
                    forkOrigin = group.forkInfo?.let { forkOrigin(it, identities) },
                )
            }
        }
        partnerId == null -> flowOf(ChatDetailsChat.Loading)
        else -> combine(userRepository.getUserByIdFlow(partnerId), ownIdFlow) { user, ownId ->
            if (user == null) return@combine ChatDetailsChat.Loading
            val commonGroups = ownId?.let { chatRepository.getCommonGroupChats(ownId = it, otherUserId = partnerId) }
            ChatDetailsChat.UserDetails(user = user, commonGroups = commonGroups.orEmpty())
        }
    }

    /** The partner's tags for the badge row, shared ones marked against the own user's tags. */
    private fun observeTags(partnerId: String) {
        val ownUser = ownIdFlow.flatMapLatest { ownId ->
            if (ownId == null) flowOf(null) else userRepository.getUserByIdFlow(ownId)
        }
        profileTagsFlow(
            ownerId = partnerId,
            userTags = userRepository.getUserByIdFlow(partnerId).map { it?.tags.orEmpty() },
            viewer = ownUser,
            catalog = tagRepository.getAllTagsFlow(),
            userById = userRepository::getUserByIdFlow,
        )
            .flowOn(Dispatchers.Default)
            .onEach { tags -> _state.update { it.copy(tags = tags) } }
            .launchIn(viewModelScope)
    }

    private suspend fun forkOrigin(forkInfo: ChatForkInfo, identities: Map<String, UserIdentity>) = ForkOrigin(
        parentChatId = forkInfo.parentChatId,
        parentName = forkInfo.parentName,
        forkedBy = identities[forkInfo.forkedBy]?.name ?: UserIdentityName.Unknown,
        parentOnDevice = chatRepository.getChatById(forkInfo.parentChatId) != null,
    )

    private suspend fun membersWithUsers(members: List<ChatMember>, identities: Map<String, UserIdentity>): List<GroupMemberWithUser> =
        members.map { member ->
            GroupMemberWithUser(
                groupMember = member,
                user = userRepository.getUserById(member.userId),
                identity = identities[member.userId] ?: UserIdentity(member.userId, UserIdentityName.Unknown),
            )
        }

    /**
     * How many images, links and messages the chat has shared. Links are counted here rather than
     * in SQL because a link only counts once the regex has found one in the message text -
     * `content LIKE '%http%'` alone would also match a message that just contains the word.
     */
    private fun observeCounts() {
        messageRepository.getImageMessagesForChatFlow(chatId)
            // Same rule as the grid: on the device or still loadable (a tap loads it)
            .map { messages -> messages.count { it.isViewableImage() } }
            .flowOn(Dispatchers.Default)
            .onEach { count -> _state.update { it.copy(sharedImageCount = count) } }
            .launchIn(viewModelScope)
        messageRepository.getLinkCandidateMessagesForChatFlow(chatId)
            .map { messages -> messages.sumOf { extractLinks(it.content).size } }
            .flowOn(Dispatchers.Default)
            .onEach { count -> _state.update { it.copy(sharedLinkCount = count) } }
            .launchIn(viewModelScope)
        messageRepository.getMessageCountForChatFlow(chatId)
            .onEach { count -> _state.update { it.copy(messageCount = count) } }
            .launchIn(viewModelScope)
    }

    /**
     * The map preview: friends who share a valid location (the user, or the group's members) and
     * the group's event when it has a location. Null hides the preview.
     */
    private fun observeMapPreview() {
        combine(
            _state.map { Triple(it.chat, it.connectedEvent, it.ownId) }.distinctUntilChanged(),
            userRepository.onlineFriendIdsFlow,
            settingsRepository.getMapStyleSettingFlow(),
            settingsRepository.getMergeMapUsersFlow(),
        ) { (chat, event, ownId), onlineUserIds, mapStyle, mergeUsers ->
            val users = when (chat) {
                is ChatDetailsChat.UserDetails -> listOf(chat.user)
                is ChatDetailsChat.GroupDetails -> chat.members.mapNotNull { it.user }
                ChatDetailsChat.Loading -> emptyList()
            }.filter { it.id != ownId && it.isLocationValid() }
            val eventWithLocation = event?.takeIf { it.location != null }

            if (users.isEmpty() && eventWithLocation == null) return@combine null
            ChatMapPreviewState(
                users = users,
                onlineUserIds = onlineUserIds,
                event = eventWithLocation,
                ownEventStatus = ownId?.let { eventWithLocation?.statusOf(it) },
                mapStyle = mapStyle,
                mergeUsers = mergeUsers,
            )
        }
            .onEach { preview -> _state.update { it.copy(mapPreview = preview) } }
            .launchIn(viewModelScope)
    }

    /** The chat's extensions, in groups and direct chats; unfinished types stay hidden. */
    private fun observeExtensions() {
        chatExtensionRepository.getExtensionsForChatFlow(chatId)
            .map { extensions -> extensions.filter { it.type.isAvailable } }
            .onEach { extensions -> _state.update { it.copy(chatExtensions = extensions) } }
            .launchIn(viewModelScope)
    }

    /** The group's event and the people that can be added. */
    private fun observeGroupOnly() {
        eventRepository.getEventFlowForChat(chatId)
            .onEach { event -> _state.update { it.copy(connectedEvent = event) } }
            .launchIn(viewModelScope)
        observeAvailableNewMembers()
    }

    /**
     * Friends who aren't in the group yet, and the other groups: picking a group adds its member
     * friends instead of the group itself.
     */
    private fun observeAvailableNewMembers() {
        val searchTerm = _state.map { it.newMemberSearchTerm }.distinctUntilChanged()
        combine(
            searchTerm.flatMapLatest { term -> userRepository.getFriendsFlow(term) },
            chatRepository.getAllChatsFlow(),
            searchTerm,
            eventRepository.getEventChatIdsFlow(),
        ) { friends, allChats, term, eventChatIds ->
            val group = allChats.find { it.id == chatId }
            val currentMemberIds = group?.members.orEmpty().map { it.userId }.toSet()
            val availableFriends = friends.filter { it.id !in currentMemberIds }.map { it.toChatListItem() }
            val availableFriendIds = availableFriends.map { it.id }.toSet()
            val otherGroups = allChats.filter {
                it.id != chatId && it.type == ChatType.GROUP && it.membershipState == MembershipState.ACTIVE &&
                    it.name.contains(term, ignoreCase = true)
            }

            val memberIdsByGroup = otherGroups.associate { other ->
                other.id to other.members.map { it.userId }.filter { it in availableFriendIds }.toSet()
            }
            val available = otherGroups.map { it.toChatListItem(hasEvent = it.id in eventChatIds) } + availableFriends
            available to memberIdsByGroup
        }
            .onEach { (available, memberIdsByGroup) ->
                _state.update { it.copy(availableNewMembers = available, newMemberIdsByGroup = memberIdsByGroup) }
            }
            .launchIn(viewModelScope)
    }

    // ---- actions ----------------------------------------------------------------------------

    private fun openDialog(dialog: ChatDetailsDialog) = _state.update { it.copy(dialog = dialog, groupNameError = null) }

    private fun openAddExtensionDialog(type: ChatExtensionType) {
        viewModelScope.launch {
            val members = resolveExtensionMembers(
                userIds = chatRepository.getChatMembers(chatId).map { it.userId },
                userIdentityRepository = userIdentityRepository,
                ownId = _state.value.ownId,
            )
            openDialog(ChatDetailsDialog.AddExtension(type, members))
        }
    }

    private fun closeDialog() = _state.update { it.copy(dialog = null, groupNameError = null) }

    private fun navigate(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    /** Runs a server change that must finish even when the screen is left; failures go to the error popup. */
    private fun runOnServer(block: suspend () -> DataResult<*, DataError>) {
        applicationScope.launchOnMain { block().reportErrorTo(errorChannel) }
    }

    private fun goToChatList() = navigate {
        navigator.navigate(Route.ChatSelector, navigationOptions = Navigator.NavigationOptions(exitAllPreviousScreens = true))
    }

    private fun selectNewMember(item: ChatListItem) = _state.update { state ->
        val added = if (item.type == ChatType.GROUP) {
            val memberIds = state.newMemberIdsByGroup[item.id].orEmpty()
            state.availableNewMembers.filter { it.type != ChatType.GROUP && it.id in memberIds }
        } else {
            listOf(item)
        }
        state.copy(selectedNewMembers = (state.selectedNewMembers + added).distinctBy { it.id })
    }

    private fun deselectNewMember(item: ChatListItem) = _state.update { state ->
        val removedIds = if (item.type == ChatType.GROUP) state.newMemberIdsByGroup[item.id].orEmpty() else setOf(item.id)
        state.copy(selectedNewMembers = state.selectedNewMembers.filterNot { it.id in removedIds })
    }

    /**
     * One request with only what differs from the stored group (the server rejects admin fields
     * from a non-admin, even unchanged ones). A rejected name keeps the popup open with its error.
     */
    private fun saveGroupSettings(name: String, description: String, membersCanAdd: Boolean) {
        val error = validateName(name)?.let { UiText.StringResourceText(it.toStringResource()) }
        if (error != null) {
            _state.update { it.copy(groupNameError = error) }
            return
        }
        closeDialog()
        applicationScope.launchOnMain {
            val group = chatRepository.getChatById(chatId) ?: return@launchOnMain
            val changedName = name.takeIf { it != group.name }
            val changedDescription = description.takeIf { it != group.description }
            val changedMembersCanAdd = membersCanAdd.takeIf { it != group.membersCanAdd }
            if (changedName == null && changedDescription == null && changedMembersCanAdd == null) return@launchOnMain

            chatRepository.changeGroupSettings(
                chatId = chatId,
                name = changedName,
                description = changedDescription,
                membersCanAdd = changedMembersCanAdd,
            ).reportErrorTo(errorChannel)
        }
    }

    private fun updateDescription(description: String) {
        val partnerId = partnerUserId
        when {
            isGroupChat -> runOnServer { chatRepository.changeGroupSettings(chatId = chatId, description = description) }
            partnerId != null -> runOnServer {
                userRepository.changeUserDetails(newStatus = null, newDescription = description, userId = partnerId)
            }
        }
    }

    private fun changeAdminStatus(member: ChatMember) = runOnServer {
        chatRepository.changeGroupMembers(
            action = if (member.admin) ChatMemberAction.REMOVE_ADMIN else ChatMemberAction.MAKE_ADMIN,
            memberId = member.userId,
            chatId = member.chatId
        )
    }

    /** Adds the picked friends; a non-admin's add in an event group only invites them, so that gets its own confirmation. */
    private fun addSelectedMembers() {
        val selected = _state.value.selectedNewMembers
        val invitesOnly = _state.value.addInvitesToEvent
        closeDialog()
        applicationScope.launchOnMain {
            val allSent = selected.map { member ->
                chatRepository.changeGroupMembers(action = ChatMemberAction.ADD_USER, memberId = member.id, chatId = chatId)
                    .reportErrorTo(errorChannel)
                    .isSuccess
            }.all { it }
            if (invitesOnly && allSent) SnackbarManager.showMessage(getString(Res.string.event_friends_invited))
        }
    }

    private fun changeMember(action: ChatMemberAction, memberId: String) = runOnServer {
        chatRepository.changeGroupMembers(action = action, memberId = memberId, chatId = chatId)
    }

    /** Set, move or clear (null) the group's delete timer. Admins only - the server rejects anyone else. */
    private fun setGroupExpiry(expiresAt: Long?) = runOnServer { chatRepository.changeGroupExpiry(chatId, expiresAt) }

    private fun leaveGroup() {
        closeDialog()
        val ownId = _state.value.ownId ?: return
        changeMember(ChatMemberAction.REMOVE_USER, ownId)
        goToChatList()
    }

    /** Deletes the group for every member. Admins only - the server rejects anyone else. */
    private fun deleteGroup() {
        closeDialog()
        applicationScope.launchOnMain {
            if (chatRepository.deleteGroup(chatId).reportErrorTo(errorChannel).isSuccess) goToChatList()
        }
    }

    /** Only on this device: the group is gone from the list, the other members keep it. */
    private fun deleteLeftChat() {
        closeDialog()
        applicationScope.launchOnMain {
            chatRepository.deleteLeftChat(chatId)
            goToChatList()
        }
    }

    private fun removeFriend() {
        closeDialog()
        val partnerId = partnerUserId ?: return
        applicationScope.launchOnMain {
            if (userRepository.removeFriend(partnerId).reportErrorTo(errorChannel).isSuccess) goToChatList()
        }
    }

    private fun detachConnectedEvent(deleteGroup: Boolean, deleteEvent: Boolean) {
        closeDialog()
        val eventId = _state.value.connectedEvent?.id ?: return
        runOnServer {
            eventRepository.detachEvent(eventId = eventId, chatId = chatId, deleteGroup = deleteGroup, deleteEvent = deleteEvent)
        }
    }

    private fun updateGroupPicture(photo: GalleryPhotoResult) {
        applicationScope.launchOnMain {
            val picture = pictureManager.downscaleImage(photo.loadBytes())
            // The new picture shows by itself once it is downloaded again (stored under a new name)
            chatRepository.changeGroupProfilePic(chatId = chatId, newPic = picture).reportErrorTo(errorChannel)
        }
    }

    /** Opens the Schneaggmap on the user, or for a group with every shown pin in view. */
    private fun openMap() {
        val preview = _state.value.mapPreview ?: return
        navigate {
            navigator.navigate(
                Route.Schneaggmap(
                    focusArea = if (isGroupChat) preview.focus else emptyList(),
                    focusUserId = partnerUserId.takeUnless { isGroupChat },
                    openRequestId = Clock.System.now().toEpochMilliseconds(),
                )
            )
        }
    }

    private fun onExtensionAction(action: ExtensionListAction) {
        when (action) {
            is ExtensionListAction.OnExtensionClick -> navigate {
                navigator.navigate(Route.ChatExtension(extensionId = action.extensionId))
            }
            is ExtensionListAction.OnCreateExtension -> {
                closeDialog()
                applicationScope.launchOnMain {
                    chatExtensionRepository.createExtension(
                        chatId = chatId,
                        type = action.type,
                        title = action.title,
                        settings = action.settings,
                    ).reportErrorTo(errorChannel).onSuccess { extensionId ->
                        // Don't pull the user back here when the screen was left meanwhile
                        if (viewModelScope.isActive) {
                            navigator.navigate(Route.ChatExtension(extensionId = extensionId))
                        }
                    }
                }
            }
        }
    }

    /**
     * Ask the server to wake this chat's user or group. The server filters out everyone who has
     * not allowed us, so the outcome is reported back rather than silently swallowed - otherwise
     * a wake nobody permitted would look identical to one that worked.
     */
    private fun sendWake(reason: String) {
        val chatName = _state.value.chat.name
        applicationScope.launchOnMain {
            val response = when (val result = userRepository.sendWake(chatId = chatId, reason = reason)) {
                is DataResult.Success -> result.data
                is DataResult.Error -> {
                    // The server rejects waking a non-friend outright (403) instead of reporting an outcome
                    val message = when (result.error) {
                        is DataError.Forbidden -> Res.string.wake_not_friends
                        is DataError.NoInternetConnection -> Res.string.network_error_no_internet
                        is DataError.NetworkTimeout -> Res.string.network_error_timeout
                        else -> Res.string.wake_failed
                    }
                    errorChannel.sendError(UiText.StringResourceText(message))
                    return@launchOnMain
                }
            }

            when (response.outcome) {
                WakeOutcome.WOKEN -> {
                    val base = if (isGroupChat) {
                        getString(Res.string.wake_sent_users, response.userCount, response.deviceCount)
                    } else {
                        getString(Res.string.wake_sent_user, chatName, response.deviceCount)
                    }
                    SnackbarManager.showMessage(
                        if (response.skippedCount > 0) getString(Res.string.wake_sent_skipped, base, response.skippedCount) else base
                    )
                }
                WakeOutcome.NOT_ALLOWED -> errorChannel.sendError(
                    if (isGroupChat) UiText.StringResourceText(Res.string.wake_not_allowed_group)
                    else UiText.StringResourceText(Res.string.wake_not_allowed_user, arrayOf(chatName))
                )
                WakeOutcome.NO_DEVICES -> errorChannel.sendError(
                    UiText.StringResourceText(Res.string.wake_no_devices, arrayOf(chatName))
                )
            }
        }
    }
}
