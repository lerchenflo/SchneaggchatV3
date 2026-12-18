package org.lerchenflo.schneaggchatv3mp.schneaggmap.data.remote.dto

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.MapEntryResponse
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LocationData

/** One page of `GET /map/sync`: the spots changed after the `since` that was sent, oldest change first. */
@Serializable
data class MapSyncResponse(
    val updatedEntries: List<MapEntryResponse>,
    /** Ids of deleted spots. */
    val deletedEntries: List<String>,
    /** The next `since`. Lower than the one sent: the server started over (database reset or restored). */
    val newVersion: Long,
    /** True: call again with [newVersion]. */
    val moreEntries: Boolean,
)

@Serializable
data class MapEntryRequest(
    val entryId: String?,
    val name: String,
    val description: String,
    val coordinates: LatLong,
    val locationData: List<LocationData>,
)
