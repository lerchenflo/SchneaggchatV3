@file:OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)

package org.lerchenflo.schneaggchatv3mp.chat.presentation.newchat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.getOrNull
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.reportErrorTo
import org.lerchenflo.schneaggchatv3mp.app.domain.reportLastingErrorTo
import org.lerchenflo.schneaggchatv3mp.app.launchOnMain
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.app.navigation.directChatRoute
import org.lerchenflo.schneaggchatv3mp.chat.domain.AvailableUser
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendRequestState
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendshipStatus
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.commonGroupNamesByUser
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.ProfileTag
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLimits
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagPickerContent
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagPickerInput
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.UserTag
import org.lerchenflo.schneaggchatv3mp.tags.domain.idsAtOrBelow
import org.lerchenflo.schneaggchatv3mp.tags.domain.searchTagFilterOptions
import org.lerchenflo.schneaggchatv3mp.tags.domain.sharedWithFirst
import org.lerchenflo.schneaggchatv3mp.tags.domain.tagFilterGroups
import org.lerchenflo.schneaggchatv3mp.tags.domain.tagPickerContent
import org.lerchenflo.schneaggchatv3mp.tags.domain.toProfileTags
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import org.lerchenflo.schneaggchatv3mp.utilities.device.ShareUtils
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.NotificationManager
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.Notifier
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.copied_to_clipboard
import schneaggchatv3mp.composeapp.generated.resources.invitation_text
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private val SEARCH_DEBOUNCE = 300.milliseconds

/** The server's last answer; [isSearch]: asked with a search term or a tag filter. */
private data class LoadedUsers(
    val users: List<AvailableUser> = emptyList(),
    val isSearch: Boolean = false,
)

/** The people to send a request to, in the order they are shown. */
data class NewChatResults(
    /** Members of the own groups, above everyone else. Empty in a search: there they rank like the others. */
    val fromGroups: List<AvailableUser> = emptyList(),
    val others: List<AvailableUser> = emptyList(),
)

class NewChatViewModel (
    private val errorChannel: ErrorChannel,
    private val appVersion: AppVersion,
    private val chatListRepository: ChatListRepository,
    private val chatRepository: ChatRepository,
    private val userRepository: UserRepository,
    private val navigator: Navigator,
    private val loggingRepository: Logger,
    private val shareUtils: ShareUtils,
    private val settingsRepository: SettingsRepository,
    private val notifier: Notifier,
    private val applicationScope: ApplicationScope,
    private val tagRepository: TagRepository,
    initialSearchText: String,
): ViewModel() {

    private val _searchTerm = MutableStateFlow(initialSearchText)
    val searchterm: StateFlow<String> = _searchTerm.asStateFlow()

    fun updateSearchterm(newValue: String) {
        _searchTerm.value = newValue
    }

    // Tag filter (user, 2026-12-03): any tags or whole groups, OR within a group and AND across
    // groups, applied by the server; finds e.g. people who ski and look for a sports partner.
    // The own tags are the quick picks. Separate from the chat selector's tag filter.
    private val _tagFilterIds = MutableStateFlow<List<String>>(emptyList())

    /** Set while the picker is open: language (it sorts by name), search and open tab. */
    private val _tagPickerInput = MutableStateFlow<TagPickerInput?>(null)

    private val tagCatalog: StateFlow<List<Tag>> = tagRepository.getAllTagsFlow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val ownTags: StateFlow<List<UserTag>> = SessionCache.authState
        .flatMapLatest { authState ->
            val ownId = (authState as? SessionCache.AuthState.LoggedIn)?.userId
            if (ownId == null) flowOf(null) else userRepository.getUserByIdFlow(ownId)
        }
        .map { it?.tags.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The active tag filters, one list per tag group; empty when there are none. */
    val tagFilterGroups: StateFlow<List<List<Tag>>> = combine(_tagFilterIds, tagCatalog) { ids, catalog ->
        catalog.tagFilterGroups(ids)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The open picker: every tag and group, the own tags as quick picks; null while closed. */
    val tagPicker: StateFlow<TagPickerContent?> = combine(
        _tagPickerInput, tagCatalog, ownTags, _tagFilterIds
    ) { input, catalog, own, ids ->
        input?.let {
            val options = searchTagFilterOptions(catalog, it.language)
                .map { option -> option.copy(selected = option.tag.id in ids) }
            tagPickerContent(options, catalog, it.language, it.query, it.groupId, quickPickIds = own.mapTo(mutableSetOf()) { tag -> tag.tagId })
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun openTagFilterPicker(language: LanguageSetting) {
        _tagPickerInput.value = TagPickerInput(language = language)
    }

    fun dismissTagFilterPicker() {
        _tagPickerInput.value = null
    }

    fun onTagPickerQueryChange(query: String) {
        _tagPickerInput.update { it?.copy(query = query) }
    }

    fun onTagPickerGroupSelect(groupId: String?) {
        _tagPickerInput.update { it?.copy(groupId = groupId) }
    }

    /** Adds or removes one tag (or whole group) filter, at most [TagLimits.MAX_SEARCH_FILTERS]. */
    fun toggleTagFilter(tagId: String) {
        _tagFilterIds.update { ids ->
            when {
                tagId in ids -> ids - tagId
                ids.size >= TagLimits.MAX_SEARCH_FILTERS -> ids
                else -> ids + tagId
            }
        }
    }

    fun clearTagFilters() {
        _tagFilterIds.value = emptyList()
    }

    private val _loadedUsers = MutableStateFlow(LoadedUsers())

    /** Friends, blocked users and open requests. Users stored only because of a shared chat can still be asked. */
    private val notRequestableUserIds: Flow<Set<String>> = combine(
        userRepository.getAllUsersFlow(),
        SessionCache.ownUserIdFlow.filterNotNull(),
    ) { users, ownId ->
        users.filter { FriendRequestState.of(it, ownId) != FriendRequestState.NONE }.mapTo(HashSet()) { it.id }
    }.distinctUntilChanged()

    /** Per user id: the names of the groups they share with the own user. */
    val commonGroupNamesByUser: StateFlow<Map<String, List<String>>> = chatRepository.getAllChatsFlow()
        .map { chats -> chats.commonGroupNamesByUser() }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Who can be sent a request. Someone who was just asked leaves the list right away: their request is open. */
    val searchResults: StateFlow<NewChatResults> = combine(
        _loadedUsers, notRequestableUserIds, commonGroupNamesByUser,
    ) { loaded, notRequestableIds, commonGroupNames ->
        val users = loaded.users.filterNot { it.id in notRequestableIds }
        if (loaded.isSearch) {
            NewChatResults(others = users)
        } else {
            val (fromGroups, others) = users.partition { it.id in commonGroupNames }
            NewChatResults(fromGroups = fromGroups, others = others)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NewChatResults())

    /**
     * Per search result (user id): the tags they share with the own user, the ones the tag filter
     * asked for first (user, 2026-12-05). The results keep the server's order.
     */
    val sharedTagsByUser: StateFlow<Map<String, List<ProfileTag>>> = combine(
        _loadedUsers, tagCatalog, ownTags, _tagFilterIds,
    ) { loaded, catalog, own, filterIds ->
        val catalogById = catalog.associateBy { it.id }
        val ownIds = own.mapTo(HashSet()) { it.tagId }
        val filterMatchIds = filterIds.flatMapTo(HashSet()) { catalog.idsAtOrBelow(it) }
        loaded.users.associate { user ->
            user.id to user.tags.toProfileTags(catalogById, ownIds).sharedWithFirst(filterMatchIds)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val _pendingFriends = MutableStateFlow<List<ChatListItem>>(emptyList())
    val pendingFriends: StateFlow<List<ChatListItem>> = _pendingFriends.asStateFlow()

    init {
        //On start remove all friend request notis
        notifier.cancelNotification(NotificationManager.NotiIdType.FRIEND_REQUEST.baseId)

        // Kombiniere searchTerm mit einem Flow der die Daten lädt
        viewModelScope.launch {
            combine(
                searchterm
                    .debounce(SEARCH_DEBOUNCE) // Warte 300ms nach letzter Eingabe
                    .distinctUntilChanged(), // Nur wenn sich der Wert ändert
                _tagFilterIds,
            ) { term, tagFilterIds -> term to tagFilterIds }
                .collectLatest { (term, tagFilterIds) ->
                    loadAvailableUsers(term, tagFilterIds)
                }
        }

        viewModelScope.launch {
            searchterm
                // No wait for an empty term, so the list is there right when the screen opens
                .debounce { term -> if (term.isEmpty()) Duration.ZERO else SEARCH_DEBOUNCE }
                .distinctUntilChanged()
                .collectLatest {
                    chatListRepository.getPendingFriends(it).collectLatest { pendingfriendsList ->
                        _pendingFriends.value = pendingfriendsList
                    }
                }
        }
    }

    private suspend fun loadAvailableUsers(searchTerm: String, tagFilterIds: List<String>) {
        try {
            val response = userRepository.getAvailableUsers(searchTerm, tagFilterIds).reportLastingErrorTo(errorChannel)
            println("reloading users: $response")
            val users = response.getOrNull().orEmpty()
            // With a tag filter the server's order counts (a starred match first)
            _loadedUsers.value = LoadedUsers(
                users = if (tagFilterIds.isNotEmpty()) users else users.sortedByDescending { it.commonFriendCount },
                isSearch = searchTerm.isNotBlank() || tagFilterIds.isNotEmpty(),
            )
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            // Handle error
            loggingRepository.logWarning("NewChat loadAvailableUsers failed: ${e.message}")
            _loadedUsers.value = LoadedUsers()
        }
    }

    // Search results' pictures, held in memory only while this screen lives: strangers' pictures
    // are never saved on the device
    private val _searchResultPictures = MutableStateFlow<Map<String, ByteArray>>(emptyMap())
    val searchResultPictures: StateFlow<Map<String, ByteArray>> = _searchResultPictures.asStateFlow()
    private val requestedPictureIds = mutableSetOf<String>()

    /** Loads a search result's picture once it is on screen, if its owner lets the own user see it. */
    fun onSearchResultShown(user: AvailableUser) {
        if (user.profilePicUpdatedAt == null || !requestedPictureIds.add(user.id)) return
        viewModelScope.launch {
            // No popup on failure: the placeholder stays, nothing the user could act on
            userRepository.getProfilePictureBytes(user.id).onSuccess { picture ->
                _searchResultPictures.update { it + (user.id to picture) }
            }
        }
    }

    /** Opens the user popup, which sends the request. */
    fun onSearchResultClick(user: AvailableUser) {
        viewModelScope.launch {
            navigator.navigate(Route.UserPopup(userId = user.id, name = user.username, commonFriendCount = user.commonFriendCount))
        }
    }






    //Friend accept / Deny
    private val _pendingFriendPopup = MutableStateFlow<ChatListItem?>(null)
    val pendingFriendPopup: StateFlow<ChatListItem?> = _pendingFriendPopup.asStateFlow()

    fun dismissPendingFriendDialog() {
        _pendingFriendPopup.value = null
    }

    fun acceptFriend(friendId: String){
        applicationScope.launchOnMain {
            userRepository.sendFriendRequest(friendId).reportErrorTo(errorChannel)
        }
        dismissPendingFriendDialog()
    }

    fun denyFriend(friendId: String){
        applicationScope.launchOnMain {
            userRepository.denyFriendRequest(friendId).reportErrorTo(errorChannel)
        }
        dismissPendingFriendDialog()
    }

    fun onPendingFriendRequestClick(selectedChat: ChatListItem) {
        if (selectedChat.friendshipStatus != FriendshipStatus.PENDING) {
            //You are already friends with this person, open the chat
            viewModelScope.launch {
                // A user row: its id is the user, the chat is resolved
                val userId = selectedChat.partnerUserId ?: selectedChat.id
                navigator.navigate(
                    chatRepository.directChatRoute(userId, selectedChat.displayName),
                    navigationOptions = Navigator.NavigationOptions(removeAllScreensByClass = listOf(Route.NewChat::class))
                )
            }
        }else {
            //Friendshipstatus pending
            _pendingFriendPopup.value = selectedChat
        }
    }




    fun onBackClick() {
        viewModelScope.launch {
            navigator.navigateBack()
        }
    }

    fun onGroupCreatorClick() {
        viewModelScope.launch {
            navigator.navigate(Route.GroupCreator())
        }
    }

    fun onInviteFriendClick() {

        viewModelScope.launch {
            val serverUrl = settingsRepository.getServerUrl()
            shareUtils.shareString(getString(Res.string.invitation_text) + "\n$serverUrl")

            if (appVersion.isDesktop()) {
                SnackbarManager.showMessage(getString(Res.string.copied_to_clipboard))
            }
        }
    }


}

