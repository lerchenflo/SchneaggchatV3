package org.lerchenflo.schneaggchatv3mp.tags.domain

import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting

/** [rootId] and every catalog entry below it, at any depth (a category stands for all its tags). */
fun List<Tag>.idsAtOrBelow(rootId: String): Set<String> {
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

/** Ids of the users (id to their tags) who have [filterId] or a tag below it. */
fun usersWithTag(
    usersTags: Map<String, List<UserTag>>,
    catalog: List<Tag>,
    filterId: String,
): Set<String> {
    val matching = catalog.idsAtOrBelow(filterId)
    return usersTags.filterValues { tags -> tags.any { it.tagId in matching } }.keys
}

/**
 * What the chat selector's tag filter offers (user, 2026-11-29): only tags at least one
 * friend has, plus the categories above them, each with how many friends match it (a friend
 * counts once). Most friends first, then A-Z by the shown name in [language].
 */
fun tagFilterOptions(
    catalog: List<Tag>,
    friendsTags: List<List<UserTag>>,
    language: LanguageSetting,
): List<TagSuggestion> {
    val byId = catalog.associateBy { it.id }

    // Every entry a friend matches: their tags and everything above them
    val entryIdsPerFriend = friendsTags.map { tags ->
        buildSet {
            tags.forEach { userTag ->
                var current = byId[userTag.tagId]
                while (current != null && add(current.id)) {
                    current = current.parentId?.let { byId[it] }
                }
            }
        }
    }
    val friendCounts = entryIdsPerFriend.flatten().groupingBy { it }.eachCount()

    return friendCounts.mapNotNull { (id, count) -> byId[id]?.let { TagSuggestion(tag = it, friendCount = count) } }
        .sortedWith(
            compareByDescending<TagSuggestion> { it.friendCount }
                .thenBy { it.tag.names.nameFor(language).lowercase() }
        )
}
