package org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLevel

/** One page of `GET /tags/sync`. Pull again with [newVersion] until [moreEntries] is false. */
@Serializable
data class TagSyncResponse(
    val updatedEntries: List<TagResponse> = emptyList(),
    val deletedEntries: List<DeletedTagResponse> = emptyList(),
    val newVersion: Long,
    val moreEntries: Boolean = false,
)

/** A catalog entry: a category (no parentId, both flags set) or a tag (flags null). */
@Serializable
data class TagResponse(
    val id: String,
    val parentId: String? = null,
    val nameEn: String,
    val nameDe: String? = null,
    val nameIt: String? = null,
    val nameDeAt: String? = null,
    @SerialName("forHobbies") val forTags: Boolean? = null,
    val forEvents: Boolean? = null,
)

/** One tag on a user's profile, as the server sends and stores it. */
@Serializable
data class UserTagDto(
    @SerialName("hobbyId") val tagId: String,
    val level: TagLevel,
    val note: String? = null,
    val favourite: Boolean = false,
)

/** Body of `POST /tags/mine`: the own tags, the whole list in showing order. */
@Serializable
data class SetUserTagsRequest(
    @SerialName("hobbies") val tags: List<UserTagDto>,
)

/** Body of `POST /tags/create`. [parentId] is a category; only [nameEn] is required. */
@Serializable
data class TagCreateRequest(
    val parentId: String,
    val nameEn: String,
    val nameDe: String? = null,
    val nameIt: String? = null,
    val nameDeAt: String? = null,
)

/** Reply of `GET /tags/user/{id}`: empty when the user has none, or hides them from the viewer. */
@Serializable
data class UserTagsResponse(
    val userId: String,
    @SerialName("hobbies") val tags: List<UserTagDto> = emptyList(),
)

/** A removed catalog entry. [mergedIntoId] is set when an admin merged it into another one. */
@Serializable
data class DeletedTagResponse(
    val id: String,
    val mergedIntoId: String? = null,
)
