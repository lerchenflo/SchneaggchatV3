package org.lerchenflo.schneaggchatv3mp.schneaggmap.data.remote

import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.MapEntryResponse
import org.lerchenflo.schneaggchatv3mp.schneaggmap.data.remote.dto.MapEntryRequest
import org.lerchenflo.schneaggchatv3mp.schneaggmap.data.remote.dto.MapSyncResponse

/** Server calls for map entries: sync, upsert and delete. */
interface MapRemoteDataSource {

    /** The spots changed after version [since] (0 = all live spots), one page. */
    suspend fun mapSync(since: Long): DataResult<MapSyncResponse, DataError>

    suspend fun upsertMapEntry(
        request: MapEntryRequest,
    ): DataResult<MapEntryResponse, DataError>

    suspend fun deleteMapEntry(entryId: String): DataResult<Unit, DataError>
}
