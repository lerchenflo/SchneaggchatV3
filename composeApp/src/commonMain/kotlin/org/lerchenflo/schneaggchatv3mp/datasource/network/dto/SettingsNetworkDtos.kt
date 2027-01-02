package org.lerchenflo.schneaggchatv3mp.datasource.network.dto

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.PinnedChat
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong

/**
 * Per-user app settings, synced across every device of this account. Mirrors the server's
 * PersonalUserSettings 1:1 - theme/language/mapStyle are sent as the enum's [Enum.name], since
 * the server treats them as opaque strings and never interprets them.
 */
@Serializable
data class PersonalUserSettings(
    val mdFormat: Boolean = true,
    val highlightTodaysMessageTimestamp: Boolean = false,

    val theme: String = "SYSTEM",
    val language: String = "SYSTEM",

    val mergeMapLocations: Boolean = true,
    val mergeMapUsers: Boolean = true,
    // Null while the server doesn't store this field yet (see SchneaggchatV3server/Todo.md),
    // so a sync can't reset the local value to a default
    val sortMapUsersByPinned: Boolean? = null,
    // Same as sortMapUsersByPinned. The server skips the police and radar push when this is off
    val mapSightingPush: Boolean? = null,
    // Same as sortMapUsersByPinned. Shows the quick snap button in the chats
    val quickSnap: Boolean? = null,
    val mapStyle: String = "LIBERTY",

    val pinnedChats: List<PinnedChat> = emptyList(),

    // Quick reaction emojis for the message long-press popup. Null means "never customised",
    // so the client falls back to DEFAULT_QUICK_REACTIONS and keeps following that set as it
    // changes; an empty list is a deliberate "show none" and is stored as such.
    val quickReactions: List<String>? = null,

    // Order and visibility of the bottom navigation. Null means "never customised" like quickReactions
    val navigationBar: List<NavigationBarEntryDto>? = null,

    val developerSettings: Boolean = false,

    // Who may see the own profile picture: PUBLIC, FRIENDS_AND_GROUPS or FRIENDS
    val profilePicVisibility: String = "FRIENDS_AND_GROUPS",

    // Who may see each tag group: group id to PUBLIC, FRIENDS_AND_GROUPS or FRIENDS, only the
    // user's own choices (a missing group uses its default from the catalog)
    val tagVisibility: Map<String, String> = emptyMap(),

    // Areas the radar and event pushes come from (plans/LOCATION_NOTIFICATIONS_PLAN.md)
    val notificationAreas: List<NotificationAreaDto> = emptyList(),

    // Push for a new public event: OFF, HOBBIES or ALL
    val publicEventPush: String = "ALL",

    // What the user has already seen on any device
    val seen: SeenStateDto = SeenStateDto(),
)

/**
 * What the user has already seen, see SeenState for the fields. Always sent as a whole: the server
 * adds it to what it has stored (tags added up, the higher number, time or version wins), so a
 * default value changes nothing there.
 */
@Serializable
data class SeenStateDto(
    val onboardingSeen: Boolean = false,
    val tourTags: List<String> = emptyList(),
    val privacySetupVersion: String? = null,
    val changelogVersion: String? = null,
    val feedbackTabs: Map<String, Long> = emptyMap(),
    val lastContributePopupShown: Long = 0L,
    val lastDismissedAnnouncementId: Long = 0L,
)

/** One screen of the bottom navigation; [id] is a NavigationBarScreen name, opaque to the server. */
@Serializable
data class NavigationBarEntryDto(
    val id: String,
    val visible: Boolean = true,
)

/** One notification area as the server stores it; [features] are AreaFeature names. */
@Serializable
data class NotificationAreaDto(
    val id: String,
    val name: String? = null,
    val polygon: List<LatLong> = emptyList(),
    val enabled: Boolean = true,
    /** Missing means both, like on the server; an empty list means the area counts for nothing. */
    val features: List<String> = listOf("RADAR", "EVENTS"),
)

/**
 * Partial update for [PersonalUserSettings] - every field nullable, a null means "leave
 * unchanged" on the server, so only the fields that actually changed need to be sent.
 */
@Serializable
data class UserSettingsRequest(
    val mdFormat: Boolean? = null,
    val highlightTodaysMessageTimestamp: Boolean? = null,
    val theme: String? = null,
    val language: String? = null,
    val mergeMapLocations: Boolean? = null,
    val mergeMapUsers: Boolean? = null,
    val sortMapUsersByPinned: Boolean? = null,
    val mapSightingPush: Boolean? = null,
    val quickSnap: Boolean? = null,
    val mapStyle: String? = null,
    val pinnedChats: List<PinnedChat>? = null,
    val quickReactions: List<String>? = null,
    // Null already means "leave unchanged" here, so resetting the list back to the app
    // defaults (a stored null) needs its own flag.
    val resetQuickReactions: Boolean? = null,
    // Replaced wholesale, hidden screens included; reset works like resetQuickReactions
    val navigationBar: List<NavigationBarEntryDto>? = null,
    val resetNavigationBar: Boolean? = null,
    val developerSettings: Boolean? = null,
    val profilePicVisibility: String? = null,
    // Replaced wholesale like pinnedChats; null leaves it unchanged
    val tagVisibility: Map<String, String>? = null,
    // Replaced wholesale: a list replaces all areas, [] removes all, null leaves them unchanged
    val notificationAreas: List<NotificationAreaDto>? = null,
    val publicEventPush: String? = null,
    val seen: SeenStateDto? = null,
)
