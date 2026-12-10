package org.lerchenflo.schneaggchatv3mp.datasource.network.dto

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionType
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionItemData
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionSettings

/** One extension with its embedded items, as every chat extension endpoint and the socket send it. */
@Serializable
data class ChatExtensionResponse(
    val id: String,
    val chatId: String,
    val type: ChatExtensionType,
    val title: String,
    val settings: ExtensionSettings = ExtensionSettings.None,
    val items: List<ChatExtensionItemResponse> = emptyList(),
    val createdBy: String,
    val createdAt: Long,
    val updatedBy: String,
    val updatedAt: Long,
)

@Serializable
data class ChatExtensionItemResponse(
    val id: String,
    val data: ExtensionItemData,
    val createdBy: String,
    val createdAt: Long,
    val updatedBy: String,
    val updatedAt: Long,
)
