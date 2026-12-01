package org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyLevel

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

/** One hobby on a user's profile, as the server sends and stores it. */
@Serializable
data class UserHobbyDto(
    val hobbyId: String,
    val level: HobbyLevel,
    val note: String? = null,
    val favourite: Boolean = false,
)

/** Body of `POST /hobbies/mine`: the own hobbies, the whole list in showing order. */
@Serializable
data class SetUserHobbiesRequest(
    val hobbies: List<UserHobbyDto>,
)

/** Body of `POST /hobbies/create`. [parentId] is a category; only [nameEn] is required. */
@Serializable
data class HobbyCreateRequest(
    val parentId: String,
    val nameEn: String,
    val nameDe: String? = null,
    val nameIt: String? = null,
    val nameDeAt: String? = null,
)

/** Reply of `GET /hobbies/user/{id}`: empty when the user has none, or hides them from the viewer. */
@Serializable
data class UserHobbiesResponse(
    val userId: String,
    val hobbies: List<UserHobbyDto> = emptyList(),
)

/** A removed catalog entry. [mergedIntoId] is set when an admin merged it into another one. */
@Serializable
data class DeletedHobbyResponse(
    val id: String,
    val mergedIntoId: String? = null,
)
