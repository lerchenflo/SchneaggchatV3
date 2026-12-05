package org.lerchenflo.schneaggchatv3mp.chatextensions.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.datasource.database.AppDatabase
import org.lerchenflo.schneaggchatv3mp.datasource.database.IdChangeDate
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.local.entity.toEntity
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.local.entity.toChatExtension
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtension

class RoomChatExtensionDataSource(
    private val database: AppDatabase,
) : ChatExtensionLocalDataSource {

    override suspend fun getExtensionChangeIds(): List<IdChangeDate> =
        database.chatExtensionDao().getExtensionIdsWithChangeDates()

    override suspend fun upsertExtension(extension: ChatExtension) =
        database.chatExtensionDao().upsert(extension.toEntity())

    override suspend fun deleteExtension(id: String) =
        database.chatExtensionDao().delete(id)

    override suspend fun deleteExtensionsForOwners(ownerIds: List<String>) {
        if (ownerIds.isNotEmpty()) database.chatExtensionDao().deleteForOwners(ownerIds)
    }

    override fun getExtensionsForOwnerFlow(ownerId: String): Flow<List<ChatExtension>> =
        database.chatExtensionDao().getForOwnerFlow(ownerId).map { list -> list.map { it.toChatExtension() } }

    override fun getExtensionFlow(id: String): Flow<ChatExtension?> =
        database.chatExtensionDao().getFlow(id).map { it?.toChatExtension() }
}
