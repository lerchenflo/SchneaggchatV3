package org.lerchenflo.schneaggchatv3mp.chat.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One user who read a message: a row per reader of a [MessageEntity], linked by its server id. */
@Entity(
    tableName = "message_readers",
    indices = [Index(value = ["messageId"])]
)
data class MessageReaderEntity(
    @PrimaryKey(autoGenerate = true)
    val readerEntryId: Long = 0L,
    val messageId: String,
    val readerID: String,
    val readDate: String,
    // See MessageReader.openedAt
    val openedAt: Long? = null,
) {
    fun getReadDateAsLong(): Long = readDate.toLongOrNull() ?: 0L
}