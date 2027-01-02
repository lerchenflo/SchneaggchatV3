package org.lerchenflo.schneaggchatv3mp.settings.domain

import org.lerchenflo.schneaggchatv3mp.app.domain.higherVersion
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.PinnedChat

/**
 * The per-user app settings the server syncs across every device of this account, as applied by
 * [org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository.applyServerSettings].
 * Domain copy of the network DTO `PersonalUserSettings`, field for field:
 * theme/language/mapStyle/profilePicVisibility stay the enum's name as a string, a null [quickReactions]
 * or [navigationBar] means "never customised", a null [sortMapUsersByPinned], [mapSightingPush] or [quickSnap] means
 * "the server doesn't store it yet".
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
    /** An extra camera button in the chats: its photo is sent as view once. */
    val quickSnap: Boolean?,
    val mapStyle: String,
    val pinnedChats: List<PinnedChat>,
    val quickReactions: List<String>?,
    val navigationBar: List<NavigationBarEntry>?,
    val developerSettings: Boolean,
    val profilePicVisibility: String,
    /** Group id to the visibility name the user chose; a missing group uses its default. */
    val tagVisibility: Map<String, String>,
    val notificationAreas: List<NotificationArea>,
    /** A [PublicEventPush] name. */
    val publicEventPush: String,
    val seen: SeenState,
)

/**
 * What the user has already seen on any device, so a new one doesn't show it again. Two states are
 * only ever added up ([mergedWith]): what one device has seen is never taken back by another. The
 * defaults mean nothing seen yet.
 */
data class SeenState(
    /** The full onboarding tour was finished or skipped. */
    val onboardingSeen: Boolean = false,
    /** Tags of the tour steps that start on their own screen. */
    val tourTags: Set<String> = emptySet(),
    /** Version the privacy setup was last finished at, null = never (see [isPrivacySetupHighlighted]). */
    val privacySetupVersion: String? = null,
    /** Newest app version whose changelog was shown, null = none yet. */
    val changelogVersion: String? = null,
    /** Feedback board tab name to the server time it was last opened at; a missing tab was never opened. */
    val feedbackTabs: Map<String, Long> = emptyMap(),
    /** Epoch millis the contribute popup last showed at, 0 = never set (the server sets it at registration). */
    val lastContributePopupShown: Long = 0L,
    /** Number of the newest dismissed announcement, which covers every older one. 0 = none yet. */
    val lastDismissedAnnouncementId: Long = 0L,
) {
    /** Everything seen in either state, the same rule the server uses. */
    fun mergedWith(other: SeenState): SeenState = SeenState(
        onboardingSeen = onboardingSeen || other.onboardingSeen,
        tourTags = tourTags + other.tourTags,
        privacySetupVersion = higherVersion(privacySetupVersion, other.privacySetupVersion),
        changelogVersion = higherVersion(changelogVersion, other.changelogVersion),
        feedbackTabs = (feedbackTabs.keys + other.feedbackTabs.keys).associateWith { tab ->
            maxOf(feedbackTabs[tab] ?: 0L, other.feedbackTabs[tab] ?: 0L)
        },
        lastContributePopupShown = maxOf(lastContributePopupShown, other.lastContributePopupShown),
        lastDismissedAnnouncementId = maxOf(lastDismissedAnnouncementId, other.lastDismissedAnnouncementId),
    )

    /** True when this state has nothing that [other] doesn't have too. */
    fun isCoveredBy(other: SeenState): Boolean = other.mergedWith(this) == other
}
