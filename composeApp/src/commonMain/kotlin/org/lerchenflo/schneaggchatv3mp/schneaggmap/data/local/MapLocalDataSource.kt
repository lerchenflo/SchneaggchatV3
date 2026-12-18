package org.lerchenflo.schneaggchatv3mp.schneaggmap.data.local

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.MapEntry

/**
 * Local (Room) storage for map entries.
 */
interface MapLocalDataSource {
    /** Position of the map sync: the `newVersion` of the last page written, 0 before the first sync. */
    suspend fun getSyncCursor(): Long

    /**
     * Writes one sync page and its [newCursor] in one transaction, so the cursor never runs ahead of
     * the rows. [startOver]: the spot table is emptied first (first sync, or the server started over).
     */
    suspend fun applySyncPage(updated: List<MapEntry>, deletedIds: List<String>, newCursor: Long, startOver: Boolean)

    /**
     * Stores [entry] unless the stored copy has a newer `updatedAt`: a live change or an own save can
     * arrive before an older sync page. Never moves the sync cursor.
     */
    suspend fun upsertIfNewer(entry: MapEntry)

    suspend fun deleteMapEntry(id: String)
    fun getAllMapEntriesFlow(): Flow<List<MapEntry>>
}
