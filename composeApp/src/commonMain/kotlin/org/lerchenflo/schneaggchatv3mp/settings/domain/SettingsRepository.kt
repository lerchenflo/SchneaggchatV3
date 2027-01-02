package org.lerchenflo.schneaggchatv3mp.settings.domain

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.PinnedChat

/**
 * App preferences. The `set*` functions change a setting that is synced across every device of
 * this account: they write the local preference first, then push the change to the server and
 * ignore the result. `save*` functions only change this device.
 */
interface SettingsRepository {

    // ─── Server URL (this device only) ─────────────────────────────────────────
    fun getServerUrlFlow(): Flow<String>
    suspend fun getServerUrl(): String
    suspend fun saveServerUrl(url: String)

    // ─── Synced personal settings ──────────────────────────────────────────────
    /**
     * Applies the server's settings onto the local preferences, overwriting whatever was there,
     * and switches the language if it changed.
     */
    suspend fun applyServerSettings(settings: SyncedSettings)

    fun getUseMdFlow(): Flow<Boolean>
    suspend fun setUseMd(value: Boolean)

    fun getDevSettingsFlow(): Flow<Boolean>
    suspend fun setDevSettings(value: Boolean)

    fun getHighlightTodaysMessageTimestampFlow(): Flow<Boolean>
    suspend fun setHighlightTodaysMessageTimestamp(value: Boolean)

    /**
     * Whether the chats show the quick snap button: an extra camera button, its photo goes out as view once.
     * Keywords: quick snap, camera, view once, setting, flow
     */
    fun getQuickSnapFlow(): Flow<Boolean>

    /**
     * Turns the quick snap button on or off, here and on the user's other devices.
     * Keywords: quick snap, camera, view once, setting, save, sync
     */
    suspend fun setQuickSnap(value: Boolean)

    fun getThemeFlow(): Flow<ThemeSetting>
    suspend fun setThemeSetting(theme: ThemeSetting)

    suspend fun setLanguageSetting(language: LanguageSetting)

    fun getMergeMapLocationsFlow(): Flow<Boolean>
    suspend fun setMergeMapLocations(value: Boolean)

    fun getMergeMapUsersFlow(): Flow<Boolean>
    suspend fun setMergeMapUsers(value: Boolean)

    fun getSortMapUsersByPinnedFlow(): Flow<Boolean>
    suspend fun setSortMapUsersByPinned(value: Boolean)

    fun getMapSightingPushFlow(): Flow<Boolean>
    suspend fun setMapSightingPush(value: Boolean)

    /** Received images of others go into the gallery too. This device only, default on. */
    fun getSaveReceivedImagesToGalleryFlow(): Flow<Boolean>
    suspend fun setSaveReceivedImagesToGallery(value: Boolean)

    /**
     * Epoch millis from which received images are copied into the gallery: older ones (the sync
     * after a login, old chats) never are. Set to now on the first call, and again by a logout,
     * which clears all preferences.
     */
    suspend fun getReceivedImagesGalleryStart(): Long

    /**
     * Epoch millis from which received voice messages show that they were not heard yet: nobody noted it for
     * older ones (user, 2027-01-02). Set to now on the first call, and again by a logout.
     * Keywords: voice, heard, start, time, old messages
     */
    suspend fun getHeardMarksStart(): Long

    fun getMapStyleSettingFlow(): Flow<MapStyleSetting>
    suspend fun setMapStyleSetting(style: MapStyleSetting)

    fun getQuickReactionsFlow(): Flow<List<String>>
    suspend fun setQuickReactions(reactions: List<String>)
    suspend fun resetQuickReactions()

    // Order and visibility of the bottom navigation (synced), DEFAULT_NAVIGATION_BAR until customised
    fun getNavigationBarFlow(): Flow<List<NavigationBarEntry>>
    suspend fun setNavigationBar(entries: List<NavigationBarEntry>)
    suspend fun resetNavigationBar()

    // ─── Already seen (synced, added up over all devices, see SeenState) ───────
    /**
     * Called after every user sync, when the server's state is already merged: from now on "not seen"
     * is certain. Sends what this device has seen and the server doesn't know yet, e.g. seen while
     * offline or with an app version that didn't sync it.
     */
    suspend fun syncSeenState()

    /**
     * Null after a login until the server has answered: nothing that shows only once (tour,
     * changelog, contribute popup) may start before, the user may know it from another device.
     */
    fun getOnboardingSeenFlow(): Flow<Boolean?>

    /** Tags of the onboarding tour steps the user has seen; steps with other tags start on their screen. */
    fun getSeenTourTagsFlow(): Flow<Set<String>>

    /** The tour, or the steps with [seenTags] that started on their own screen, were finished or skipped. */
    suspend fun finishTour(seenTags: Set<String>)

    /** Shows the whole tour and the privacy setup's card again, on this device only. */
    suspend fun retakeTour()

    /** Version the user last finished the privacy setup at, null = never (see [isPrivacySetupHighlighted]). */
    fun getPrivacySetupSeenVersionFlow(): Flow<String?>
    suspend fun setPrivacySetupSeenVersion(version: String)

    /** Newest app version whose changelog was shown, empty = none yet. */
    suspend fun getLastStartedVersion(): String
    suspend fun saveLastStartedVersion(value: String)

    suspend fun getLastContributePopupShown(): Long
    suspend fun setLastContributePopupShown(epochMillis: Long)

    /** The user opened the feedback board's [tab] (a FeedbackTab name), [serverTime] = the server's time then. */
    suspend fun markFeedbackTabSeen(tab: String, serverTime: Long)

    // ─── Announcements (synced) ────────────────────────────────────────────────
    // Number of the newest announcement dismissed on any device of this account, part of SeenState
    fun getLastDismissedAnnouncementIdFlow(): Flow<Long>
    suspend fun setLastDismissedAnnouncementId(id: Long)

    // ─── Profile picture visibility (synced, server first) ─────────────────────
    // Unlike the other set* functions: the server applies it first, and the local value only
    // changes on success, so the screen never shows a privacy level that is not active yet.
    fun getProfilePicVisibilityFlow(): Flow<ProfilePicVisibility>
    suspend fun setProfilePicVisibility(visibility: ProfilePicVisibility): EmptyDataResult<DataError>

    /**
     * Who may see each tag group of the own profile (user, 2026-12-03): group id to the user's
     * own choice; a group missing here uses its default from the catalog.
     */
    fun getTagVisibilityFlow(): Flow<Map<String, ProfilePicVisibility>>

    /** Sets who sees [groupId]; the whole map is saved on the server first, then stored here. */
    suspend fun setTagVisibility(groupId: String, visibility: ProfilePicVisibility): EmptyDataResult<DataError>

    // ─── Location-based notifications (plans/LOCATION_NOTIFICATIONS_PLAN.md) ───

    /** The own notification areas; only the server sees them. */
    fun getNotificationAreasFlow(): Flow<List<NotificationArea>>

    /** Replaces all areas: saved on the server first (it checks the limits), then stored here. */
    suspend fun setNotificationAreas(areas: List<NotificationArea>): EmptyDataResult<DataError>

    /** Which new public events push; saved here at once, the server follows. */
    fun getPublicEventPushFlow(): Flow<PublicEventPush>
    suspend fun setPublicEventPush(value: PublicEventPush)


    // ─── Pinned chats (synced) ─────────────────────────────────────────────────
    // Local reads and writes only, newest pin first. ChatListRepository.setPinnedChat writes
    // here and then pushes the whole list to the server itself.
    fun getPinnedChatsFlow(): Flow<List<PinnedChat>>
    suspend fun getPinnedChats(): List<PinnedChat>
    suspend fun addPinnedChat(chat: PinnedChat)
    suspend fun removePinnedChat(chatId: String)

    // ─── This device only ──────────────────────────────────────────────────────
    fun getDemoModeFlow(): Flow<Boolean>
    suspend fun saveDemoMode(value: Boolean)
    fun getSlowGameConnectionFlow(): Flow<Boolean>
    suspend fun saveSlowGameConnection(value: Boolean)


    fun getEventsViewModeFlow(): Flow<EventsViewMode>
    suspend fun saveEventsViewMode(mode: EventsViewMode)

    fun getDraft(chatId: String): Flow<String?>
    /**
     * Stores the chat's unsent text. Fire and forget: runs in the app-wide scope, so it also
     * finishes when called while the chat screen is going away (ChatViewModel.onCleared).
     */
    fun saveDraft(chatId: String, string: String)
}
