package org.lerchenflo.schneaggchatv3mp.chatextensions.data.local

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.local.entity.toChatExtension
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.local.entity.toEntity
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtension
import org.lerchenflo.schneaggchatv3mp.datasource.database.AppDatabase
import org.lerchenflo.schneaggchatv3mp.datasource.database.IdChangeDate

class RoomChatExtensionDataSource(
    private val database: AppDatabase,
) : ChatExtensionLocalDataSource {

    override suspend fun getExtensionChangeIds(): List<IdChangeDate> =
        database.chatExtensionDao().getExtensionIdsWithChangeDates()

    override suspend fun upsertExtension(extension: ChatExtension) {
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val storedUpdatedAt = database.chatExtensionDao().getUpdatedAt(extension.id)
                if (storedUpdatedAt == null || storedUpdatedAt <= extension.updatedAt) {
                    database.chatExtensionDao().upsert(extension.toEntity())
                }
            }
        }
    }

    override suspend fun deleteExtension(id: String) =
        database.chatExtensionDao().delete(id)

    override suspend fun deleteExtensionsForChats(chatIds: List<String>) {
        if (chatIds.isNotEmpty()) database.chatExtensionDao().deleteForChats(chatIds)
    }

    override fun getExtensionsForChatFlow(chatId: String): Flow<List<ChatExtension>> =
        database.chatExtensionDao().getForChatFlow(chatId).map { list -> list.map { it.toChatExtension() } }

    override fun getExtensionFlow(id: String): Flow<ChatExtension?> =
        database.chatExtensionDao().getFlow(id).map { it?.toChatExtension() }
}
