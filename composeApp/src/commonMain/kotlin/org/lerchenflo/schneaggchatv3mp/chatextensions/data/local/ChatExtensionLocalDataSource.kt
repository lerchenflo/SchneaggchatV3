package org.lerchenflo.schneaggchatv3mp.chatextensions.data.local

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtension
import org.lerchenflo.schneaggchatv3mp.datasource.database.IdChangeDate

/**
 * Local (Room) storage for chat extensions, each stored with its items.
 */
interface ChatExtensionLocalDataSource {

    suspend fun getExtensionChangeIds(): List<IdChangeDate>

    /**
     * Stores [extension] unless the stored copy has a newer `updatedAt`: the live change of an older
     * save can arrive after the answer of a newer one.
     */
    suspend fun upsertExtension(extension: ChatExtension)

    suspend fun deleteExtension(id: String)

    suspend fun deleteExtensionsForChats(chatIds: List<String>)

    fun getExtensionsForChatFlow(chatId: String): Flow<List<ChatExtension>>

    fun getExtensionFlow(id: String): Flow<ChatExtension?>
}
