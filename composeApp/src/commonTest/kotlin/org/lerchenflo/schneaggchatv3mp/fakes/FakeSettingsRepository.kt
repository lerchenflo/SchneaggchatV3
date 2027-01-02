package org.lerchenflo.schneaggchatv3mp.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.lerchenflo.schneaggchatv3mp.BASE_SERVER_URL
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.chat.domain.DEFAULT_QUICK_REACTIONS
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.PinnedChat
import org.lerchenflo.schneaggchatv3mp.settings.domain.DEFAULT_NAVIGATION_BAR
import org.lerchenflo.schneaggchatv3mp.settings.domain.EventsViewMode
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import org.lerchenflo.schneaggchatv3mp.settings.domain.NavigationBarEntry
import org.lerchenflo.schneaggchatv3mp.settings.domain.NotificationArea
import org.lerchenflo.schneaggchatv3mp.settings.domain.ProfilePicVisibility
import org.lerchenflo.schneaggchatv3mp.settings.domain.PublicEventPush
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.settings.domain.SyncedSettings
import org.lerchenflo.schneaggchatv3mp.settings.domain.ThemeSetting

/**
 * In-memory [SettingsRepository]: every setting is a public `MutableStateFlow` a test can preset
 * or read back. Nothing is pushed to a server; [applyServerSettings] only records its argument.
 * Pinned chats keep the newest pin first, like `Preferencemanager`.
 */
class FakeSettingsRepository : SettingsRepository {

    val serverUrl = MutableStateFlow(BASE_SERVER_URL)
    val useMd = MutableStateFlow(false)
    val devSettings = MutableStateFlow(false)
    val highlightTodaysMessageTimestamp = MutableStateFlow(true)
    val quickSnap = MutableStateFlow(false)
    val theme = MutableStateFlow(ThemeSetting.SYSTEM)
    val language = MutableStateFlow(LanguageSetting.SYSTEM)
    val mergeMapLocations = MutableStateFlow(false)
    val mergeMapUsers = MutableStateFlow(false)
    val sortMapUsersByPinned = MutableStateFlow(true)
    val mapSightingPush = MutableStateFlow(false)
    val mapStyle = MutableStateFlow(MapStyleSetting.entries.first())
    val quickReactions = MutableStateFlow(DEFAULT_QUICK_REACTIONS)
    val navigationBar = MutableStateFlow(DEFAULT_NAVIGATION_BAR)
    val lastContributePopupShown = MutableStateFlow(0L)
    val lastDismissedAnnouncementId = MutableStateFlow(0L)
    val profilePicVisibility = MutableStateFlow(ProfilePicVisibility.DEFAULT)
    val tagVisibility = MutableStateFlow<Map<String, ProfilePicVisibility>>(emptyMap())
    val notificationAreas = MutableStateFlow<List<NotificationArea>>(emptyList())
    val publicEventPush = MutableStateFlow(PublicEventPush.DEFAULT)
    val pinnedChats = MutableStateFlow<List<PinnedChat>>(emptyList())
    val demoMode = MutableStateFlow(false)
    val slowGameConnection = MutableStateFlow(false)
    val onboardingSeen = MutableStateFlow<Boolean?>(true)
    val seenTourTags = MutableStateFlow<Set<String>>(emptySet())
    val privacySetupSeenVersion = MutableStateFlow<String?>(null)
    val lastStartedVersion = MutableStateFlow("")
    val eventsViewMode = MutableStateFlow(EventsViewMode.LIST)

    /** Drafts keyed by chat id. */
    val drafts = MutableStateFlow<Map<String, String>>(emptyMap())

    val appliedServerSettings = CallLog<SyncedSettings>()

    // ─── Server URL ───────────────────────────────────────────────────────────

    override fun getServerUrlFlow(): Flow<String> = serverUrl
    override suspend fun getServerUrl(): String = serverUrl.value
    override suspend fun saveServerUrl(url: String) {
        serverUrl.value = url
    }

    // ─── Synced personal settings ─────────────────────────────────────────────

    override suspend fun applyServerSettings(settings: SyncedSettings) = appliedServerSettings.record(settings)

    override fun getUseMdFlow(): Flow<Boolean> = useMd
    override suspend fun setUseMd(value: Boolean) {
        useMd.value = value
    }

    override fun getDevSettingsFlow(): Flow<Boolean> = devSettings
    override suspend fun setDevSettings(value: Boolean) {
        devSettings.value = value
    }

    override fun getHighlightTodaysMessageTimestampFlow(): Flow<Boolean> = highlightTodaysMessageTimestamp
    override suspend fun setHighlightTodaysMessageTimestamp(value: Boolean) {
        highlightTodaysMessageTimestamp.value = value
    }

    override fun getQuickSnapFlow(): Flow<Boolean> = quickSnap
    override suspend fun setQuickSnap(value: Boolean) {
        quickSnap.value = value
    }

    override fun getThemeFlow(): Flow<ThemeSetting> = theme
    override suspend fun setThemeSetting(theme: ThemeSetting) {
        this.theme.value = theme
    }

    override suspend fun setLanguageSetting(language: LanguageSetting) {
        this.language.value = language
    }

    override fun getMergeMapLocationsFlow(): Flow<Boolean> = mergeMapLocations
    override suspend fun setMergeMapLocations(value: Boolean) {
        mergeMapLocations.value = value
    }

    override fun getMergeMapUsersFlow(): Flow<Boolean> = mergeMapUsers
    override suspend fun setMergeMapUsers(value: Boolean) {
        mergeMapUsers.value = value
    }

    override fun getSortMapUsersByPinnedFlow(): Flow<Boolean> = sortMapUsersByPinned
    override suspend fun setSortMapUsersByPinned(value: Boolean) {
        sortMapUsersByPinned.value = value
    }

    override fun getMapSightingPushFlow(): Flow<Boolean> = mapSightingPush
    override suspend fun setMapSightingPush(value: Boolean) {
        mapSightingPush.value = value
    }

    val saveReceivedImagesToGallery = MutableStateFlow(true)
    var receivedImagesGalleryStart = 0L
    override fun getSaveReceivedImagesToGalleryFlow(): Flow<Boolean> = saveReceivedImagesToGallery
    override suspend fun setSaveReceivedImagesToGallery(value: Boolean) {
        saveReceivedImagesToGallery.value = value
    }
    override suspend fun getReceivedImagesGalleryStart(): Long = receivedImagesGalleryStart
    override suspend fun getHeardMarksStart(): Long = 0L

    override fun getMapStyleSettingFlow(): Flow<MapStyleSetting> = mapStyle
    override suspend fun setMapStyleSetting(style: MapStyleSetting) {
        mapStyle.value = style
    }

    override fun getQuickReactionsFlow(): Flow<List<String>> = quickReactions
    override suspend fun setQuickReactions(reactions: List<String>) {
        quickReactions.value = reactions
    }

    override suspend fun resetQuickReactions() {
        quickReactions.value = DEFAULT_QUICK_REACTIONS
    }

    override fun getNavigationBarFlow(): Flow<List<NavigationBarEntry>> = navigationBar
    override suspend fun setNavigationBar(entries: List<NavigationBarEntry>) {
        navigationBar.value = entries
    }

    override suspend fun resetNavigationBar() {
        navigationBar.value = DEFAULT_NAVIGATION_BAR
    }

    override suspend fun syncSeenState() = Unit
    override suspend fun markFeedbackTabSeen(tab: String, serverTime: Long) = Unit

    override suspend fun getLastContributePopupShown(): Long = lastContributePopupShown.value
    override suspend fun setLastContributePopupShown(epochMillis: Long) {
        lastContributePopupShown.value = epochMillis
    }

    override fun getLastDismissedAnnouncementIdFlow(): Flow<Long> = lastDismissedAnnouncementId
    override suspend fun setLastDismissedAnnouncementId(id: Long) {
        lastDismissedAnnouncementId.value = id
    }

    override fun getTagVisibilityFlow(): Flow<Map<String, ProfilePicVisibility>> = tagVisibility
    override suspend fun setTagVisibility(groupId: String, visibility: ProfilePicVisibility): EmptyDataResult<DataError> {
        tagVisibility.value = tagVisibility.value + (groupId to visibility)
        return DataResult.Success(Unit)
    }
    override fun getNotificationAreasFlow(): Flow<List<NotificationArea>> = notificationAreas
    override suspend fun setNotificationAreas(areas: List<NotificationArea>): EmptyDataResult<DataError> {
        notificationAreas.value = areas
        return DataResult.Success(Unit)
    }
    override fun getPublicEventPushFlow(): Flow<PublicEventPush> = publicEventPush
    override suspend fun setPublicEventPush(value: PublicEventPush) {
        publicEventPush.value = value
    }
    override fun getProfilePicVisibilityFlow(): Flow<ProfilePicVisibility> = profilePicVisibility
    override suspend fun setProfilePicVisibility(visibility: ProfilePicVisibility): EmptyDataResult<DataError> {
        profilePicVisibility.value = visibility
        return DataResult.Success(Unit)
    }

    // ─── Pinned chats ─────────────────────────────────────────────────────────

    override fun getPinnedChatsFlow(): Flow<List<PinnedChat>> = pinnedChats
    override suspend fun getPinnedChats(): List<PinnedChat> = pinnedChats.value

    override suspend fun addPinnedChat(chat: PinnedChat) {
        pinnedChats.update { list -> listOf(chat) + list.filterNot { it.chatId == chat.chatId } }
    }

    override suspend fun removePinnedChat(chatId: String) {
        pinnedChats.update { list -> list.filterNot { it.chatId == chatId } }
    }

    // ─── This device only ─────────────────────────────────────────────────────

    override fun getDemoModeFlow(): Flow<Boolean> = demoMode
    override suspend fun saveDemoMode(value: Boolean) {
        demoMode.value = value
    }

    override fun getSlowGameConnectionFlow(): Flow<Boolean> = slowGameConnection
    override suspend fun saveSlowGameConnection(value: Boolean) {
        slowGameConnection.value = value
    }

    override fun getOnboardingSeenFlow(): Flow<Boolean?> = onboardingSeen
    override suspend fun finishTour(seenTags: Set<String>) {
        onboardingSeen.value = true
        seenTourTags.value += seenTags
    }
    override suspend fun retakeTour() {
        onboardingSeen.value = false
        seenTourTags.value = emptySet()
        privacySetupSeenVersion.value = null
    }

    override fun getSeenTourTagsFlow(): Flow<Set<String>> = seenTourTags

    override fun getPrivacySetupSeenVersionFlow(): Flow<String?> = privacySetupSeenVersion
    override suspend fun setPrivacySetupSeenVersion(version: String) {
        privacySetupSeenVersion.value = version
    }

    override suspend fun getLastStartedVersion(): String = lastStartedVersion.value
    override suspend fun saveLastStartedVersion(value: String) {
        lastStartedVersion.value = value
    }

    override fun getEventsViewModeFlow(): Flow<EventsViewMode> = eventsViewMode
    override suspend fun saveEventsViewMode(mode: EventsViewMode) {
        eventsViewMode.value = mode
    }

    override fun getDraft(chatId: String): Flow<String?> = drafts.map { it[chatId] }

    override fun saveDraft(chatId: String, string: String) {
        drafts.update { it + (chatId to string) }
    }
}
