package org.lerchenflo.schneaggchatv3mp.events.data.local.entity

import org.lerchenflo.schneaggchatv3mp.events.data.remote.dto.toTagLevels
import org.lerchenflo.schneaggchatv3mp.events.domain.Event

fun Event.toEntity(): EventEntity = EventEntity(
    id = id,
    creatorId = creatorId,
    categoryId = categoryId,
    tagIds = tagIds,
    targetLevels = targetLevels.map { it.name },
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

fun EventEntity.toEvent(): Event = Event(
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
