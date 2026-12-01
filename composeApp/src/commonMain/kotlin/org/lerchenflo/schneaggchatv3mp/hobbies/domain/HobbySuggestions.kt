package org.lerchenflo.schneaggchatv3mp.hobbies.domain

import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting

/** A hobby the picker offers, with how many of the user's friends have it. */
data class HobbySuggestion(
    val hobby: Hobby,
    val friendCount: Int,
)

/**
 * How many of [friendsHobbies] (one list per friend) contain each hobby id; a friend counts once
 * per hobby.
 */
fun friendHobbyCounts(friendsHobbies: List<List<UserHobby>>): Map<String, Int> =
    friendsHobbies
        .flatMap { hobbies -> hobbies.map { it.hobbyId }.distinct() }
        .groupingBy { it }
        .eachCount()

/**
 * The hobbies the picker offers for [query] (user, 2026-11-29): only hobbies, never categories,
 * and none the user already has ([ownHobbyIds]). A hobby matches when its name or the name of a
 * category above it contains the query, in [language] (resolved, never SYSTEM) or in English.
 * Hobbies most friends have come first, then A-Z by the shown name. A blank query offers all.
 */
fun hobbySuggestions(
    catalog: List<Hobby>,
    ownHobbyIds: Set<String>,
    friendCounts: Map<String, Int>,
    query: String,
    language: LanguageSetting,
): List<HobbySuggestion> {
    val byId = catalog.associateBy { it.id }
    val needle = query.trim().lowercase()

    fun Hobby.matches(): Boolean =
        names.nameFor(language).lowercase().contains(needle) || names.english.lowercase().contains(needle)

    fun Hobby.matchesHereOrAbove(): Boolean {
        var current: Hobby? = this
        val seen = mutableSetOf<String>() // A broken parent chain must not loop forever
        while (current != null && seen.add(current.id)) {
            if (current.matches()) return true
            current = current.parentId?.let { byId[it] }
        }
        return false
    }

    return catalog
        .filter { !it.isCategory && it.id !in ownHobbyIds }
        .filter { needle.isEmpty() || it.matchesHereOrAbove() }
        .map { HobbySuggestion(hobby = it, friendCount = friendCounts[it.id] ?: 0) }
        .sortedWith(
            compareByDescending<HobbySuggestion> { it.friendCount }
                .thenBy { it.hobby.names.nameFor(language).lowercase() }
        )
}

/** Categories a new hobby may go below ("Add X"), A-Z by the shown name. */
fun hobbyCategories(catalog: List<Hobby>, language: LanguageSetting): List<Hobby> =
    catalog
        .filter { it.isCategory && it.forHobbies == true }
        .sortedBy { it.names.nameFor(language).lowercase() }

/**
 * True when a hobby already has [name] in any of its languages (case-insensitive), the same check
 * the server makes before it creates one: "Add X" is offered only when this is false.
 */
fun hasHobbyNamed(catalog: List<Hobby>, name: String): Boolean {
    val wanted = name.trim().lowercase()
    if (wanted.isEmpty()) return false
    return catalog.any { hobby ->
        !hobby.isCategory && with(hobby.names) {
            listOfNotNull(english, german, italian, vori).any { it.lowercase() == wanted }
        }
    }
}
