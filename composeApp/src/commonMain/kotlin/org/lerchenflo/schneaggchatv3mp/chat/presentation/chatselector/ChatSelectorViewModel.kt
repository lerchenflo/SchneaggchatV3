@file:OptIn(FlowPreview::class)

package org.lerchenflo.schneaggchatv3mp.chat.presentation.chatselector

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.Person3
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.BASE_SERVER_URL
import org.lerchenflo.schneaggchatv3mp.announcement.domain.Announcement
import org.lerchenflo.schneaggchatv3mp.announcement.domain.AnnouncementRepository
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.data.ChangelogEntry
import org.lerchenflo.schneaggchatv3mp.app.domain.AppInfoRepository
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncCoordinator
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncState
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.isNetworkerror
import org.lerchenflo.schneaggchatv3mp.app.domain.sendError
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendRequestState
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageSearchResult
import org.lerchenflo.schneaggchatv3mp.chat.domain.applySearchAndFilter
import org.lerchenflo.schneaggchatv3mp.chat.domain.friendRequestState
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackRepository
import org.lerchenflo.schneaggchatv3mp.login.domain.AuthRepository
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import org.lerchenflo.schneaggchatv3mp.utilities.device.IncomingDataManager
import org.lerchenflo.schneaggchatv3mp.utilities.device.PermissionManager
import org.lerchenflo.schneaggchatv3mp.utilities.device.PermissionState
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.Notifier
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.groups
import schneaggchatv3mp.composeapp.generated.resources.none
import schneaggchatv3mp.composeapp.generated.resources.persons
import schneaggchatv3mp.composeapp.generated.resources.unread
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.onlyFriendsIn
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.Hobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyRepository
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbySuggestion
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.UserHobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.hobbyFilterOptions
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.usersWithHobby
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting

/** How long the contribute popup stays away between two appearances. */
private val CONTRIBUTE_POPUP_INTERVAL_MILLIS = 90.days.inWholeMilliseconds // about 3 months (user, 2026-11-18)

class ChatSelectorViewModel(
    private val errorChannel: ErrorChannel,
    private val applicationScope: ApplicationScope,
    private val appVersion: AppVersion,
    private val dataSyncCoordinator: DataSyncCoordinator,
    private val chatListRepository: ChatListRepository,
    private val messageRepository: MessageRepository,
    private val authRepository: AuthRepository,
    private val appInfoRepository: AppInfoRepository,
    private val navigator: Navigator,
    private val loggingRepository: Logger,
    private val permissionManager: PermissionManager,
    private val settingsRepository: SettingsRepository,
    private val announcementRepository: AnnouncementRepository,
    private val feedbackRepository: FeedbackRepository,
    private val notifier: Notifier,
    private val userRepository: UserRepository,
    private val hobbyRepository: HobbyRepository,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
): ViewModel() {

    private val _notificationPermissionState = MutableStateFlow(PermissionState.GRANTED)
    val notificationPermissionState: StateFlow<PermissionState> = _notificationPermissionState.asStateFlow()

    private val _pendingFriendCount = MutableStateFlow(0)
    val pendingFriendCount: StateFlow<Int> = _pendingFriendCount.asStateFlow()

    /** Changelog of the current version, shown once after an update. */
    private val _changelogPopup = MutableStateFlow<ChangelogEntry?>(null)
    val changelogPopup: StateFlow<ChangelogEntry?> = _changelogPopup.asStateFlow()

    private val _contributePopupShown = MutableStateFlow(false)
    val contributePopupShown: StateFlow<Boolean> = _contributePopupShown.asStateFlow()


    /** Newest announcement from the server, loaded once at start. */
    private val _latestAnnouncement = MutableStateFlow<Announcement?>(null)

    /**
     * The announcement banner, null when there is none to show. Hidden as soon as its number is
     * dismissed (here, or on another device via the synced settings) and when it expires, also
     * while the chat list stays open.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val announcement: StateFlow<Announcement?> = combine(
        _latestAnnouncement,
        settingsRepository.getLastDismissedAnnouncementIdFlow(),
    ) { latest, lastDismissedId ->
        latest?.takeIf { it.id > lastDismissedId }
    }
        .distinctUntilChanged()
        .flatMapLatest { shown ->
            flow {
                val remainingMillis = shown?.let { it.expiresAt - Clock.System.now().toEpochMilliseconds() } ?: 0L
                if (shown != null && remainingMillis > 0) {
                    emit(shown)
                    delay(remainingMillis.milliseconds)
                }
                emit(null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** New and updated feedback entries since the board was last opened, for the badge on its icon. */
    val feedbackBadgeCount: StateFlow<Int> = feedbackRepository.getUnseenCountFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Progress of the full sync, for the sync icon and its detail popup. */
    val dataSyncState: StateFlow<DataSyncState> = dataSyncCoordinator.dataSyncState

    /** Desktop has a reload button and no notification permission banner. */
    val isDesktop: Boolean = appVersion.isDesktop()

    val onboardingCompleted: StateFlow<Boolean> = settingsRepository.getOnboardingSeenFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val highlightTodaysTimestamp: StateFlow<Boolean> = settingsRepository.getHighlightTodaysMessageTimestampFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    /** The server URL as saved right now; the website and donation links open this one. */
    val serverUrl: StateFlow<String> = settingsRepository.getServerUrlFlow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, BASE_SERVER_URL)

    /** Demo mode (store screenshots) points the app at a server that never answers, so the sync indicator stays hidden. */
    val demoMode: StateFlow<Boolean> = settingsRepository.getDemoModeFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    init {
        checkNotificationPermission()

        viewModelScope.launch {
            val token = notifier.getToken()

            //println("Chatselector notificationtoken: $token")

            if (!token.isNullOrEmpty()) {
                authRepository.setNotificationToken(token)
            }
        }

        viewModelScope.launch {
            val ownId = SessionCache.requireLoggedIn()?.userId ?: return@launch
            chatListRepository.getPendingFriends("").collectLatest { list ->
                _pendingFriendCount.value = list.count { it.friendRequestState(ownId) == FriendRequestState.RECEIVED }
            }
        }

        // Runs once per ViewModel, so the popups survive rotation and don't re-trigger when
        // navigating back to the chat selector
        viewModelScope.launch {
            checkStartupPopups()
        }

        viewModelScope.launch {
            loadAnnouncement()
        }


    }


    private var refreshJob: Job? = null

    fun refresh() {
        if (refreshJob?.isActive == true) return

        val ownId = SessionCache.requireLoggedIn()?.userId ?: return

        refreshJob = viewModelScope.launch {
            try {
                // In the app-wide scope: the queue can drop a rejected message, and the user has
                // to hear about it even when this screen is gone by then
                applicationScope.async(Dispatchers.Main.immediate) {
                    messageRepository.sendOfflineMessages(ownId) { errorChannel.sendError(it) }
                }.await()
                dataSyncCoordinator.dataSync(reason = "chatSelectorRefresh")
            } catch (e: Exception) {
                ensureActive()
                loggingRepository.logWarning("ChatSelector refresh failed: ${e.message}")
            }
        }
    }


    //Navigation
    fun onChatSelected(selectedChat: ChatListItem) {
        viewModelScope.launch {

            //Chat opened, clear searchterm
            _searchTerm.value = ""

            navigator.navigate(Route.Chat(chatId = selectedChat.id, isGroup = selectedChat.isGroup))
        }
    }

    fun onOpenChatDetails(selectedChat: ChatListItem) {
        viewModelScope.launch {
            navigator.navigate(Route.ChatDetails(chatId = selectedChat.id, isGroup = selectedChat.isGroup))
        }
    }

    // for MessageChatSelector. Back cancels the share, otherwise the next app resume opens the screen again
    fun onBackClick() {
        IncomingDataManager.clearAllData()
        _searchTerm.value = ""
        viewModelScope.launch {
            navigator.navigateBack()
        }
    }


    fun onChatSelectedWithMessage(selectedChat: ChatListItem) {
        viewModelScope.launch {

            //Chat opened, clear searchterm
            _searchTerm.value = ""

            navigator.navigate(
                Route.Chat(chatId = selectedChat.id, isGroup = selectedChat.isGroup),
                navigationOptions = Navigator.NavigationOptions(exitPreviousScreen = true)
            )
        }
    }

    fun onNewChatClick(){
        viewModelScope.launch {
            navigator.navigate(Route.NewChat)
        }
    }
    fun onSettingsClick() {
        viewModelScope.launch {
            navigator.navigate(Route.SettingsScreen)
        }
    }
    fun onRecapClick() {
        viewModelScope.launch {
            navigator.navigate(Route.Recap)
        }
    }
    fun onFeedbackClick() {
        viewModelScope.launch {
            navigator.navigate(Route.Feedback())
        }
    }
    fun onToolsAndGamesClick() {
        viewModelScope.launch {
            navigator.navigate(Route.GamesSelector)
        }
    }
    fun onMapClick(){
        viewModelScope.launch {
            navigator.navigate(Route.Schneaggmap())
        }
    }


    //Search / Filter
    private val _searchTerm = MutableStateFlow("")
    val searchTerm: StateFlow<String> = _searchTerm.asStateFlow()

    fun updateSearchterm(newValue: String) {
        _searchTerm.value = newValue
    }

    private val _filter = MutableStateFlow(ChatFilter.NONE)
    val filter: StateFlow<ChatFilter> = _filter.asStateFlow()

    fun updateFilter(newValue: ChatFilter) {
        _filter.value = newValue
    }

    // Hobby filter (user, 2026-11-29): one hobby or category on top of [filter]; shows the friends
    // who have it or a hobby below it. Separate from the hobby filter of the new friend search.
    private val _hobbyFilterId = MutableStateFlow<String?>(null)

    /** Set while the picker is open, in the language the picker shows (it sorts by name). */
    private val _hobbyFilterPickerLanguage = MutableStateFlow<LanguageSetting?>(null)
    val hobbyFilterPickerShown: StateFlow<Boolean> = _hobbyFilterPickerLanguage
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val friendsHobbies: StateFlow<Map<String, List<UserHobby>>> = userRepository.getFriendsFlow("")
        .map { friends -> friends.associate { it.id to it.hobbies } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val hobbyCatalog: StateFlow<List<Hobby>> = hobbyRepository.getAllHobbiesFlow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The active hobby filter's catalog entry, null when there is none. */
    val hobbyFilter: StateFlow<Hobby?> = combine(_hobbyFilterId, hobbyCatalog) { id, catalog ->
        id?.let { catalog.firstOrNull { entry -> entry.id == it } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** What the picker offers: only hobbies friends have, with their categories. */
    val hobbyFilterOptions: StateFlow<List<HobbySuggestion>> = combine(
        _hobbyFilterPickerLanguage, hobbyCatalog, friendsHobbies
    ) { language, catalog, friends ->
        if (language == null) emptyList() else hobbyFilterOptions(catalog, friends.values.toList(), language)
    }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val hobbyFilterFriendIds = combine(_hobbyFilterId, friendsHobbies, hobbyCatalog) { id, friends, catalog ->
        id?.let { usersWithHobby(friends, catalog, it) }
    }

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

    fun pinUnpinChat(chat: ChatListItem) {
        viewModelScope.launch {
            chatListRepository.setPinnedChat(chat.id, group = chat.isGroup, pinned = chat.pinned <= 0L)
        }
    }




    /** Changelog after an update, otherwise maybe the contribute nudge - never both in one launch. */
    private suspend fun checkStartupPopups() {
        // The chat selector only shows its content once logged in (autologin may still be running),
        // and the contribute timestamp is written to the server
        SessionCache.authState.first { it is SessionCache.AuthState.LoggedIn }

        val currentVersion = appInfoRepository.getVersionName()

        if (settingsRepository.getLastStartedVersion() != currentVersion) {
            val changelog = appInfoRepository.getChangeLog(currentVersion)
            if (changelog != null) {
                // The version is only saved on dismiss, so a changelog that was never seen
                // (process death before it appeared) shows again on the next start
                _changelogPopup.value = changelog
            } else {
                // Nothing to show (offline or no entry for this version)
                settingsRepository.saveLastStartedVersion(currentVersion)
            }
            return
        }

        val now = Clock.System.now().toEpochMilliseconds()
        val lastShown = settingsRepository.getLastContributePopupShown()

        when {
            // Never seeded on any device yet: seed the timestamp so the popup is due
            // one interval from now, not immediately. Normally already set server-side
            // (at registration, or by the migration for older accounts) and picked up by
            // the next sync — this only covers that sync not having landed yet.
            lastShown == 0L -> settingsRepository.setLastContributePopupShown(now)

            now - lastShown >= CONTRIBUTE_POPUP_INTERVAL_MILLIS -> {
                _contributePopupShown.value = true
                settingsRepository.setLastContributePopupShown(now)
            }
        }
    }

    private suspend fun loadAnnouncement() {
        SessionCache.authState.first { it is SessionCache.AuthState.LoggedIn }

        when (val result = announcementRepository.getLatest()) {
            is DataResult.Success -> _latestAnnouncement.value = result.data
            is DataResult.Error -> {
                // Offline: nothing to show, the next start tries again
                if (!result.error.isNetworkerror()) {
                    loggingRepository.logWarning("Loading the latest announcement failed: ${result.error}")
                }
            }
        }
    }

    fun onAnnouncementDismiss(announcement: Announcement) {
        viewModelScope.launch {
            settingsRepository.setLastDismissedAnnouncementId(announcement.id)
        }
    }

    fun onChangelogDismiss() {
        _changelogPopup.value = null
        viewModelScope.launch {
            settingsRepository.saveLastStartedVersion(appInfoRepository.getVersionName())
        }
    }

    fun onContributeDismiss() {
        _contributePopupShown.value = false
    }

    //The unfiltered chat list. Started eagerly so the query is already running while the screen is
    //still being composed, and kept subscribed for the ViewModel's lifetime so coming back from a
    //chat never pays for it again.
    @OptIn(ExperimentalCoroutinesApi::class)
    private val allChats: StateFlow<List<ChatListItem>> = SessionCache.authState
        .flatMapLatest { authState ->
            val loggedIn = authState as? SessionCache.AuthState.LoggedIn
                ?: return@flatMapLatest flowOf(emptyList())

            chatListRepository.getChatListFlow(userId = loggedIn.userId)
        }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    //Search and filter run on the already loaded list, so a keystroke never touches the database.
    val chatSelectorState: StateFlow<List<ChatListItem>> = combine(
        allChats,
        _searchTerm,
        _filter,
        hobbyFilterFriendIds,
    ) { chats, term, filter, hobbyFriendIds ->
        chats.applySearchAndFilter(searchTerm = term, filter = filter).onlyFriendsIn(hobbyFriendIds)
    }
        .flowOn(defaultDispatcher)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )


    //Messages matching the search term, shown underneath the matching chats. Debounced because
    //every keystroke otherwise re-scans every message.
    @OptIn(ExperimentalCoroutinesApi::class)
    val messageSearchResults: StateFlow<List<MessageSearchResult>> = combine(
        _searchTerm.debounce(250.milliseconds),
        SessionCache.authState
    ) { term, authState -> term to authState }
        .flatMapLatest { (term, authState) ->
            val loggedIn = authState as? SessionCache.AuthState.LoggedIn
                ?: return@flatMapLatest flowOf(emptyList<MessageSearchResult>())

            chatListRepository.getMessageSearchFlow(
                searchTerm = term,
                userId = loggedIn.userId
            )
        }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    /** Opens the chat a search result lives in and jumps to that message. */
    fun onMessageSearchResultSelected(result: MessageSearchResult) {
        viewModelScope.launch {

            //Chat opened, clear searchterm
            _searchTerm.value = ""

            navigator.navigate(
                Route.Chat(
                    chatId = result.chatId,
                    isGroup = result.isGroup,
                    highlightMessageId = result.messageId
                )
            )
        }
    }

    fun checkNotificationPermission() {
        viewModelScope.launch {
            _notificationPermissionState.value = permissionManager.checkNotificationPermission()
        }
    }

    fun requestNotificationPermission() {
        viewModelScope.launch {
            val result = permissionManager.requestNotificationPermission(openSettings = false)
            _notificationPermissionState.value = result
            if (result != PermissionState.GRANTED) {
                permissionManager.requestNotificationPermission(openSettings = true)
            }
        }
    }
}

enum class ChatFilter{
    NONE,
    PERSONS,
    GROUPS,
    UNREAD;
    fun toUiText(): UiText = when (this) {
        NONE -> UiText.StringResourceText(Res.string.none)
        PERSONS -> UiText.StringResourceText(Res.string.persons)
        GROUPS   -> UiText.StringResourceText(Res.string.groups)
        UNREAD -> UiText.StringResourceText(Res.string.unread)
    }
    fun getIcon(): ImageVector = when (this) {
        NONE -> Icons.Default.FilterNone
        PERSONS -> Icons.Default.Person3
        GROUPS   -> Icons.Default.Groups
        UNREAD -> Icons.Default.MarkChatUnread
    }
}
