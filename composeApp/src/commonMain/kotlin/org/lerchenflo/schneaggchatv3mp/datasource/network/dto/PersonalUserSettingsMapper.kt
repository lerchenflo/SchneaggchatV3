package org.lerchenflo.schneaggchatv3mp.datasource.network.dto

import org.lerchenflo.schneaggchatv3mp.settings.domain.AreaFeature
import org.lerchenflo.schneaggchatv3mp.settings.domain.NotificationArea
import org.lerchenflo.schneaggchatv3mp.settings.domain.SyncedSettings

fun PersonalUserSettings.toSyncedSettings(): SyncedSettings = SyncedSettings(
    mdFormat = mdFormat,
    highlightTodaysMessageTimestamp = highlightTodaysMessageTimestamp,
    theme = theme,
    language = language,
    mergeMapLocations = mergeMapLocations,
    mergeMapUsers = mergeMapUsers,
    sortMapUsersByPinned = sortMapUsersByPinned,
    mapSightingPush = mapSightingPush,
    mapStyle = mapStyle,
    pinnedChats = pinnedChats,
    quickReactions = quickReactions,
    developerSettings = developerSettings,
    lastContributePopupShown = lastContributePopupShown,
    lastDismissedAnnouncementId = lastDismissedAnnouncementId,
    profilePicVisibility = profilePicVisibility,
    tagVisibility = tagVisibility,
    notificationAreas = notificationAreas.map { it.toNotificationArea() },
    publicEventPush = publicEventPush,
)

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
