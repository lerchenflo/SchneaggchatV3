package org.lerchenflo.schneaggchatv3mp.chatextensions.data.local.entity

import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtension

fun ChatExtension.toEntity(): ChatExtensionEntity = ChatExtensionEntity(
    id = id,
    chatId = chatId,
    type = type,
    title = title,
    settings = settings,
    items = items,
    createdBy = createdBy,
    createdAt = createdAt,
    updatedBy = updatedBy,
    updatedAt = updatedAt,
)

fun ChatExtensionEntity.toChatExtension(): ChatExtension = ChatExtension(
    id = id,
    chatId = chatId,
    type = type,
    title = title,
    settings = settings,
    items = items,
    createdBy = createdBy,
    createdAt = createdAt,
    updatedBy = updatedBy,
    updatedAt = updatedAt,
)
