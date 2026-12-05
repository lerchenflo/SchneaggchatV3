package org.lerchenflo.schneaggchatv3mp.chatextensions.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionOwnerType
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionSettings
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionItem
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionType

/** One extension with its items, stored like a map entry with its location data (JSON columns). */
@Entity(
    tableName = "chat_extensions",
    indices = [Index(value = ["ownerId"])]
)
data class ChatExtensionEntity(
    @PrimaryKey val id: String,

    val ownerType: ExtensionOwnerType,
    val ownerId: String,
    val type: ChatExtensionType,
    val title: String,

    val settings: ExtensionSettings,
    val items: List<ChatExtensionItem>,

    val createdBy: String,
    val createdAt: Long,
    val updatedBy: String,
    val updatedAt: Long,
)
