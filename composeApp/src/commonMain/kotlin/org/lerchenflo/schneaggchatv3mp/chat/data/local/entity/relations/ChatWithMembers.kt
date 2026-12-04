package org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.relations

import androidx.room.Embedded
import androidx.room.Relation
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.ChatEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.ChatMemberEntity

data class ChatWithMembers(
    @Embedded val chat: ChatEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "chatId"
    )
    val members: List<ChatMemberEntity>
)
