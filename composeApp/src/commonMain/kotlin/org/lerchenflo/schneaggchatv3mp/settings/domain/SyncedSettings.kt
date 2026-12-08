package org.lerchenflo.schneaggchatv3mp.settings.domain

import org.lerchenflo.schneaggchatv3mp.datasource.preferences.PinnedChat

/**
 * The per-user app settings the server syncs across every device of this account, as applied by
 * [org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository.applyServerSettings].
 * Domain copy of the network DTO `PersonalUserSettings`, field for field:
 * theme/language/mapStyle/profilePicVisibility stay the enum's name as a string, a null [quickReactions]
 * or [navigationBar] means "never customised", a null [sortMapUsersByPinned] or [mapSightingPush] means "the server doesn't
 * store it yet",
 * [lastContributePopupShown] 0 means "never seeded" and [lastDismissedAnnouncementId] 0 means
 * "no announcement dismissed yet".
 */
data class SyncedSettings(
    val mdFormat: Boolean,
    val highlightTodaysMessageTimestamp: Boolean,
    val theme: String,
    val language: String,
    val mergeMapLocations: Boolean,
    val mergeMapUsers: Boolean,
    val sortMapUsersByPinned: Boolean?,
    val mapSightingPush: Boolean?,
    val mapStyle: String,
    val pinnedChats: List<PinnedChat>,
    val quickReactions: List<String>?,
    val navigationBar: List<NavigationBarEntry>?,
    val developerSettings: Boolean,
    val lastContributePopupShown: Long,
    val lastDismissedAnnouncementId: Long,
    val profilePicVisibility: String,
    /** Group id to the visibility name the user chose; a missing group uses its default. */
    val tagVisibility: Map<String, String>,
    val notificationAreas: List<NotificationArea>,
    /** A [PublicEventPush] name. */
    val publicEventPush: String,
)
