package org.lerchenflo.schneaggchatv3mp.offlinequeue.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One waiting change of the offline queue. At most one row per [target]: a newer action for the
 * same thing replaces the row (new [id]), so a send that finishes later only deletes its own row.
 */
@Entity(
    tableName = "queued_actions",
    indices = [Index(value = ["target"], unique = true)],
)
data class QueuedActionEntity(
    @PrimaryKey val id: String,
    /** What the action changes, e.g. `event:<id>`. */
    val target: String,
    /** The action as JSON. */
    val payload: String,
    /** Epoch millis of the tap; sending goes oldest first. */
    val createdAt: Long,
    /** Failed sends with an unclear error; after too many the action counts as refused. */
    val attempts: Int = 0,
    /** Null while waiting. Set when the server refused it for good: its readable reason, empty when it gave none. */
    val refusal: String? = null,
)
