package org.lerchenflo.schneaggchatv3mp.events.data.remote.dto

import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.EventResponse
import org.lerchenflo.schneaggchatv3mp.events.domain.Event
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLevel

// ─── Event ───────────────────────────────────────────────────────────────────

fun EventResponse.toEvent(): Event = Event(
    id = id,
    creatorId = creatorId,
    categoryId = categoryId,
    tagIds = tagIds,
    targetLevels = targetLevels.toTagLevels(),
    title = title,
    description = description,
    chatId = chatId,
    location = location,
    startDate = startDate,
    closeDate = closeDate,
    signupDeadline = signupDeadline,
    invitedUsers = invitedUsers,
    reminderMinutes = reminderMinutes,
    participations = participations,
    visibility = visibility,
    maxUsers = maxUsers,
    entryFeeCents = entryFeeCents,
    groupDeleteDelay = groupDeleteDelay,
    createdAt = createdAt,
    updatedAt = updatedAt,
    updatedBy = updatedBy
)

/** Level names to levels, unknown ones dropped (a newer server); none left = all levels. */
fun List<String>.toTagLevels(): List<TagLevel> =
    mapNotNull { name -> TagLevel.entries.firstOrNull { it.name == name } }.ifEmpty { TagLevel.entries }
