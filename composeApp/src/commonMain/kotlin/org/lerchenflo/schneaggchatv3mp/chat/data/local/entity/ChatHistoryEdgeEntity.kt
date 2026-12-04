package org.lerchenflo.schneaggchatv3mp.chat.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * The loaded, gap-free history of one chat: every message with `createdVersion >= edge` is on the
 * device. A chat shows only those (plus local rows); scrolling up past [edge] loads the next older
 * page. [complete]: nothing older exists, nothing left to load.
 *
 * Its own table, so a chat upsert from `/chats/sync` never overwrites it. Cleared on logout, when
 * the chat is deleted and when the own user rejoins it.
 */
@Entity(tableName = "chat_history_edges")
data class ChatHistoryEdgeEntity(
    @PrimaryKey val chatId: String,
    val edge: Long,
    val complete: Boolean,
)
