package org.lerchenflo.schneaggchatv3mp.chatextensions.data.local

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.datasource.database.IdChangeDate
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtension

/**
 * Local (Room) storage for chat extensions, each stored with its items.
 */
interface ChatExtensionLocalDataSource {

    suspend fun getExtensionChangeIds(): List<IdChangeDate>

    suspend fun upsertExtension(extension: ChatExtension)

    suspend fun deleteExtension(id: String)

    suspend fun deleteExtensionsForOwners(ownerIds: List<String>)

    fun getExtensionsForOwnerFlow(ownerId: String): Flow<List<ChatExtension>>

    fun getExtensionFlow(id: String): Flow<ChatExtension?>
}
