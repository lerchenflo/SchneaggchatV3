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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
import org.lerchenflo.schneaggchatv3mp.app.domain.finalVersionOf
import org.lerchenflo.schneaggchatv3mp.app.domain.higherVersion
import org.lerchenflo.schneaggchatv3mp.app.domain.isNetworkerror
import org.lerchenflo.schneaggchatv3mp.app.domain.sendError
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendRequestState
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageSearchResult
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.applySearchAndFilter
import org.lerchenflo.schneaggchatv3mp.chat.domain.friendRequestState
import org.lerchenflo.schneaggchatv3mp.chat.domain.onlyFriendsIn
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackRepository
import org.lerchenflo.schneaggchatv3mp.login.domain.AuthRepository
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagPickerContent
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagPickerInput
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.UserTag
import org.lerchenflo.schneaggchatv3mp.tags.domain.tagFilterGroups
import org.lerchenflo.schneaggchatv3mp.tags.domain.tagFilterOptions
import org.lerchenflo.schneaggchatv3mp.tags.domain.tagPickerContent
import org.lerchenflo.schneaggchatv3mp.tags.domain.usersMatchingTagFilters
import org.lerchenflo.schneaggchatv3mp.tags.domain.withoutExpired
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
    private val tagRepository: TagRepository,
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

    /** News since the feedback board was last opened on any device, for the badge on its icon. */
    val feedbackBadgeCount: StateFlow<Int> = feedbackRepository.getUnseenCountFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Progress of the full sync, for the sync icon and its detail popup. */
    val dataSyncState: StateFlow<DataSyncState> = dataSyncCoordinator.dataSyncState

    /** Desktop has a reload button and no notification permission banner. */
    val isDesktop: Boolean = appVersion.isDesktop()

    /** The tour was not finished on any device yet. False as long as that is not known. */
    val showTourStart: StateFlow<Boolean> = settingsRepository.getOnboardingSeenFlow()
        .map { seen -> seen == false }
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

            navigator.navigate(Route.Chat(chatId = selectedChat.id))
        }
    }

    fun onOpenChatDetails(selectedChat: ChatListItem) {
        viewModelScope.launch {
            navigator.navigate(Route.ChatDetails(chatId = selectedChat.id))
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
                Route.Chat(chatId = selectedChat.id),
                navigationOptions = Navigator.NavigationOptions(exitPreviousScreen = true)
            )
        }
    }

    /** Someone who is searched for and not found here may be found there: the search text goes along. */
    fun onNewChatClick(){
        viewModelScope.launch {
            navigator.navigate(Route.NewChat(searchText = _searchTerm.value.trim()))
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

    // Tag filter (user, 2026-12-03): several tags or whole groups on top of [filter], OR within a
    // group and AND across groups; shows the friends who match. Separate from the new friend
    // search's filter.
    private val _tagFilterIds = MutableStateFlow<List<String>>(emptyList())

    /** Set while the picker is open: language (it sorts by name), search and open tab. */
    private val _tagPickerInput = MutableStateFlow<TagPickerInput?>(null)

    private val friendsTags: StateFlow<Map<String, List<UserTag>>> = userRepository.getFriendsFlow("")
        // Ended looking-for entries count for nobody (user, 2026-12-03)
        .map { friends -> friends.associate { it.id to it.tags.withoutExpired(Clock.System.now().toEpochMilliseconds()) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val tagCatalog: StateFlow<List<Tag>> = tagRepository.getAllTagsFlow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The active tag filters, one list per tag group; empty when there are none. */
    val tagFilterGroups: StateFlow<List<List<Tag>>> = combine(_tagFilterIds, tagCatalog) { ids, catalog ->
        catalog.tagFilterGroups(ids)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The open picker: only tags friends have, with their groups; null while it is closed. */
    val tagPicker: StateFlow<TagPickerContent?> = combine(
        _tagPickerInput, tagCatalog, friendsTags, _tagFilterIds
    ) { input, catalog, friends, ids ->
        input?.let {
            val options = tagFilterOptions(catalog, friends.values.toList(), it.language)
                .map { option -> option.copy(selected = option.tag.id in ids) }
            tagPickerContent(options, catalog, it.language, it.query, it.groupId)
        }
    }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val tagFilterFriendIds: StateFlow<Set<String>?> = combine(_tagFilterIds, friendsTags, tagCatalog) { ids, friends, catalog ->
        if (ids.isEmpty()) null else usersMatchingTagFilters(friends, catalog, ids)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** How many friends the tag filters leave, for the picker's apply button. */
    val tagFilterFriendCount: StateFlow<Int> = tagFilterFriendIds
        .map { it?.size ?: 0 }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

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

    /** Adds or removes one tag (or whole group) filter; the picker stays open. */
    fun toggleTagFilter(tagId: String) {
        _tagFilterIds.update { ids -> if (tagId in ids) ids - tagId else ids + tagId }
    }

    fun clearTagFilters() {
        _tagFilterIds.value = emptyList()
    }

    fun pinUnpinChat(chat: ChatListItem) {
        viewModelScope.launch {
            chatListRepository.setPinnedChat(chat.id, pinned = chat.pinned <= 0L)
        }
    }




    /** Changelog after an update, otherwise maybe the contribute nudge - never both in one launch. */
    private suspend fun checkStartupPopups() {
        // The chat selector only shows its content once logged in (autologin may still be running),
        // and the contribute timestamp is written to the server
        SessionCache.authState.first { it is SessionCache.AuthState.LoggedIn }
        // After a login: wait for what the user has already seen on other devices
        settingsRepository.getOnboardingSeenFlow().first { it != null }

        val changelog = unseenChangelog()
        if (changelog != null) {
            // The version is only saved on dismiss, so a changelog that was never seen
            // (process death before it appeared) shows again on the next start
            _changelogPopup.value = changelog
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

    /**
     * The installed version's changelog if this account hasn't seen it. The heading in the README decides:
     * it goes from 3.1.3_beta over 3.1.3_beta1 to 3.1.3, and each of them is shown once. The README is
     * only loaded until the final version was seen.
     */
    private suspend fun unseenChangelog(): ChangelogEntry? {
        val installedVersion = finalVersionOf(appInfoRepository.getVersionName())
        val lastSeenVersion = settingsRepository.getLastStartedVersion()

        // Another device with a newer app may have seen a later changelog, that counts too
        fun isUnseen(version: String) = higherVersion(lastSeenVersion, version) != lastSeenVersion

        if (!isUnseen(installedVersion)) return null
        return appInfoRepository.getChangeLog(installedVersion)?.takeIf { isUnseen(it.version) }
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
        val seenVersion = _changelogPopup.value?.version ?: return
        _changelogPopup.value = null
        viewModelScope.launch {
            settingsRepository.saveLastStartedVersion(seenVersion)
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
        tagFilterFriendIds,
    ) { chats, term, filter, tagFriendIds ->
        chats.applySearchAndFilter(searchTerm = term, filter = filter).onlyFriendsIn(tagFriendIds)
    }
        .flowOn(defaultDispatcher)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    /** The chats a share can go to (MessageChatSelector): never a group the own user left, it is read-only. */
    val shareTargets: StateFlow<List<ChatListItem>> = chatSelectorState
        .map { chats -> chats.filterNot { it.left } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())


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
