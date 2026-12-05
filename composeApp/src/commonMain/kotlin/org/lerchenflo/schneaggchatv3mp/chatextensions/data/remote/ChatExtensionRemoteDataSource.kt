package org.lerchenflo.schneaggchatv3mp.chatextensions.data.remote

import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.ChatExtensionResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.IdTimeStamp
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.remote.dto.ExtensionRequest
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.remote.dto.ChatExtensionSyncResponse
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.remote.dto.ItemRequest

/** Server calls for chat extensions: sync, extension and item writes. Item writes return the whole extension. */
interface ChatExtensionRemoteDataSource {

    suspend fun chatExtensionSync(
        entries: List<IdTimeStamp>,
        page: Int,
    ): DataResult<ChatExtensionSyncResponse, DataError>

    suspend fun upsertExtension(request: ExtensionRequest): DataResult<ChatExtensionResponse, DataError>

    suspend fun deleteExtension(extensionId: String): DataResult<Unit, DataError>

    suspend fun upsertItem(request: ItemRequest): DataResult<ChatExtensionResponse, DataError>

    suspend fun deleteItem(extensionId: String, itemId: String): DataResult<ChatExtensionResponse, DataError>
}
