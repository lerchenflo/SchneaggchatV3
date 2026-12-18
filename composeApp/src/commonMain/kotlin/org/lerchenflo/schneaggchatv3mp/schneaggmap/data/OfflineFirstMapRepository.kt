package org.lerchenflo.schneaggchatv3mp.schneaggmap.data

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.asEmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity
import org.lerchenflo.schneaggchatv3mp.schneaggmap.data.local.MapLocalDataSource
import org.lerchenflo.schneaggchatv3mp.schneaggmap.data.remote.MapRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.schneaggmap.data.remote.dto.MapEntryRequest
import org.lerchenflo.schneaggchatv3mp.schneaggmap.data.remote.dto.toMapEntry
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LocationData
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.MapEntry
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.MapRepository

/** [MapRepository] on top of the local [MapLocalDataSource] and the server via [MapRemoteDataSource]. */
class OfflineFirstMapRepository(
    private val mapLocalDataSource: MapLocalDataSource,
    private val mapRemoteDataSource: MapRemoteDataSource,
    private val loggingRepository: Logger,
) : MapRepository {

    override fun getAllMapEntriesFlow(): Flow<List<MapEntry>> =
        mapLocalDataSource.getAllMapEntriesFlow()

    // ─── Map sync (the MAP job of the global dataSync) ─────────────────────────

    override suspend fun syncMapEntries(): EmptyDataResult<DataError> {

        SessionCache.requireLoggedIn() ?: return DataResult.Success(Unit)


        var since = mapLocalDataSource.getSyncCursor()
        while (true) {
            val page = when (val response = mapRemoteDataSource.mapSync(since).trackConnectivity()) {
                is DataResult.Error -> {
                    loggingRepository.logWarning("Map entry sync error: ${response.error}")
                    return response
                }
                is DataResult.Success -> response.data
            }
            mapLocalDataSource.applySyncPage(
                updated = page.updatedEntries.map { it.toMapEntry() },
                deletedIds = page.deletedEntries,
                newCursor = page.newVersion,
                // First sync, or the server started over: its pages replace every stored spot
                startOver = since == 0L || page.newVersion < since,
            )
            // A page that doesn't move the cursor ends the run, so a server bug can't loop forever
            if (!page.moreEntries || page.newVersion == since) break
            since = page.newVersion
        }
        return DataResult.Success(Unit)
    }



    // ─── Map CRUD ─────────────────────────────────────────────────────────────
    // WS broadcast handles local DB upsert/delete automatically after server write.

    override suspend fun upsertMapEntry(
        entryId: String?,
        name: String,
        description: String,
        lat: Double,
        lon: Double,
        locationData: List<LocationData>,
    ): EmptyDataResult<DataError> =
        mapRemoteDataSource.upsertMapEntry(
            MapEntryRequest(
                entryId = entryId,
                name = name,
                description = description,
                coordinates = LatLong(lat = lat, long = lon),
                locationData = locationData,
            )
        ).trackConnectivity()
            .onSuccess { mapLocalDataSource.upsertIfNewer(it.toMapEntry()) }
            .asEmptyDataResult()

    override suspend fun deleteMapEntry(entryId: String): EmptyDataResult<DataError> =
        mapRemoteDataSource.deleteMapEntry(entryId).trackConnectivity()
            .onSuccess {
                mapLocalDataSource.deleteMapEntry(entryId)
            }
            .asEmptyDataResult()
}
