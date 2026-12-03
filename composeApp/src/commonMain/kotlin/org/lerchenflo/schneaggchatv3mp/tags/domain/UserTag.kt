package org.lerchenflo.schneaggchatv3mp.tags.domain

import kotlinx.serialization.Serializable

/** Same limits the server enforces. */
object TagLimits {
    /** Most tag filters one friend search may send (server limit). */
    const val MAX_SEARCH_FILTERS = 20

    const val MAX_TAGS = 120
    const val MAX_FAVOURITES = 10
    const val NOTE_MAX_LENGTH = 200
    const val NAME_MAX_LENGTH = 40

    /** Most tags one looking-for entry may link. */
    const val MAX_LINKED_TAGS = 5
}

/** How far a user is with a tag. Tags of a group with levels have exactly one, picked by the user. */
@Serializable
enum class TagLevel {
    PRO,
    ADVANCED,
    BEGINNER,
    WANTS_TO_LEARN,
    /** Interested in the topic, but does not do it and does not want to learn it. */
    INTERESTED,
}

/**
 * One tag on a user's profile: the catalog entry [tagId], the user's own [level] (null in a group
 * without levels), an optional free-text [note] (e.g. "only supermoto") and whether they starred
 * it as a [favourite]. Relationship tags may name a [partnerId] (others see it only when both
 * link each other); looking-for entries carry [linkedTagIds] (up to 5) and end at [expiresAt]
 * (epoch millis, server clock).
 */
@Serializable
data class UserTag(
    val tagId: String,
    val level: TagLevel?,
    val note: String?,
    val favourite: Boolean,
    val partnerId: String? = null,
    val linkedTagIds: List<String> = emptyList(),
    val expiresAt: Long? = null,
)
