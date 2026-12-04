package org.lerchenflo.schneaggchatv3mp.chat.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "chat_members",
    indices = [
        // A standalone chatId index would duplicate the unique index's leading column.
        Index(value = ["userId"]),
        Index(value = ["chatId", "userId"], unique = true),
    ]
)
data class ChatMemberEntity(
    @PrimaryKey(autoGenerate = true)
    val localPk: Long = 0L,
    val chatId: String,
    val userId: String,
    /** Epoch millis. */
    val joinDate: Long,
    val admin: Boolean,
    val color: Int,
)
