package org.lerchenflo.schneaggchatv3mp.chatextensions.data.remote

import io.ktor.client.HttpClient
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.datasource.network.ServerClient
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.ChatExtensionResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.IdTimeStamp
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Preferencemanager
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.remote.dto.ExtensionRequest
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.remote.dto.ChatExtensionSyncResponse
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.remote.dto.ItemRequest

/** [ChatExtensionRemoteDataSource] over Ktor, against the server URL from [Preferencemanager]. */
class KtorChatExtensionRemoteDataSource(
    httpClient: HttpClient,
    preferenceManager: Preferencemanager,
    loggingRepository: Logger,
) : ChatExtensionRemoteDataSource {

    private val server = ServerClient(httpClient, preferenceManager, loggingRepository)

    override suspend fun chatExtensionSync(
        entries: List<IdTimeStamp>,
        page: Int,
    ): DataResult<ChatExtensionSyncResponse, DataError> {
        return server.safePost(
            endpoint = "/groupextensions/sync?page=$page&page_size=100",
            body = entries,
        )
    }

    override suspend fun upsertExtension(request: ExtensionRequest): DataResult<ChatExtensionResponse, DataError> {
        return server.safePost(
            endpoint = "/groupextensions/upsert",
            body = request,
        )
    }

    override suspend fun deleteExtension(extensionId: String): DataResult<Unit, DataError> {
        return server.safeDelete(endpoint = "/groupextensions/delete?extensionid=$extensionId")
    }

    override suspend fun upsertItem(request: ItemRequest): DataResult<ChatExtensionResponse, DataError> {
        return server.safePost(
            endpoint = "/groupextensions/items/upsert",
            body = request,
        )
    }

    override suspend fun deleteItem(extensionId: String, itemId: String): DataResult<ChatExtensionResponse, DataError> {
        return server.safeDelete(endpoint = "/groupextensions/items/delete?extensionid=$extensionId&itemid=$itemId")
    }
}
