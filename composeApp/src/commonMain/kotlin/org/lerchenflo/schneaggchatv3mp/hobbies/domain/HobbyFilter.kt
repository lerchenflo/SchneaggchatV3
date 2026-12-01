package org.lerchenflo.schneaggchatv3mp.hobbies.domain

import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting

/** [rootId] and every catalog entry below it, at any depth (a category stands for all its hobbies). */
fun List<Hobby>.idsAtOrBelow(rootId: String): Set<String> {
    val childrenByParent = groupBy { it.parentId }
    val result = mutableSetOf<String>()
    val queue = ArrayDeque(listOf(rootId))
    while (queue.isNotEmpty()) {
        val id = queue.removeFirst()
        if (!result.add(id)) continue // A broken parent chain must not loop forever
        childrenByParent[id].orEmpty().forEach { queue.addLast(it.id) }
    }
    return result
}

/** Ids of the users (id to their hobbies) who have [filterId] or a hobby below it. */
fun usersWithHobby(
    usersHobbies: Map<String, List<UserHobby>>,
    catalog: List<Hobby>,
    filterId: String,
): Set<String> {
    val matching = catalog.idsAtOrBelow(filterId)
    return usersHobbies.filterValues { hobbies -> hobbies.any { it.hobbyId in matching } }.keys
}

/**
 * What the chat selector's hobby filter offers (user, 2026-11-29): only hobbies at least one
 * friend has, plus the categories above them, each with how many friends match it (a friend
 * counts once). Most friends first, then A-Z by the shown name in [language].
 */
fun hobbyFilterOptions(
    catalog: List<Hobby>,
    friendsHobbies: List<List<UserHobby>>,
    language: LanguageSetting,
): List<HobbySuggestion> {
    val byId = catalog.associateBy { it.id }

    // Every entry a friend matches: their hobbies and everything above them
    val entryIdsPerFriend = friendsHobbies.map { hobbies ->
        buildSet {
            hobbies.forEach { userHobby ->
                var current = byId[userHobby.hobbyId]
                while (current != null && add(current.id)) {
                    current = current.parentId?.let { byId[it] }
                }
            }
        }
    }
    val friendCounts = entryIdsPerFriend.flatten().groupingBy { it }.eachCount()

    return friendCounts.mapNotNull { (id, count) -> byId[id]?.let { HobbySuggestion(hobby = it, friendCount = count) } }
        .sortedWith(
            compareByDescending<HobbySuggestion> { it.friendCount }
                .thenBy { it.hobby.names.nameFor(language).lowercase() }
        )
}
