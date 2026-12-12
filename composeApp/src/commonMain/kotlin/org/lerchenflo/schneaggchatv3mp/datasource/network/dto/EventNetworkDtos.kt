package org.lerchenflo.schneaggchatv3mp.datasource.network.dto

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.events.domain.EventParticipation
import org.lerchenflo.schneaggchatv3mp.events.domain.EventVisibility
import org.lerchenflo.schneaggchatv3mp.events.domain.GroupDeleteDelay
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong

@Serializable
data class EventResponse(
    val id: String,
    val creatorId: String,
    val categoryId: String,
    /** Defaults keep decoding working against a server without event tags. */
    val tagIds: List<String> = emptyList(),
    /** Level names; unknown ones are dropped when mapped, empty = all levels. */
    val targetLevels: List<String> = emptyList(),
    val title: String,
    val description: String,
    /** The event's GROUP chat, null = none. */
    val chatId: String?,
    val location: LatLong?,
    val startDate: Long,
    val closeDate: Long?,
    val signupDeadline: Long? = null, //default keeps decoding working against a server without the feature
    val invitedUsers: List<String>,
    val reminderMinutes: List<Int> = emptyList(),
    val participations: List<EventParticipation> = emptyList(), //default keeps decoding working against a server without the feature
    val visibility: EventVisibility,
    val maxUsers: Int? = null,
    val entryFeeCents: Long = 0L, //default keeps decoding working against a server without the field
    val groupDeleteDelay: GroupDeleteDelay,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val updatedBy: String,

)
