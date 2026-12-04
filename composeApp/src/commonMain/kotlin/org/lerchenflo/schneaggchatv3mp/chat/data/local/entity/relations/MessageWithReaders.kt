package org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.relations

import androidx.room.Embedded
import androidx.room.Relation
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.MessageEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.MessageReaderEntity
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType

data class MessageWithReaders(
    @Embedded val messageEntity: MessageEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "messageId"
    )
    val readers: List<MessageReaderEntity>
){

    fun isReadById(id: String) : Boolean{
        return readers.any {it.readerID == id}
    }

    fun isPicture() : Boolean{
        return messageEntity.msgType == MessageType.IMAGE
    }

    fun getSendDateAsLong(): Long {
        return messageEntity.sendDate
    }
}
