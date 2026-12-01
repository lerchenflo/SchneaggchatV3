package org.lerchenflo.schneaggchatv3mp.hobbies.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** A hobby on someone's profile together with its catalog entry, ready to be shown. */
data class ProfileHobby(
    val hobby: Hobby,
    val level: HobbyLevel,
    val note: String?,
    val favourite: Boolean,
    /** The viewer has this hobby too. */
    val sharedWithViewer: Boolean,
)

/**
 * The hobbies of one profile in showing order: starred ones first, the rest in the order they
 * were added. [shown] is the short list for a badge row (user, 2026-11-29: starred first, then a
 * few, then "+N"), [moreCount] how many only the full list shows.
 */
data class ProfileHobbies(
    val all: List<ProfileHobby> = emptyList(),
) {
    val shown: List<ProfileHobby> get() = all.take(SHOWN_LIMIT)
    val moreCount: Int get() = all.size - shown.size

    companion object {
        const val SHOWN_LIMIT = 8
    }
}

/**
 * Resolves a profile's hobbies against the [catalog] (id to entry) for showing them. Hobbies the
 * catalog doesn't know yet (created after the last catalog sync) are left out until it has them.
 * [viewerHobbyIds] are the viewer's own hobbies, for marking the shared ones.
 */
fun List<UserHobby>.toProfileHobbies(
    catalog: Map<String, Hobby>,
    viewerHobbyIds: Set<String>,
): ProfileHobbies = ProfileHobbies(
    all = mapNotNull { userHobby ->
        val hobby = catalog[userHobby.hobbyId] ?: return@mapNotNull null
        ProfileHobby(
            hobby = hobby,
            level = userHobby.level,
            note = userHobby.note,
            favourite = userHobby.favourite,
            sharedWithViewer = userHobby.hobbyId in viewerHobbyIds,
        )
    }.sortedByDescending { it.favourite } // Stable sort: the rest keeps the order they were added
)

/**
 * [userHobbies] resolved against the [catalog] and marked against the [viewerHobbies], again
 * whenever one of them changes (e.g. the catalog sync brings a hobby the profile already has).
 */
fun profileHobbiesFlow(
    userHobbies: Flow<List<UserHobby>>,
    viewerHobbies: Flow<List<UserHobby>>,
    catalog: Flow<List<Hobby>>,
): Flow<ProfileHobbies> = combine(
    userHobbies,
    viewerHobbies.map { hobbies -> hobbies.mapTo(HashSet()) { it.hobbyId } },
    catalog.map { entries -> entries.associateBy { it.id } },
) { hobbies, viewerHobbyIds, catalogById ->
    hobbies.toProfileHobbies(catalog = catalogById, viewerHobbyIds = viewerHobbyIds)
}
