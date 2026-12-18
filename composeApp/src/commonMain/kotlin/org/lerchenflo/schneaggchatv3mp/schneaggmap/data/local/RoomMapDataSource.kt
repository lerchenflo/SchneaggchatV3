package org.lerchenflo.schneaggchatv3mp.schneaggmap.data.local

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.datasource.database.AppDatabase
import org.lerchenflo.schneaggchatv3mp.datasource.database.MAP_SYNC_CURSOR
import org.lerchenflo.schneaggchatv3mp.datasource.database.SyncCursorEntity
import org.lerchenflo.schneaggchatv3mp.schneaggmap.data.local.entity.toEntity
import org.lerchenflo.schneaggchatv3mp.schneaggmap.data.local.entity.toMapEntry
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.MapEntry

class RoomMapDataSource(
    private val database: AppDatabase,
) : MapLocalDataSource {

    override suspend fun getSyncCursor(): Long =
        database.syncCursorDao().getSyncCursor(MAP_SYNC_CURSOR) ?: 0L

    override suspend fun applySyncPage(updated: List<MapEntry>, deletedIds: List<String>, newCursor: Long, startOver: Boolean) {
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                if (startOver) database.allDatabaseDao().clearMapEntries()
                if (deletedIds.isNotEmpty()) database.mapEntryDao().deleteByIds(deletedIds)
                updated.forEach { upsertUnlessOlder(it) }
                database.syncCursorDao().upsertSyncCursor(SyncCursorEntity(MAP_SYNC_CURSOR, newCursor))
            }
        }
    }

    override suspend fun upsertIfNewer(entry: MapEntry) {
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction { upsertUnlessOlder(entry) }
        }
    }

    override suspend fun deleteMapEntry(id: String) =
        database.mapEntryDao().delete(id)

    override fun getAllMapEntriesFlow(): Flow<List<MapEntry>> =
        database.mapEntryDao().getAllFlow().map { list -> list.map { it.toMapEntry() } }

    /** Inside a transaction: the same `updatedAt` is written again, an older one is skipped. */
    private suspend fun upsertUnlessOlder(entry: MapEntry) {
        val storedUpdatedAt = database.mapEntryDao().getUpdatedAt(entry.id)
        if (storedUpdatedAt == null || storedUpdatedAt <= entry.updatedAt) {
            database.mapEntryDao().upsert(entry.toEntity())
        }
    }
}
