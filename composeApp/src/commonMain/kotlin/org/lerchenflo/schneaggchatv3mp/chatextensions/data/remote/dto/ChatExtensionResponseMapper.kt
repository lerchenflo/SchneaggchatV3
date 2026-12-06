package org.lerchenflo.schneaggchatv3mp.chatextensions.data.remote.dto

import kotlinx.serialization.json.JsonElement
import org.lerchenflo.schneaggchatv3mp.datasource.network.AppJson
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.ChatExtensionItemResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.ChatExtensionResponse
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtension
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionItem
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionOwnerType

/** Decodes the raw sync entries one by one; an entry this app version can't read is dropped. */
fun List<JsonElement>.decodeChatExtensionResponses(): List<ChatExtensionResponse> = mapNotNull {
    runCatching { AppJson.instance.decodeFromJsonElement(ChatExtensionResponse.serializer(), it) }.getOrNull()
}

fun ChatExtensionResponse.toChatExtension(): ChatExtension = ChatExtension(
    id = id,
    // The server only knows chats now; the owner fields go with the next rename step
    ownerType = ExtensionOwnerType.GROUP,
    ownerId = chatId,
    type = type,
    title = title,
    settings = settings,
    items = items.map { it.toChatExtensionItem() },
    createdBy = createdBy,
    createdAt = createdAt,
    updatedBy = updatedBy,
    updatedAt = updatedAt,
)

fun ChatExtensionItemResponse.toChatExtensionItem(): ChatExtensionItem = ChatExtensionItem(
    id = id,
    data = data,
    createdBy = createdBy,
    createdAt = createdAt,
    updatedBy = updatedBy,
    updatedAt = updatedAt,
)
