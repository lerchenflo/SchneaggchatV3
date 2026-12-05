package org.lerchenflo.schneaggchatv3mp.chatextensions.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.asEmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.map
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.ChatExtensionResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.IdTimeStamp
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.local.ChatExtensionLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.remote.ChatExtensionRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.remote.dto.ExtensionRequest
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.remote.dto.ItemRequest
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.remote.dto.decodeChatExtensionResponses
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.remote.dto.toChatExtension
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionItemData
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionOwnerType
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionSettings
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtension
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionRepository
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionType

/**
 * [ChatExtensionRepository] on top of the local [ChatExtensionLocalDataSource] and the server via
 * [ChatExtensionRemoteDataSource], shaped like the map repository: IdTimeStamp sync, network-first
 * writes that store the extension the server returns.
 */
class OfflineFirstChatExtensionRepository(
    private val chatExtensionLocalDataSource: ChatExtensionLocalDataSource,
    private val chatExtensionRemoteDataSource: ChatExtensionRemoteDataSource,
    private val loggingRepository: Logger,
) : ChatExtensionRepository {

    override fun getExtensionsForOwnerFlow(ownerId: String): Flow<List<ChatExtension>> =
        chatExtensionLocalDataSource.getExtensionsForOwnerFlow(ownerId)

    override fun getExtensionFlow(id: String): Flow<ChatExtension?> =
        chatExtensionLocalDataSource.getExtensionFlow(id)

    // ─── Sync ─────────────────────────────────────────────────────────────────

    override suspend fun syncChatExtensions() {
        SessionCache.requireLoggedIn() ?: return

        val localEntries = chatExtensionLocalDataSource.getExtensionChangeIds()
        var currentPage = 0
        var moreEntries = true
        while (moreEntries) {
            val response = chatExtensionRemoteDataSource.chatExtensionSync(
                entries = localEntries.map { IdTimeStamp(it.id, it.updatedAt) },
                page = currentPage,
            ).trackConnectivity()
            when (response) {
                is DataResult.Error<*> -> { loggingRepository.logWarning("Chat extension sync error: ${response.error}"); break }
                is DataResult.Success -> {
                    val updated = response.data.updatedExtensions.decodeChatExtensionResponses()
                    val skipped = response.data.updatedExtensions.size - updated.size
                    if (skipped > 0) {
                        loggingRepository.logWarning("Chat extension sync: skipped $skipped entries this app version can't read")
                    }
                    updated.forEach { chatExtensionLocalDataSource.upsertExtension(it.toChatExtension()) }
                    response.data.deletedExtensions.forEach { chatExtensionLocalDataSource.deleteExtension(it) }
                    moreEntries = response.data.moreEntries
                }
            }
            currentPage++
        }
    }

    override suspend fun deleteExtensionsForGroups(groupIds: List<String>) =
        chatExtensionLocalDataSource.deleteExtensionsForOwners(groupIds)

    // ─── Writes ───────────────────────────────────────────────────────────────
    // The socket broadcast also reaches the writer; storing the response here is idempotent with it.

    override suspend fun createExtension(
        groupId: String,
        type: ChatExtensionType,
        title: String,
        settings: ExtensionSettings,
    ): DataResult<String, DataError> {
        val result = chatExtensionRemoteDataSource.upsertExtension(
            ExtensionRequest(
                extensionId = null,
                ownerType = ExtensionOwnerType.GROUP,
                ownerId = groupId,
                type = type,
                title = title,
                settings = settings,
            )
        ).trackConnectivity()
        return result.store().map { it.id }
    }

    override suspend fun renameExtension(extensionId: String, title: String): EmptyDataResult<DataError> {
        val extension = chatExtensionLocalDataSource.getExtensionFlow(extensionId).firstOrNull()
            ?: return DataResult.Error(DataError.Unknown(debugInfo = "extension $extensionId is not stored locally"))
        val result = chatExtensionRemoteDataSource.upsertExtension(
            ExtensionRequest(
                extensionId = extension.id,
                ownerType = extension.ownerType,
                ownerId = extension.ownerId,
                type = extension.type,
                title = title,
                settings = extension.settings,
            )
        ).trackConnectivity()
        return result.store().asEmptyDataResult()
    }

    override suspend fun deleteExtension(extensionId: String): EmptyDataResult<DataError> =
        chatExtensionRemoteDataSource.deleteExtension(extensionId).trackConnectivity()
            .onSuccess {
                chatExtensionLocalDataSource.deleteExtension(extensionId)
            }
            .asEmptyDataResult()

    override suspend fun upsertItem(extensionId: String, itemId: String?, data: ExtensionItemData): EmptyDataResult<DataError> {
        val result = chatExtensionRemoteDataSource.upsertItem(
            ItemRequest(extensionId = extensionId, itemId = itemId, data = data)
        ).trackConnectivity()
        return result.store().asEmptyDataResult()
    }

    override suspend fun deleteItem(extensionId: String, itemId: String): EmptyDataResult<DataError> {
        val result = chatExtensionRemoteDataSource.deleteItem(extensionId = extensionId, itemId = itemId).trackConnectivity()
        return result.store().asEmptyDataResult()
    }

    /** Stores the extension the server returned. */
    private suspend fun DataResult<ChatExtensionResponse, DataError>.store(): DataResult<ChatExtension, DataError> =
        map { it.toChatExtension() }
            .onSuccess { chatExtensionLocalDataSource.upsertExtension(it) }
}
