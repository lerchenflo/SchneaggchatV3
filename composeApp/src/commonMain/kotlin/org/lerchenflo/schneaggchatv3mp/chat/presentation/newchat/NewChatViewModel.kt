@file:OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)

package org.lerchenflo.schneaggchatv3mp.chat.presentation.newchat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.getOrNull
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.reportErrorTo
import org.lerchenflo.schneaggchatv3mp.app.domain.reportLastingErrorTo
import org.lerchenflo.schneaggchatv3mp.app.launchOnMain
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.chat.domain.AvailableUser
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendshipStatus
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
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
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.Hobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyRepository
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbySuggestion
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.UserHobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.hobbyFilterOptions
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting

private val SEARCH_DEBOUNCE = 300.milliseconds

class NewChatViewModel (
    private val errorChannel: ErrorChannel,
    private val appVersion: AppVersion,
    private val chatListRepository: ChatListRepository,
    private val userRepository: UserRepository,
    private val navigator: Navigator,
    private val loggingRepository: Logger,
    private val shareUtils: ShareUtils,
    private val settingsRepository: SettingsRepository,
    private val notifier: Notifier,
    private val applicationScope: ApplicationScope,
    private val hobbyRepository: HobbyRepository,
): ViewModel() {

    private val _searchTerm = MutableStateFlow("")
    val searchterm: StateFlow<String> = _searchTerm.asStateFlow()

    fun updateSearchterm(newValue: String) {
        _searchTerm.value = newValue
    }

    // Hobby filter (user, 2026-11-29): one of the own hobbies or a category above them, so the user
    // finds people like them. Runs on the server; separate from the chat selector's hobby filter.
    private val _hobbyFilterId = MutableStateFlow<String?>(null)

    /** Set while the picker is open, in the language the picker shows (it sorts by name). */
    private val _hobbyFilterPickerLanguage = MutableStateFlow<LanguageSetting?>(null)
    val hobbyFilterPickerShown: StateFlow<Boolean> = _hobbyFilterPickerLanguage
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val hobbyCatalog: StateFlow<List<Hobby>> = hobbyRepository.getAllHobbiesFlow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val ownHobbies: StateFlow<List<UserHobby>> = SessionCache.authState
        .flatMapLatest { authState ->
            val ownId = (authState as? SessionCache.AuthState.LoggedIn)?.userId
            if (ownId == null) flowOf(null) else userRepository.getUserByIdFlow(ownId)
        }
        .map { it?.hobbies.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The active hobby filter's catalog entry, null when there is none. */
    val hobbyFilter: StateFlow<Hobby?> = combine(_hobbyFilterId, hobbyCatalog) { id, catalog ->
        id?.let { catalog.firstOrNull { entry -> entry.id == it } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** What the picker offers: the own hobbies and the categories above them, A-Z. */
    val hobbyFilterOptions: StateFlow<List<HobbySuggestion>> = combine(
        _hobbyFilterPickerLanguage, hobbyCatalog, ownHobbies
    ) { language, catalog, hobbies ->
        if (language == null) emptyList() else hobbyFilterOptions(catalog, listOf(hobbies), language)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun openHobbyFilterPicker(language: LanguageSetting) {
        _hobbyFilterPickerLanguage.value = language
    }

    fun dismissHobbyFilterPicker() {
        _hobbyFilterPickerLanguage.value = null
    }

    /** Null removes the hobby filter. */
    fun setHobbyFilter(hobbyId: String?) {
        _hobbyFilterId.value = hobbyId
        _hobbyFilterPickerLanguage.value = null
    }

    private val _availableChats = MutableStateFlow<List<AvailableUser>>(emptyList())

    /**
     * Search results without the users stored locally: sending a request stores the user (the
     * repository syncs users afterwards), so they leave the list right away.
     */
    val availableChats: StateFlow<List<AvailableUser>> = combine(
        _availableChats,
        userRepository.getAllUsersFlow().map { users -> users.map { it.id }.toSet() }.distinctUntilChanged(),
    ) { found, storedIds -> found.filterNot { it.id in storedIds } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())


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
                _hobbyFilterId,
            ) { term, hobbyFilterId -> term to hobbyFilterId }
                .collectLatest { (term, hobbyFilterId) ->
                    loadAvailableUsers(term, hobbyFilterId)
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

    private suspend fun loadAvailableUsers(searchTerm: String, hobbyFilterId: String?) {
        try {
            val response = userRepository.getAvailableUsers(searchTerm, hobbyFilterId).reportLastingErrorTo(errorChannel)
            println("reloading users: $response")
            val users = response.getOrNull().orEmpty()
            // With a hobby filter the server's order counts (a starred match first)
            _availableChats.value = if (hobbyFilterId != null) users else users.sortedByDescending { it.commonFriendCount }
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            // Handle error
            loggingRepository.logWarning("NewChat loadAvailableUsers failed: ${e.message}")
            _availableChats.value = emptyList()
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
                navigator.navigate(Route.Chat(chatId = selectedChat.id, isGroup = selectedChat.isGroup), navigationOptions = Navigator.NavigationOptions(removeAllScreensByClass = listOf(Route.NewChat::class)))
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
            navigator.navigate(Route.GroupCreator)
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

