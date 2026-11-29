package org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto

import kotlinx.serialization.Serializable

/** One page of `GET /hobbies/sync`. Pull again with [newVersion] until [moreEntries] is false. */
@Serializable
data class HobbySyncResponse(
    val updatedEntries: List<HobbyResponse> = emptyList(),
    val deletedEntries: List<DeletedHobbyResponse> = emptyList(),
    val newVersion: Long,
    val moreEntries: Boolean = false,
)

/** A catalog entry: a category (no parentId, both flags set) or a hobby (flags null). */
@Serializable
data class HobbyResponse(
    val id: String,
    val parentId: String? = null,
    val nameEn: String,
    val nameDe: String? = null,
    val nameIt: String? = null,
    val nameDeAt: String? = null,
    val forHobbies: Boolean? = null,
    val forEvents: Boolean? = null,
)

/** A removed catalog entry. [mergedIntoId] is set when an admin merged it into another one. */
@Serializable
data class DeletedHobbyResponse(
    val id: String,
    val mergedIntoId: String? = null,
)
