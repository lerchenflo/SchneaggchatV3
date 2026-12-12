package org.lerchenflo.schneaggchatv3mp.events.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import org.lerchenflo.schneaggchatv3mp.events.domain.EventParticipation
import org.lerchenflo.schneaggchatv3mp.events.domain.EventVisibility
import org.lerchenflo.schneaggchatv3mp.events.domain.GroupDeleteDelay
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong

@Entity(
    tableName = "events",
    indices = [Index(value = ["chatId"])]
)
data class EventEntity(
    @PrimaryKey val id: String,
    val creatorId: String,
    val categoryId: String,
    val tagIds: List<String> = emptyList(),
    /** Level names, see [org.lerchenflo.schneaggchatv3mp.tags.domain.TagLevel]. */
    val targetLevels: List<String> = emptyList(),
    val title: String,
    val description: String,
    val chatId: String?,
    val location: LatLong?,
    val startDate: Long,
    val closeDate: Long?,
    val signupDeadline: Long?,
    val invitedUsers: List<String>,
    val reminderMinutes: List<Int> = emptyList(),
    val participations: List<EventParticipation>,
    val visibility: EventVisibility,
    val maxUsers: Int? = null,
    val entryFeeCents: Long = 0L,
    val groupDeleteDelay: GroupDeleteDelay,
    val createdAt: Long,
    val updatedAt: Long,
    val updatedBy: String

)
