package org.lerchenflo.schneaggchatv3mp.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionItemData
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionSettings
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtension
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionRepository
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionType

/** In-memory [ChatExtensionRepository]. The reads serve [extensions]; the writes are recorded only. */
class FakeChatExtensionRepository : ChatExtensionRepository {

    val extensions = MutableStateFlow<List<ChatExtension>>(emptyList())

    var writeResult: Boolean = true

    val syncCalls = CallLog<Unit>()
    val purgedGroupIds = CallLog<List<String>>()

    override fun getExtensionsForChatFlow(chatId: String): Flow<List<ChatExtension>> =
        extensions.map { list -> list.filter { it.chatId == chatId } }

    override fun getExtensionFlow(id: String): Flow<ChatExtension?> =
        extensions.map { list -> list.find { it.id == id } }

    override suspend fun syncChatExtensions() = syncCalls.record(Unit)

    override suspend fun deleteExtensionsForChats(chatIds: List<String>) = purgedGroupIds.record(chatIds)

    override suspend fun createExtension(
        chatId: String,
        type: ChatExtensionType,
        title: String,
        settings: ExtensionSettings,
    ): DataResult<String, DataError> = (if (writeResult) "fake-extension" else null).toFakeDataResult()

    override suspend fun renameExtension(extensionId: String, title: String): EmptyDataResult<DataError> = writeResult.toFakeResult()

    override suspend fun deleteExtension(extensionId: String): EmptyDataResult<DataError> = writeResult.toFakeResult()

    override suspend fun upsertItem(extensionId: String, itemId: String?, data: ExtensionItemData): EmptyDataResult<DataError> = writeResult.toFakeResult()

    override suspend fun deleteItem(extensionId: String, itemId: String): EmptyDataResult<DataError> = writeResult.toFakeResult()
}
