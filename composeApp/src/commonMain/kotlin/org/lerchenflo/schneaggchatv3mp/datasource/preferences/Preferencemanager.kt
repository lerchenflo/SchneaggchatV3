package org.lerchenflo.schneaggchatv3mp.datasource.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import eu.anifantakis.lib.ksafe.KSafe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.lerchenflo.schneaggchatv3mp.BASE_SERVER_URL
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.chat.domain.DEFAULT_QUICK_REACTIONS
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.TokenPair
import org.lerchenflo.schneaggchatv3mp.settings.domain.DEFAULT_NAVIGATION_BAR
import org.lerchenflo.schneaggchatv3mp.settings.domain.EventsViewMode
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import org.lerchenflo.schneaggchatv3mp.settings.domain.ProfilePicVisibility
import org.lerchenflo.schneaggchatv3mp.settings.domain.NavigationBarEntry
import org.lerchenflo.schneaggchatv3mp.settings.domain.NotificationArea
import org.lerchenflo.schneaggchatv3mp.settings.domain.PublicEventPush
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.NavigationBarEntryDto
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.NotificationAreaDto
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.toNavigationBar
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.toNavigationBarDtos
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.toNotificationArea
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.toNotificationAreaDto
import org.lerchenflo.schneaggchatv3mp.settings.domain.SyncedSettings
import org.lerchenflo.schneaggchatv3mp.settings.domain.ThemeSetting

class Preferencemanager(
    private val prefs: DataStore<Preferences>,
    private val securePrefs: KSafe,
    private val loggingRepository: Logger,
) {

    private val json = Json {
        ignoreUnknownKeys = true
    }

    // ========== SECURE STORAGE (KSafe - Encrypted) ==========

    enum class SecureKey(val key: String) {
        ACCESS_TOKEN("access_token"),
        REFRESH_TOKEN("refresh_token"),
        OWN_ID("own_id");

        companion object {
            fun getAllKeys(): List<String> = entries.map { it.key }
        }
    }

    // Key under which the pre-E2E push decryption key used to live. Only referenced to purge it.
    private val legacyEncryptionKey = "encryption_key"

    suspend fun saveTokens(tokenPair: TokenPair) {
        try {
            //loggingRepository.logDebug("Secure storage: Saving access token")
            securePrefs.put(SecureKey.ACCESS_TOKEN.key, tokenPair.accessToken)
            
            //loggingRepository.logDebug("Secure storage: Saving refresh token")
            securePrefs.put(SecureKey.REFRESH_TOKEN.key, tokenPair.refreshToken)
            
            // Installs from before push encryption was removed still hold the old shared key.
            // Drop it on the next login/refresh so nothing derived from the server secret lingers.
            securePrefs.delete(legacyEncryptionKey)

            //loggingRepository.logInfo("Secure storage: All tokens saved successfully")
        } catch (e: Exception) {
            loggingRepository.logError("Secure storage: Failed to save tokens - ${e.message}")
            throw e // Re-throw to maintain existing error handling behavior
        }
    }

    suspend fun getTokens(): TokenPair {
        val accessToken = securePrefs.get(SecureKey.ACCESS_TOKEN.key, "")
        val refreshToken = securePrefs.get(SecureKey.REFRESH_TOKEN.key, "")

        return TokenPair(
            accessToken = accessToken,
            refreshToken = refreshToken,
        )
    }

    suspend fun saveOWNID(ownid: String) {
        securePrefs.put(SecureKey.OWN_ID.key, ownid)
    }

    suspend fun getOWNID(): String {
        return securePrefs.get(SecureKey.OWN_ID.key, "")
    }


    /**
     * Drops the session credentials (both tokens, own id) and the legacy push key, nothing else. Logout calls this first,
     * before the server-side session kill and the data wipe, so a throw anywhere later can never
     * leave a usable session on disk (see AUTH_SESSION_REBUILD_PLAN R11).
     */
    suspend fun clearSessionCredentials() {
        SecureKey.entries.forEach { secureKey ->
            securePrefs.delete(secureKey.key)
        }
        securePrefs.delete(legacyEncryptionKey)
    }

    suspend fun clearAll() {
        // Clear secure storage (tokens, ownId)
        clearSessionCredentials()

        // Clear all DataStore preferences
        val serverUrl = getServerUrl() // save before clearing
        val language = getLanguageSetting()

        prefs.edit { it.clear() }

        saveServerUrl(serverUrl)       // restore after clearing
        saveLanguageSetting(language)
    }

    // ========== NON-SECURE STORAGE (DataStore - Preferences) ==========

    internal object PrefsKeys {
        val MD_FORMAT = booleanPreferencesKey("md_format")
        val HIGHLIGHT_TODAYS_MESSAGE_TIMESTAMP = booleanPreferencesKey("highlight_todays_message_timestamp")
        val THEME = intPreferencesKey("theme")
        val LANGUAGE = intPreferencesKey("language")
        val SERVER_URL = stringPreferencesKey("server_url")
        val DEVELOPER_SETTINGS = booleanPreferencesKey("developer_settings")
        val MERGE_MAP_LOCATIONS = booleanPreferencesKey("merge_map_locations")
        val DEMO_MODE = booleanPreferencesKey("demo_mode")
        val MERGE_MAP_USERS = booleanPreferencesKey("merge_map_users")
        val SORT_MAP_USERS_BY_PINNED = booleanPreferencesKey("sort_map_users_by_pinned")
        val MAP_SIGHTING_PUSH = booleanPreferencesKey("map_sighting_push")
        val SAVE_RECEIVED_IMAGES_TO_GALLERY = booleanPreferencesKey("save_received_images_to_gallery")
        val RECEIVED_IMAGES_GALLERY_START = longPreferencesKey("received_images_gallery_start")
        val MAP_STYLE = intPreferencesKey("map_style")
        val PINNED_CHATS = stringPreferencesKey("pinned_chats")
        val QUICK_REACTIONS = stringPreferencesKey("quick_reactions")
        val NAVIGATION_BAR = stringPreferencesKey("navigation_bar")
        // New key with the chat migration: drafts from before it are not read (user, 2026-12-05)
        val CHAT_DRAFTS = stringPreferencesKey("chat_drafts")
        val LAST_STARTED_VERSION = stringPreferencesKey("last_started_version")
        // Notifications posted before the chat migration carry user ids; cleared once
        val PRE_CHAT_NOTIFICATIONS_CLEARED = booleanPreferencesKey("pre_chat_notifications_cleared")
        val LAST_CONTRIBUTE_POPUP_SHOWN = longPreferencesKey("last_contribute_popup_shown")
        val LAST_DISMISSED_ANNOUNCEMENT_ID = longPreferencesKey("last_dismissed_announcement_id")
        val PROFILE_PIC_VISIBILITY = stringPreferencesKey("profile_pic_visibility")
        val TAG_VISIBILITY = stringPreferencesKey("tag_visibility_by_group")
        val NOTIFICATION_AREAS = stringPreferencesKey("notification_areas")
        val PUBLIC_EVENT_PUSH = stringPreferencesKey("public_event_push")
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
        val ONBOARDING_SEEN_TOUR_TAGS = stringSetPreferencesKey("onboarding_seen_tour_tags")
        val PRIVACY_SETUP_SEEN_VERSION = stringPreferencesKey("privacy_setup_seen_version")
        val EVENTS_VIEW_MODE = stringPreferencesKey("events_view_mode")
        val FEEDBACK_LAST_SYNC_SERVER_TIME = longPreferencesKey("feedback_last_sync_server_time")
        /** Board-wide "last seen" from before the per-tab values (2026-11-18); only read as each tab's start value. */
        val FEEDBACK_LAST_SEEN = longPreferencesKey("feedback_last_seen")
        val FEEDBACK_VIEWER_IS_ADMIN = booleanPreferencesKey("feedback_viewer_is_admin")
        val TAG_CATALOG_VERSION = longPreferencesKey("tag_catalog_version")
    }

    // Markdown Format
    suspend fun saveUseMd(value: Boolean) {
        prefs.edit { it[PrefsKeys.MD_FORMAT] = value }
    }

    fun getUseMdFlow(): Flow<Boolean> = prefs.data.map { prefs ->
        prefs[PrefsKeys.MD_FORMAT] ?: true //Default to true
    }

    // Highlight Today's Message Timestamp
    suspend fun saveHighlightTodaysMessageTimestamp(value: Boolean) {
        prefs.edit { it[PrefsKeys.HIGHLIGHT_TODAYS_MESSAGE_TIMESTAMP] = value }
    }

    fun getHighlightTodaysMessageTimestampFlow(): Flow<Boolean> = prefs.data.map { prefs ->
        prefs[PrefsKeys.HIGHLIGHT_TODAYS_MESSAGE_TIMESTAMP] ?: false
    }

    suspend fun getHighlightTodaysMessageTimestamp(): Boolean {
        return prefs.data.first()[PrefsKeys.HIGHLIGHT_TODAYS_MESSAGE_TIMESTAMP] ?: false
    }

    // Theme methods
    suspend fun saveThemeSetting(theme: ThemeSetting) {
        prefs.edit { it[PrefsKeys.THEME] = theme.ordinal }
    }

    fun getThemeFlow(): Flow<ThemeSetting> = prefs.data.map { prefs ->
        val ordinal = prefs[PrefsKeys.THEME] ?: ThemeSetting.SYSTEM.ordinal
        ThemeSetting.entries.getOrNull(ordinal) ?: ThemeSetting.SYSTEM
    }

    suspend fun getThemeSetting(): ThemeSetting {
        val ordinal = prefs.data.first()[PrefsKeys.THEME] ?: ThemeSetting.SYSTEM.ordinal
        return ThemeSetting.entries.getOrNull(ordinal) ?: ThemeSetting.SYSTEM
    }

    // Language methods
    suspend fun saveLanguageSetting(language: LanguageSetting) {
        prefs.edit { it[PrefsKeys.LANGUAGE] = language.ordinal }
    }

    fun getLanguageFlow(): Flow<LanguageSetting> = prefs.data.map { prefs ->
        val ordinal = prefs[PrefsKeys.LANGUAGE] ?: LanguageSetting.SYSTEM.ordinal
        LanguageSetting.entries.getOrNull(ordinal) ?: LanguageSetting.SYSTEM
    }

    suspend fun getLanguageSetting(): LanguageSetting {
        val ordinal = prefs.data.first()[PrefsKeys.LANGUAGE] ?: LanguageSetting.SYSTEM.ordinal
        return LanguageSetting.entries.getOrNull(ordinal) ?: LanguageSetting.SYSTEM
    }

    // Server URL methods
    suspend fun saveServerUrl(url: String) {
        prefs.edit { it[PrefsKeys.SERVER_URL] = url }
    }

    fun getServerUrlFlow(): Flow<String> = prefs.data.map { prefs ->
        prefs[PrefsKeys.SERVER_URL] ?: BASE_SERVER_URL
    }

    suspend fun getServerUrl(): String {
        return prefs.data.first()[PrefsKeys.SERVER_URL] ?: BASE_SERVER_URL
    }

    suspend fun buildServerUrl(endpoint: String): String {
        if (endpoint.startsWith("http", ignoreCase = true)) return endpoint
        val base = getServerUrl().trimEnd('/')
        val ep = if (endpoint.startsWith("/")) endpoint else "/$endpoint"
        return base + ep
    }

    // Developer Settings
    suspend fun saveDevSettings(value: Boolean) {
        prefs.edit { it[PrefsKeys.DEVELOPER_SETTINGS] = value }
    }

    suspend fun getDevSettings(): Boolean {
        return prefs.data.first()[PrefsKeys.DEVELOPER_SETTINGS] ?: false
    }

    fun getDevSettingsFlow(): Flow<Boolean> = prefs.data.map { prefs ->
        prefs[PrefsKeys.DEVELOPER_SETTINGS] ?: false
    }

    // Demo mode: hides the offline and test-server bars, e.g. for store screenshots
    suspend fun saveDemoMode(value: Boolean) {
        prefs.edit { it[PrefsKeys.DEMO_MODE] = value }
    }

    fun getDemoModeFlow(): Flow<Boolean> = prefs.data.map { prefs ->
        prefs[PrefsKeys.DEMO_MODE] ?: false
    }

    // Merge map locations when zooming
    suspend fun saveMergeMapLocations(value: Boolean) {
        prefs.edit { it[PrefsKeys.MERGE_MAP_LOCATIONS] = value }
    }

    fun getMergeMapLocationsFlow(): Flow<Boolean> = prefs.data.map { prefs ->
        prefs[PrefsKeys.MERGE_MAP_LOCATIONS] ?: true //Default to true
    }

    // Merge map users when zooming
    suspend fun saveMergeMapUsers(value: Boolean) {
        prefs.edit { it[PrefsKeys.MERGE_MAP_USERS] = value }
    }

    fun getMergeMapUsersFlow(): Flow<Boolean> = prefs.data.map { prefs ->
        prefs[PrefsKeys.MERGE_MAP_USERS] ?: true //Default to true
    }

    // Received images of others are copied into the gallery (this device only, not synced)
    suspend fun saveSaveReceivedImagesToGallery(value: Boolean) {
        prefs.edit { it[PrefsKeys.SAVE_RECEIVED_IMAGES_TO_GALLERY] = value }
    }

    fun getSaveReceivedImagesToGalleryFlow(): Flow<Boolean> = prefs.data.map { prefs ->
        prefs[PrefsKeys.SAVE_RECEIVED_IMAGES_TO_GALLERY] ?: true //Default on
    }

    // Images sent before this moment are never copied into the gallery, null until first set
    suspend fun saveReceivedImagesGalleryStart(epochMillis: Long) {
        prefs.edit { it[PrefsKeys.RECEIVED_IMAGES_GALLERY_START] = epochMillis }
    }

    suspend fun getReceivedImagesGalleryStart(): Long? =
        prefs.data.first()[PrefsKeys.RECEIVED_IMAGES_GALLERY_START]

    // Pinned friends first in the map's friends bar
    suspend fun saveSortMapUsersByPinned(value: Boolean) {
        prefs.edit { it[PrefsKeys.SORT_MAP_USERS_BY_PINNED] = value }
    }

    fun getSortMapUsersByPinnedFlow(): Flow<Boolean> = prefs.data.map { prefs ->
        prefs[PrefsKeys.SORT_MAP_USERS_BY_PINNED] ?: true //Default to true
    }

    // Push when police or a mobile radar is seen
    suspend fun saveMapSightingPush(value: Boolean) {
        prefs.edit { it[PrefsKeys.MAP_SIGHTING_PUSH] = value }
    }

    fun getMapSightingPushFlow(): Flow<Boolean> = prefs.data.map { prefs ->
        prefs[PrefsKeys.MAP_SIGHTING_PUSH] ?: false //Opt-in, same default as the server
    }

    // Map style
    suspend fun saveMapStyleSetting(style: MapStyleSetting) {
        prefs.edit { it[PrefsKeys.MAP_STYLE] = style.ordinal }
    }

    fun getMapStyleSettingFlow(): Flow<MapStyleSetting> = prefs.data.map { prefs ->
        val ordinal = prefs[PrefsKeys.MAP_STYLE] ?: MapStyleSetting.LIBERTY.ordinal
        MapStyleSetting.entries.getOrNull(ordinal) ?: MapStyleSetting.LIBERTY
    }

    fun getMapStyleUrlFlow(): Flow<String> = getMapStyleSettingFlow().map { it.tileUrl }

    // Profile picture visibility. Stored by enum name; only written once the server applied it
    suspend fun saveProfilePicVisibility(visibility: ProfilePicVisibility) {
        prefs.edit { it[PrefsKeys.PROFILE_PIC_VISIBILITY] = visibility.name }
    }

    fun getProfilePicVisibilityFlow(): Flow<ProfilePicVisibility> = prefs.data.map { prefs ->
        ProfilePicVisibility.fromName(prefs[PrefsKeys.PROFILE_PIC_VISIBILITY])
    }

    // Who may see each tag group (group id to enum name, only the user's own choices). Only
    // written once the server applied it
    suspend fun saveTagVisibility(byGroup: Map<String, ProfilePicVisibility>) {
        prefs.edit { it[PrefsKeys.TAG_VISIBILITY] = json.encodeToString(byGroup.mapValues { (_, visibility) -> visibility.name }) }
    }

    fun getTagVisibilityFlow(): Flow<Map<String, ProfilePicVisibility>> = prefs.data.map { prefs ->
        decodeTagVisibility(prefs[PrefsKeys.TAG_VISIBILITY])
    }

    /** Unknown values are dropped, so that group falls back to its default. */
    private fun decodeTagVisibility(raw: String?): Map<String, ProfilePicVisibility> {
        val names = raw?.let { runCatching { json.decodeFromString<Map<String, String>>(it) }.getOrNull() }.orEmpty()
        return names.mapNotNull { (groupId, name) ->
            ProfilePicVisibility.entries.firstOrNull { it.name == name }?.let { groupId to it }
        }.toMap()
    }

    // Areas the radar and event pushes come from. Only written once the server applied them
    suspend fun saveNotificationAreas(areas: List<NotificationArea>) {
        prefs.edit { it[PrefsKeys.NOTIFICATION_AREAS] = json.encodeToString(areas.map { area -> area.toNotificationAreaDto() }) }
    }

    fun getNotificationAreasFlow(): Flow<List<NotificationArea>> = prefs.data.map { prefs ->
        prefs[PrefsKeys.NOTIFICATION_AREAS]
            ?.let { raw -> runCatching { json.decodeFromString<List<NotificationAreaDto>>(raw) }.getOrNull() }
            .orEmpty()
            .map { it.toNotificationArea() }
    }

    // Which new public events push
    suspend fun savePublicEventPush(value: PublicEventPush) {
        prefs.edit { it[PrefsKeys.PUBLIC_EVENT_PUSH] = value.name }
    }

    fun getPublicEventPushFlow(): Flow<PublicEventPush> = prefs.data.map { prefs ->
        PublicEventPush.fromName(prefs[PrefsKeys.PUBLIC_EVENT_PUSH])
    }

    // Events tab: last selected list/day/upcoming/month view. Stored by enum name (not ordinal) so
    // reordering or inserting a view mode later can't silently remap a saved choice.
    suspend fun saveEventsViewMode(mode: EventsViewMode) {
        prefs.edit { it[PrefsKeys.EVENTS_VIEW_MODE] = mode.name }
    }

    fun getEventsViewModeFlow(): Flow<EventsViewMode> = prefs.data.map { prefs ->
        val saved = prefs[PrefsKeys.EVENTS_VIEW_MODE]
        EventsViewMode.entries.firstOrNull { it.name == saved } ?: EventsViewMode.UPCOMING
    }

    suspend fun saveLastStartedVersion(value: String) {
        prefs.edit { it[PrefsKeys.LAST_STARTED_VERSION] = value }
    }

    suspend fun getLastStartedVersion(): String {
        return prefs.data.first()[PrefsKeys.LAST_STARTED_VERSION] ?: ""
    }

    suspend fun isPreChatNotificationsCleared(): Boolean =
        prefs.data.first()[PrefsKeys.PRE_CHAT_NOTIFICATIONS_CLEARED] ?: false

    suspend fun setPreChatNotificationsCleared() {
        prefs.edit { it[PrefsKeys.PRE_CHAT_NOTIFICATIONS_CLEARED] = true }
    }


    suspend fun saveLastContributePopupShown(epochMillis: Long) {
        prefs.edit { it[PrefsKeys.LAST_CONTRIBUTE_POPUP_SHOWN] = epochMillis }
    }

    /**
     * 0 when nothing has been stored yet - the server seeds this at registration and via
     * migration, and this local value is overwritten by [applySyncedSettings] on the next sync.
     * The caller treats 0 defensively as "seed now" in case that sync hasn't landed yet, so the
     * popup only appears one interval later, never right on first launch.
     */
    suspend fun getLastContributePopupShown(): Long {
        return prefs.data.first()[PrefsKeys.LAST_CONTRIBUTE_POPUP_SHOWN] ?: 0L
    }

    // Last dismissed announcement (synced)
    fun getLastDismissedAnnouncementIdFlow(): Flow<Long> = prefs.data.map { prefs ->
        prefs[PrefsKeys.LAST_DISMISSED_ANNOUNCEMENT_ID] ?: 0L
    }

    suspend fun saveLastDismissedAnnouncementId(id: Long) {
        prefs.edit { it[PrefsKeys.LAST_DISMISSED_ANNOUNCEMENT_ID] = id }
    }

    // Feedback board sync (local only, per device). All times are server times, never the device clock.

    /** Saves the result of a successful feedback sync: its server time and the viewer's admin flag. */
    suspend fun saveFeedbackSyncResult(serverTime: Long, viewerIsAdmin: Boolean) {
        prefs.edit {
            it[PrefsKeys.FEEDBACK_LAST_SYNC_SERVER_TIME] = serverTime
            it[PrefsKeys.FEEDBACK_VIEWER_IS_ADMIN] = viewerIsAdmin
        }
    }

    /** Server time of the last successful feedback sync, null before the first one. */
    suspend fun getFeedbackLastSyncServerTime(): Long? =
        prefs.data.first()[PrefsKeys.FEEDBACK_LAST_SYNC_SERVER_TIME]

    // Catalog version of the last applied tag catalog sync page
    suspend fun saveTagCatalogVersion(version: Long) {
        prefs.edit { it[PrefsKeys.TAG_CATALOG_VERSION] = version }
    }

    /** Null before the first tag catalog sync. */
    suspend fun getTagCatalogVersion(): Long? =
        prefs.data.first()[PrefsKeys.TAG_CATALOG_VERSION]

    fun getFeedbackViewerIsAdminFlow(): Flow<Boolean> = prefs.data.map { prefs ->
        prefs[PrefsKeys.FEEDBACK_VIEWER_IS_ADMIN] ?: false
    }

    private fun feedbackTabLastSeenKey(tab: String) = longPreferencesKey("feedback_last_seen_tab_$tab")

    /**
     * Server time each feedback board tab was last opened at, 0 if never. A tab without its own value
     * starts from the old board-wide one, so the update does not mark old entries as new.
     */
    fun getFeedbackTabsLastSeenFlow(tabs: List<String>): Flow<Map<String, Long>> = prefs.data.map { prefs ->
        val boardWide = prefs[PrefsKeys.FEEDBACK_LAST_SEEN] ?: 0L
        tabs.associateWith { tab -> prefs[feedbackTabLastSeenKey(tab)] ?: boardWide }
    }

    suspend fun saveFeedbackTabLastSeen(tab: String, serverTime: Long) {
        prefs.edit { it[feedbackTabLastSeenKey(tab)] = serverTime }
    }

    // Onboarding Seen
    suspend fun setOnboardingSeen(value: Boolean) {
        prefs.edit { it[PrefsKeys.ONBOARDING_SEEN] = value }
    }

    suspend fun getOnboardingSeen(): Boolean {
        return prefs.data.first()[PrefsKeys.ONBOARDING_SEEN] ?: false
    }

    fun getOnboardingSeenFlow(): Flow<Boolean> = prefs.data.map { prefs ->
        prefs[PrefsKeys.ONBOARDING_SEEN] ?: false
    }

    fun getSeenTourTagsFlow(): Flow<Set<String>> = prefs.data.map { prefs ->
        prefs[PrefsKeys.ONBOARDING_SEEN_TOUR_TAGS] ?: emptySet()
    }

    suspend fun addSeenTourTags(tags: Set<String>) {
        prefs.edit { it[PrefsKeys.ONBOARDING_SEEN_TOUR_TAGS] = it[PrefsKeys.ONBOARDING_SEEN_TOUR_TAGS].orEmpty() + tags }
    }

    suspend fun clearSeenTourTags() {
        prefs.edit { it.remove(PrefsKeys.ONBOARDING_SEEN_TOUR_TAGS) }
    }

    // Privacy setup: version last opened on this device
    fun getPrivacySetupSeenVersionFlow(): Flow<String?> = prefs.data.map { it[PrefsKeys.PRIVACY_SETUP_SEEN_VERSION] }

    suspend fun setPrivacySetupSeenVersion(version: String) {
        prefs.edit { it[PrefsKeys.PRIVACY_SETUP_SEEN_VERSION] = version }
    }

    suspend fun clearPrivacySetupSeenVersion() {
        prefs.edit { it.remove(PrefsKeys.PRIVACY_SETUP_SEEN_VERSION) }
    }



    // Pinned Chats - Stored as JSON
    suspend fun addPinnedChat(chat: PinnedChat) {
        val currentChats = getPinnedChats().toMutableList()

        // Remove existing entry for this ID to avoid duplicates
        currentChats.removeAll { it.chatId == chat.chatId }

        // Add new chat
        currentChats.add(chat)

        // Save to DataStore as JSON
        prefs.edit {
            it[PrefsKeys.PINNED_CHATS] = json.encodeToString(currentChats)
        }
    }

    suspend fun removePinnedChat(chatId: String) {
        val currentChats = getPinnedChats().toMutableList()
        currentChats.removeAll { it.chatId == chatId }

        prefs.edit {
            it[PrefsKeys.PINNED_CHATS] = json.encodeToString(currentChats)
        }
    }

    fun getPinnedChatsFlow(): Flow<List<PinnedChat>> = prefs.data.map { prefs ->
        val chatsJson = prefs[PrefsKeys.PINNED_CHATS] ?: ""
        if (chatsJson.isEmpty()) {
            emptyList()
        } else {
            try {
                json.decodeFromString<List<PinnedChat>>(chatsJson)
                    .sortedByDescending { it.pinTimePoint }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    suspend fun getPinnedChats(): List<PinnedChat> {
        val chatsJson = prefs.data.first()[PrefsKeys.PINNED_CHATS] ?: ""
        return if (chatsJson.isEmpty()) {
            emptyList()
        } else {
            try {
                json.decodeFromString<List<PinnedChat>>(chatsJson)
                    .sortedByDescending { it.pinTimePoint }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    // Quick Reactions - Stored as JSON. A missing key means "never customised" and falls back to
    // DEFAULT_QUICK_REACTIONS; a stored empty list is a deliberate "show no quick reactions" and
    // is kept as such, which is why this can't use the `?: ""` + isEmpty() shape the lists above do.
    suspend fun saveQuickReactions(reactions: List<String>) {
        prefs.edit {
            it[PrefsKeys.QUICK_REACTIONS] = json.encodeToString(reactions)
        }
    }

    /** Drops the customised list so [getQuickReactionsFlow] falls back to the defaults again. */
    suspend fun clearQuickReactions() {
        prefs.edit {
            it.remove(PrefsKeys.QUICK_REACTIONS)
        }
    }

    fun getQuickReactionsFlow(): Flow<List<String>> = prefs.data.map { prefs ->
        decodeQuickReactions(prefs[PrefsKeys.QUICK_REACTIONS])
    }

    suspend fun getQuickReactions(): List<String> {
        return decodeQuickReactions(prefs.data.first()[PrefsKeys.QUICK_REACTIONS])
    }

    private fun decodeQuickReactions(stored: String?): List<String> {
        if (stored == null) return DEFAULT_QUICK_REACTIONS
        return try {
            json.decodeFromString<List<String>>(stored)
        } catch (e: Exception) {
            DEFAULT_QUICK_REACTIONS
        }
    }

    // Bottom navigation - a missing key means "never customised", like the quick reactions
    suspend fun saveNavigationBar(entries: List<NavigationBarEntry>) {
        prefs.edit { it[PrefsKeys.NAVIGATION_BAR] = json.encodeToString(entries.toNavigationBarDtos()) }
    }

    /** Drops the customised bar so [getNavigationBarFlow] falls back to the default again. */
    suspend fun clearNavigationBar() {
        prefs.edit { it.remove(PrefsKeys.NAVIGATION_BAR) }
    }

    fun getNavigationBarFlow(): Flow<List<NavigationBarEntry>> = prefs.data.map { prefs ->
        prefs[PrefsKeys.NAVIGATION_BAR]
            ?.let { raw -> runCatching { json.decodeFromString<List<NavigationBarEntryDto>>(raw) }.getOrNull() }
            ?.toNavigationBar()
            ?: DEFAULT_NAVIGATION_BAR
    }

    // ========== SYNCED SETTINGS (applied from the server, overwriting local values) ==========

    /**
     * Overwrites every server-synced preference with the server's authoritative values, in one
     * DataStore edit so observers see a single coherent update. Language is deliberately excluded -
     * applying a new language has to go through LanguageService/LanguageManager to actually switch
     * the platform locale, so SettingsRepository.applyServerSettings handles that field separately.
     */
    suspend fun applySyncedSettings(settings: SyncedSettings) {
        val theme = ThemeSetting.entries.firstOrNull { it.name == settings.theme } ?: ThemeSetting.SYSTEM
        val mapStyle = MapStyleSetting.entries.firstOrNull { it.name == settings.mapStyle } ?: MapStyleSetting.LIBERTY

        prefs.edit {
            it[PrefsKeys.MD_FORMAT] = settings.mdFormat
            it[PrefsKeys.HIGHLIGHT_TODAYS_MESSAGE_TIMESTAMP] = settings.highlightTodaysMessageTimestamp
            it[PrefsKeys.THEME] = theme.ordinal
            it[PrefsKeys.MERGE_MAP_LOCATIONS] = settings.mergeMapLocations
            it[PrefsKeys.MERGE_MAP_USERS] = settings.mergeMapUsers
            // Null from a server that doesn't store this field yet - keep the local value
            settings.sortMapUsersByPinned?.let { value -> it[PrefsKeys.SORT_MAP_USERS_BY_PINNED] = value }
            settings.mapSightingPush?.let { value -> it[PrefsKeys.MAP_SIGHTING_PUSH] = value }
            it[PrefsKeys.MAP_STYLE] = mapStyle.ordinal
            it[PrefsKeys.PINNED_CHATS] = json.encodeToString(settings.pinnedChats)
            // A null from the server means "never customised" - drop the key entirely so the
            // defaults apply again, rather than storing an empty list ("show none").
            val quickReactions = settings.quickReactions
            if (quickReactions == null) {
                it.remove(PrefsKeys.QUICK_REACTIONS)
            } else {
                it[PrefsKeys.QUICK_REACTIONS] = json.encodeToString(quickReactions)
            }
            val navigationBar = settings.navigationBar
            if (navigationBar == null) {
                it.remove(PrefsKeys.NAVIGATION_BAR)
            } else {
                it[PrefsKeys.NAVIGATION_BAR] = json.encodeToString(navigationBar.toNavigationBarDtos())
            }
            it[PrefsKeys.DEVELOPER_SETTINGS] = settings.developerSettings
            it[PrefsKeys.LAST_CONTRIBUTE_POPUP_SHOWN] = settings.lastContributePopupShown
            // A dismissal made offline is undone here - the announcement simply shows once more
            it[PrefsKeys.LAST_DISMISSED_ANNOUNCEMENT_ID] = settings.lastDismissedAnnouncementId
            it[PrefsKeys.PROFILE_PIC_VISIBILITY] = ProfilePicVisibility.fromName(settings.profilePicVisibility).name
            it[PrefsKeys.TAG_VISIBILITY] = json.encodeToString(settings.tagVisibility)
            it[PrefsKeys.NOTIFICATION_AREAS] = json.encodeToString(settings.notificationAreas.map { area -> area.toNotificationAreaDto() })
            it[PrefsKeys.PUBLIC_EVENT_PUSH] = PublicEventPush.fromName(settings.publicEventPush).name
        }
    }

    // Drafts - Stored as JSON, one entry per chat

    /** Sets or (empty text) removes the draft of [draft]'s chat. */
    suspend fun addDraft(draft: Draft) {
        val currentDrafts = getDrafts().filterNot { it.chatId == draft.chatId }.toMutableList()
        if (draft.string.isNotEmpty()) currentDrafts.add(draft)

        prefs.edit {
            it[PrefsKeys.CHAT_DRAFTS] = json.encodeToString(currentDrafts)
        }
    }

    fun getDraftsFlow(chatId: String): Flow<String?> = prefs.data.map { prefs ->
        decodeDrafts(prefs).find { it.chatId == chatId }?.string
    }

    suspend fun getDrafts(): List<Draft> = decodeDrafts(prefs.data.first())

    private fun decodeDrafts(prefs: Preferences): List<Draft> {
        val stored = prefs[PrefsKeys.CHAT_DRAFTS]?.takeIf { it.isNotEmpty() } ?: return emptyList()
        return try {
            json.decodeFromString<List<Draft>>(stored)
        } catch (e: Exception) {
            emptyList()
        }
    }
}

@Serializable
data class PinnedChat(
    /** A DIRECT or GROUP chat. */
    val chatId: String,
    val pinTimePoint: Long
)
@Serializable
data class Draft(
    /** A DIRECT or GROUP chat. */
    val chatId: String,
    val string: String
)