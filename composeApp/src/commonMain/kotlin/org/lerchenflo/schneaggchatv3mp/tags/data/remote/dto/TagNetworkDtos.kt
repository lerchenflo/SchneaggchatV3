package org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto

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

/** A catalog entry: a group (no parentId, with [group]) or a tag (group null). */
@Serializable
data class TagResponse(
    val id: String,
    val parentId: String? = null,
    val nameEn: String,
    val nameDe: String? = null,
    val nameIt: String? = null,
    val nameDeAt: String? = null,
    val group: TagGroupDto? = null,
)

/**
 * A group's rules. Enum values come as text so a value this build doesn't know yet can't drop
 * the whole sync page: kind NORMAL|RELATIONSHIP|LOOKING_FOR|GENDER, selection ONE|MANY,
 * defaultVisibility PUBLIC|FRIENDS_AND_GROUPS|FRIENDS.
 */
@Serializable
data class TagGroupDto(
    val kind: String = "NORMAL",
    val selection: String = "MANY",
    val levels: Boolean = true,
    val userCreatable: Boolean = true,
    val defaultVisibility: String = "PUBLIC",
    val forProfile: Boolean = true,
    val forEvents: Boolean = false,
)

/**
 * One tag on a user's profile, as the server sends and stores it. [expiresAt] only comes from the
 * server; [renew] only goes to it (a looking-for entry runs another 30 days).
 */
@Serializable
data class UserTagDto(
    val tagId: String,
    val level: TagLevel? = null,
    val note: String? = null,
    val favourite: Boolean = false,
    val partnerId: String? = null,
    val linkedTagIds: List<String> = emptyList(),
    val expiresAt: Long? = null,
    val renew: Boolean = false,
)

/** Body of `POST /tags/mine`: the own tags, the whole list in showing order. */
@Serializable
data class SetUserTagsRequest(
    val tags: List<UserTagDto>,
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
    val tags: List<UserTagDto> = emptyList(),
)

/** A removed catalog entry. [mergedIntoId] is set when an admin merged it into another one. */
@Serializable
data class DeletedTagResponse(
    val id: String,
    val mergedIntoId: String? = null,
)
