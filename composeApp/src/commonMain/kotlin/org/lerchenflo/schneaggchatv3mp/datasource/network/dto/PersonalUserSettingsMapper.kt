package org.lerchenflo.schneaggchatv3mp.datasource.network.dto

import org.lerchenflo.schneaggchatv3mp.settings.domain.AreaFeature
import org.lerchenflo.schneaggchatv3mp.settings.domain.NavigationBarEntry
import org.lerchenflo.schneaggchatv3mp.settings.domain.NavigationBarScreen
import org.lerchenflo.schneaggchatv3mp.settings.domain.NotificationArea
import org.lerchenflo.schneaggchatv3mp.settings.domain.SeenState
import org.lerchenflo.schneaggchatv3mp.settings.domain.SyncedSettings
import org.lerchenflo.schneaggchatv3mp.settings.domain.toValidNavigationBar

/**
 * The settings of the server as the app applies them.
 * Keywords: settings, server, sync, convert, mapper
 */
fun PersonalUserSettings.toSyncedSettings(): SyncedSettings = SyncedSettings(
    mdFormat = mdFormat,
    highlightTodaysMessageTimestamp = highlightTodaysMessageTimestamp,
    theme = theme,
    language = language,
    mergeMapLocations = mergeMapLocations,
    mergeMapUsers = mergeMapUsers,
    sortMapUsersByPinned = sortMapUsersByPinned,
    mapSightingPush = mapSightingPush,
    quickSnap = quickSnap,
    mapStyle = mapStyle,
    pinnedChats = pinnedChats,
    quickReactions = quickReactions,
    navigationBar = navigationBar?.toNavigationBar(),
    developerSettings = developerSettings,
    profilePicVisibility = profilePicVisibility,
    tagVisibility = tagVisibility,
    notificationAreas = notificationAreas.map { it.toNotificationArea() },
    publicEventPush = publicEventPush,
    seen = seen.toSeenState(),
)

fun SeenStateDto.toSeenState(): SeenState = SeenState(
    onboardingSeen = onboardingSeen,
    tourTags = tourTags.toSet(),
    privacySetupVersion = privacySetupVersion,
    changelogVersion = changelogVersion,
    feedbackTabs = feedbackTabs,
    lastContributePopupShown = lastContributePopupShown,
    lastDismissedAnnouncementId = lastDismissedAnnouncementId,
)

fun SeenState.toSeenStateDto(): SeenStateDto = SeenStateDto(
    onboardingSeen = onboardingSeen,
    tourTags = tourTags.toList(),
    privacySetupVersion = privacySetupVersion,
    changelogVersion = changelogVersion,
    feedbackTabs = feedbackTabs,
    lastContributePopupShown = lastContributePopupShown,
    lastDismissedAnnouncementId = lastDismissedAnnouncementId,
)

/** A screen this app version doesn't know is dropped; the bar keeps the others. */
fun List<NavigationBarEntryDto>.toNavigationBar(): List<NavigationBarEntry> =
    mapNotNull { entry -> NavigationBarScreen.fromName(entry.id)?.let { NavigationBarEntry(it, entry.visible) } }
        .toValidNavigationBar()

fun List<NavigationBarEntry>.toNavigationBarDtos(): List<NavigationBarEntryDto> =
    map { NavigationBarEntryDto(id = it.screen.name, visible = it.visible) }

/** A feature this app version doesn't know is dropped; the area keeps the others. */
fun NotificationAreaDto.toNotificationArea(): NotificationArea = NotificationArea(
    id = id,
    name = name?.takeIf { it.isNotBlank() },
    polygon = polygon,
    enabled = enabled,
    features = features.mapNotNullTo(mutableSetOf()) { AreaFeature.fromName(it) },
)

fun NotificationArea.toNotificationAreaDto(): NotificationAreaDto = NotificationAreaDto(
    id = id,
    name = name,
    polygon = polygon,
    enabled = enabled,
    features = features.map { it.name },
)
