package org.lerchenflo.schneaggchatv3mp.settings.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.asEmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.UserSettingsRequest
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.toNavigationBarDtos
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.toNotificationAreaDto
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.toSeenStateDto
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Draft
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.PinnedChat
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Preferencemanager
import org.lerchenflo.schneaggchatv3mp.settings.data.remote.SettingsRemoteDataSource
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
import org.lerchenflo.schneaggchatv3mp.utilities.device.LanguageService
import kotlin.time.Clock

/** [SettingsRepository] on top of the DataStore wrapper [Preferencemanager], pushing synced settings via [SettingsRemoteDataSource]. */
class DataStoreSettingsRepository(
    private val preferencemanager: Preferencemanager,
    private val settingsRemoteDataSource: SettingsRemoteDataSource,
    private val languageService: LanguageService,
    private val externalScope: CoroutineScope,
) : SettingsRepository {

    /**
     * Runs a setter in [externalScope], started before its first suspension point: the
     * local write and the push to the server both finish even when the caller (a settings screen
     * being left) is cancelled meanwhile, so this device and the server never disagree.
     */
    private suspend fun outliveCaller(block: suspend () -> Unit) {
        externalScope.async { block() }.await()
    }

    // ─── Server URL ────────────────────────────────────────────────────────────

    override fun getServerUrlFlow(): Flow<String> {
        return preferencemanager.getServerUrlFlow()
    }

    override suspend fun getServerUrl(): String {
        return preferencemanager.getServerUrl()
    }

    override suspend fun saveServerUrl(url: String) {
        preferencemanager.saveServerUrl(url)
    }

    // ─── Personal settings (theme, language, pinned chats, ...) ────────────────
    // Synced across every device of this account via SelfUserResponse.settings. Push side:
    // write the local preference first so the UI reacts instantly, then fire the partial-update
    // request in the background and ignore its result - an offline edit is reconciled by the next
    // /users/sync or UserChange socket push, which always wins (see applyServerSettings below).

    /**
     * Applies the server's settings onto local DataStore, overwriting whatever was there. Called
     * from both the /users/sync SelfUserResponse branch and the UserChange socket push, so a
     * settings change made on another device of the same account takes effect here without the
     * user touching a setting themselves.
     */
    override suspend fun applyServerSettings(settings: SyncedSettings) {
        preferencemanager.applySyncedSettings(settings)

        // Language has to go through LanguageService/LanguageManager to actually switch the
        // platform locale (recreates the Activity on Android), so only touch it when it changed.
        val newLanguage = LanguageSetting.entries.firstOrNull { it.name == settings.language } ?: LanguageSetting.SYSTEM
        if (preferencemanager.getLanguageSetting() != newLanguage) {
            languageService.applyLanguage(newLanguage)
        }
    }

    override fun getUseMdFlow(): Flow<Boolean> {
        return preferencemanager.getUseMdFlow()
    }

    override suspend fun setUseMd(value: Boolean) {
        outliveCaller {
            preferencemanager.saveUseMd(value)
            settingsRemoteDataSource.updateSettings(UserSettingsRequest(mdFormat = value)).trackConnectivity()
        }
    }

    override fun getDevSettingsFlow(): Flow<Boolean> {
        return preferencemanager.getDevSettingsFlow()
    }

    override suspend fun setDevSettings(value: Boolean) {
        outliveCaller {
            preferencemanager.saveDevSettings(value)
            settingsRemoteDataSource.updateSettings(UserSettingsRequest(developerSettings = value)).trackConnectivity()
        }
    }

    override fun getHighlightTodaysMessageTimestampFlow(): Flow<Boolean> {
        return preferencemanager.getHighlightTodaysMessageTimestampFlow()
    }

    override suspend fun setHighlightTodaysMessageTimestamp(value: Boolean) {
        outliveCaller {
            preferencemanager.saveHighlightTodaysMessageTimestamp(value)
            settingsRemoteDataSource.updateSettings(UserSettingsRequest(highlightTodaysMessageTimestamp = value)).trackConnectivity()
        }
    }

    override fun getQuickSnapFlow(): Flow<Boolean> = preferencemanager.getQuickSnapFlow()

    override suspend fun setQuickSnap(value: Boolean) {
        outliveCaller {
            preferencemanager.saveQuickSnap(value)
            settingsRemoteDataSource.updateSettings(UserSettingsRequest(quickSnap = value)).trackConnectivity()
        }
    }

    override fun getThemeFlow(): Flow<ThemeSetting> {
        return preferencemanager.getThemeFlow()
    }

    override suspend fun setThemeSetting(theme: ThemeSetting) {
        outliveCaller {
            preferencemanager.saveThemeSetting(theme)
            settingsRemoteDataSource.updateSettings(UserSettingsRequest(theme = theme.name)).trackConnectivity()
        }
    }

    override suspend fun setLanguageSetting(language: LanguageSetting) {
        outliveCaller {
            languageService.applyLanguage(language)
            settingsRemoteDataSource.updateSettings(UserSettingsRequest(language = language.name)).trackConnectivity()
        }
    }

    override fun getMergeMapLocationsFlow(): Flow<Boolean> {
        return preferencemanager.getMergeMapLocationsFlow()
    }

    override suspend fun setMergeMapLocations(value: Boolean) {
        outliveCaller {
            preferencemanager.saveMergeMapLocations(value)
            settingsRemoteDataSource.updateSettings(UserSettingsRequest(mergeMapLocations = value)).trackConnectivity()
        }
    }

    override fun getMergeMapUsersFlow(): Flow<Boolean> {
        return preferencemanager.getMergeMapUsersFlow()
    }

    override suspend fun setMergeMapUsers(value: Boolean) {
        outliveCaller {
            preferencemanager.saveMergeMapUsers(value)
            settingsRemoteDataSource.updateSettings(UserSettingsRequest(mergeMapUsers = value)).trackConnectivity()
        }
    }

    override fun getSortMapUsersByPinnedFlow(): Flow<Boolean> {
        return preferencemanager.getSortMapUsersByPinnedFlow()
    }

    override suspend fun setSortMapUsersByPinned(value: Boolean) {
        outliveCaller {
            preferencemanager.saveSortMapUsersByPinned(value)
            settingsRemoteDataSource.updateSettings(UserSettingsRequest(sortMapUsersByPinned = value)).trackConnectivity()
        }
    }

    override fun getMapSightingPushFlow(): Flow<Boolean> {
        return preferencemanager.getMapSightingPushFlow()
    }

    override suspend fun setMapSightingPush(value: Boolean) {
        outliveCaller {
            preferencemanager.saveMapSightingPush(value)
            settingsRemoteDataSource.updateSettings(UserSettingsRequest(mapSightingPush = value)).trackConnectivity()
        }
    }

    override fun getSaveReceivedImagesToGalleryFlow(): Flow<Boolean> {
        return preferencemanager.getSaveReceivedImagesToGalleryFlow()
    }

    override suspend fun setSaveReceivedImagesToGallery(value: Boolean) {
        outliveCaller {
            preferencemanager.saveSaveReceivedImagesToGallery(value)
        }
    }

    override suspend fun getReceivedImagesGalleryStart(): Long =
        preferencemanager.getReceivedImagesGalleryStart()
            ?: Clock.System.now().toEpochMilliseconds().also { preferencemanager.saveReceivedImagesGalleryStart(it) }

    override suspend fun getHeardMarksStart(): Long =
        preferencemanager.getHeardMarksStart()
            ?: Clock.System.now().toEpochMilliseconds().also { preferencemanager.saveHeardMarksStart(it) }

    override fun getMapStyleSettingFlow(): Flow<MapStyleSetting> {
        return preferencemanager.getMapStyleSettingFlow()
    }

    override suspend fun setMapStyleSetting(style: MapStyleSetting) {
        outliveCaller {
            preferencemanager.saveMapStyleSetting(style)
            settingsRemoteDataSource.updateSettings(UserSettingsRequest(mapStyle = style.name)).trackConnectivity()
        }
    }

    override fun getQuickReactionsFlow(): Flow<List<String>> {
        return preferencemanager.getQuickReactionsFlow()
    }

    /**
     * Replaces the quick reaction list wholesale (server stores it as one value, like pinned chats).
     * An empty list is a valid choice and is stored as such - use [resetQuickReactions] to go back
     * to the app defaults.
     */
    override suspend fun setQuickReactions(reactions: List<String>) {
        outliveCaller {
            preferencemanager.saveQuickReactions(reactions)
            settingsRemoteDataSource.updateSettings(UserSettingsRequest(quickReactions = reactions)).trackConnectivity()
        }
    }

    /** Clears the customised list so DEFAULT_QUICK_REACTIONS applies again, here and on every device. */
    override suspend fun resetQuickReactions() {
        outliveCaller {
            preferencemanager.clearQuickReactions()
            settingsRemoteDataSource.updateSettings(UserSettingsRequest(resetQuickReactions = true)).trackConnectivity()
        }
    }

    override fun getNavigationBarFlow(): Flow<List<NavigationBarEntry>> = preferencemanager.getNavigationBarFlow()

    /** Replaces the whole bar, hidden screens included, so they keep their place. */
    override suspend fun setNavigationBar(entries: List<NavigationBarEntry>) {
        outliveCaller {
            preferencemanager.saveNavigationBar(entries)
            settingsRemoteDataSource.updateSettings(UserSettingsRequest(navigationBar = entries.toNavigationBarDtos())).trackConnectivity()
        }
    }

    /** Clears the customised bar so DEFAULT_NAVIGATION_BAR applies again, here and on every device. */
    override suspend fun resetNavigationBar() {
        outliveCaller {
            preferencemanager.clearNavigationBar()
            settingsRemoteDataSource.updateSettings(UserSettingsRequest(resetNavigationBar = true)).trackConnectivity()
        }
    }

    // ─── Already seen (synced, added up over all devices) ──────────────────────

    override suspend fun syncSeenState() {
        preferencemanager.confirmSeenState()
        sendSeenState()
    }

    // Always the whole state: the server adds it up, so a value it already has changes nothing
    private suspend fun sendSeenState() {
        val unsent = preferencemanager.getUnsentSeenState() ?: return
        settingsRemoteDataSource.updateSettings(UserSettingsRequest(seen = unsent.toSeenStateDto()))
            .trackConnectivity()
            .onSuccess { preferencemanager.markSeenStateSent(unsent) }
    }

    /**
     * Stores what was just seen with [save] and sends it without waiting, so closing a popup or the
     * privacy setup never hangs on the network. When sending fails, the next user sync does it.
     */
    private suspend fun saveSeen(save: suspend () -> Unit) = outliveCaller {
        save()
        externalScope.launch { sendSeenState() }
    }

    override fun getOnboardingSeenFlow(): Flow<Boolean?> = preferencemanager.getOnboardingSeenFlow()

    override fun getSeenTourTagsFlow(): Flow<Set<String>> = preferencemanager.getSeenTourTagsFlow()

    override suspend fun finishTour(seenTags: Set<String>) = saveSeen { preferencemanager.finishTour(seenTags) }

    override suspend fun retakeTour() = preferencemanager.retakeTour()

    override fun getPrivacySetupSeenVersionFlow(): Flow<String?> = preferencemanager.getPrivacySetupSeenVersionFlow()

    override suspend fun setPrivacySetupSeenVersion(version: String) =
        saveSeen { preferencemanager.setPrivacySetupSeenVersion(version) }

    override suspend fun getLastStartedVersion(): String = preferencemanager.getLastStartedVersion()

    override suspend fun saveLastStartedVersion(value: String) =
        saveSeen { preferencemanager.saveLastStartedVersion(value) }

    override suspend fun getLastContributePopupShown(): Long {
        return preferencemanager.getLastContributePopupShown()
    }

    override suspend fun setLastContributePopupShown(epochMillis: Long) =
        saveSeen { preferencemanager.saveLastContributePopupShown(epochMillis) }

    override suspend fun markFeedbackTabSeen(tab: String, serverTime: Long) =
        saveSeen { preferencemanager.saveFeedbackTabLastSeen(tab, serverTime) }

    override fun getLastDismissedAnnouncementIdFlow(): Flow<Long> {
        return preferencemanager.getLastDismissedAnnouncementIdFlow()
    }

    override suspend fun setLastDismissedAnnouncementId(id: Long) =
        saveSeen { preferencemanager.saveLastDismissedAnnouncementId(id) }

    // ─── Profile picture visibility (server first) ─────────────────────────────

    override fun getProfilePicVisibilityFlow(): Flow<ProfilePicVisibility> {
        return preferencemanager.getProfilePicVisibilityFlow()
    }

    override suspend fun setProfilePicVisibility(visibility: ProfilePicVisibility): EmptyDataResult<DataError> =
        externalScope.async {
            settingsRemoteDataSource.updateSettings(UserSettingsRequest(profilePicVisibility = visibility.name)).trackConnectivity()
                .onSuccess { preferencemanager.saveProfilePicVisibility(visibility) }
                .asEmptyDataResult()
        }.await()

    // ─── Tags (visibility server first, push like the map sighting push) ────

    override fun getTagVisibilityFlow(): Flow<Map<String, ProfilePicVisibility>> {
        return preferencemanager.getTagVisibilityFlow()
    }

    /** One change at a time: each sends the whole map, so a second one must see the first. */
    private val tagVisibilityLock = Mutex()

    override suspend fun setTagVisibility(groupId: String, visibility: ProfilePicVisibility): EmptyDataResult<DataError> =
        externalScope.async {
            tagVisibilityLock.withLock {
                val next = preferencemanager.getTagVisibilityFlow().first() + (groupId to visibility)
                settingsRemoteDataSource.updateSettings(UserSettingsRequest(tagVisibility = next.mapValues { (_, value) -> value.name }))
                    .trackConnectivity()
                    .onSuccess { preferencemanager.saveTagVisibility(next) }
                    .asEmptyDataResult()
            }
        }.await()


    // ─── Location-based notifications ──────────────────────────────────────────

    override fun getNotificationAreasFlow(): Flow<List<NotificationArea>> = preferencemanager.getNotificationAreasFlow()

    /** One save at a time: each sends the whole list, so the server always ends with the last one. */
    private val notificationAreasLock = Mutex()

    override suspend fun setNotificationAreas(areas: List<NotificationArea>): EmptyDataResult<DataError> =
        externalScope.async {
            notificationAreasLock.withLock {
                settingsRemoteDataSource.updateSettings(UserSettingsRequest(notificationAreas = areas.map { it.toNotificationAreaDto() }))
                    .trackConnectivity()
                    .onSuccess { preferencemanager.saveNotificationAreas(areas) }
                    .asEmptyDataResult()
            }
        }.await()

    override fun getPublicEventPushFlow(): Flow<PublicEventPush> = preferencemanager.getPublicEventPushFlow()

    override suspend fun setPublicEventPush(value: PublicEventPush) {
        outliveCaller {
            preferencemanager.savePublicEventPush(value)
            settingsRemoteDataSource.updateSettings(UserSettingsRequest(publicEventPush = value.name)).trackConnectivity()
        }
    }


    // ─── Pinned chats ──────────────────────────────────────────────────────────
    // Local only: ChatListRepository.setPinnedChat pushes the resulting list to the server.

    override fun getPinnedChatsFlow(): Flow<List<PinnedChat>> {
        return preferencemanager.getPinnedChatsFlow()
    }

    override suspend fun getPinnedChats(): List<PinnedChat> {
        return preferencemanager.getPinnedChats()
    }

    override suspend fun addPinnedChat(chat: PinnedChat) {
        preferencemanager.addPinnedChat(chat)
    }

    override suspend fun removePinnedChat(chatId: String) {
        preferencemanager.removePinnedChat(chatId)
    }

    // ─── This device only ──────────────────────────────────────────────────────

    override fun getDemoModeFlow(): Flow<Boolean> {
        return preferencemanager.getDemoModeFlow()
    }

    override suspend fun saveDemoMode(value: Boolean) {
        preferencemanager.saveDemoMode(value)
    }

    override fun getSlowGameConnectionFlow(): Flow<Boolean> {
        return preferencemanager.getSlowGameConnectionFlow()
    }

    override suspend fun saveSlowGameConnection(value: Boolean) {
        preferencemanager.saveSlowGameConnection(value)
    }

    override fun getEventsViewModeFlow(): Flow<EventsViewMode> {
        return preferencemanager.getEventsViewModeFlow()
    }

    override suspend fun saveEventsViewMode(mode: EventsViewMode) {
        preferencemanager.saveEventsViewMode(mode)
    }

    override fun getDraft(chatId: String): Flow<String?> =
        preferencemanager.getDraftsFlow(chatId)

    override fun saveDraft(chatId: String, string: String) {
        externalScope.launch {
            preferencemanager.addDraft(Draft(chatId = chatId, string = string))
        }
    }

}
