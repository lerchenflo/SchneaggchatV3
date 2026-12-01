package org.lerchenflo.schneaggchatv3mp.hobbies.domain

import kotlinx.serialization.Serializable

/** Same limits the server enforces. */
object HobbyLimits {
    const val MAX_HOBBIES = 120
    const val MAX_FAVOURITES = 10
    const val NOTE_MAX_LENGTH = 200
    const val NAME_MAX_LENGTH = 40
}

/** How far a user is with a hobby. Every hobby on a profile has exactly one, picked by the user. */
@Serializable
enum class HobbyLevel {
    PRO,
    ADVANCED,
    BEGINNER,
    WANTS_TO_LEARN,
    /** Interested in the topic, but does not do it and does not want to learn it. */
    INTERESTED,
}

/**
 * One hobby on a user's profile: the catalog entry [hobbyId], the user's own [level], an optional
 * free-text [note] (e.g. "only supermoto") and whether they starred it as a [favourite].
 */
@Serializable
data class UserHobby(
    val hobbyId: String,
    val level: HobbyLevel,
    val note: String?,
    val favourite: Boolean,
)
