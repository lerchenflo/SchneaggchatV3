package org.lerchenflo.schneaggchatv3mp.datasource.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Name of the `/messages/sync` cursor row. */
const val MESSAGE_SYNC_CURSOR = "messages"

/** Name of the `/map/sync` cursor row. */
const val MAP_SYNC_CURSOR = "map"

/**
 * The stored position of one server sync stream: the `newVersion` of the last page that was
 * written. Stored on its own (not `MAX(version)` over the synced rows), so writers outside the
 * sync and pages that hold only deletions can't move or stall it.
 */
@Entity(tableName = "sync_cursors")
data class SyncCursorEntity(
    @PrimaryKey val name: String,
    val version: Long,
)
