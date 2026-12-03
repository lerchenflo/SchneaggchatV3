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

/**
 * The active filters as catalog entries, one list per group (the category at the top), in picking
 * order. Unknown ids (e.g. deleted from the catalog) are left out.
 */
fun List<Tag>.tagFilterGroups(filterIds: Collection<String>): List<List<Tag>> {
    val byId = associateBy { it.id }
    return filterIds
        .mapNotNull { byId[it] }
        .groupBy { byId.categoryOf(it)?.id }
        .filterKeys { it != null }
        .values.toList()
}

/**
 * Ids of the users (id to their tags) who match the tag filters (user, 2026-12-03): every filter
 * group needs one match (AND), within a group one of its filters is enough (OR). A filter
 * matches its tag or category and every tag below it. No filters: everyone.
 * A user also matches when one looking-for entry covers every filter group by itself or its
 * linked tags (the server's rule). [usersTags] must come without ended entries ([withoutExpired]).
 */
fun usersMatchingTagFilters(
    usersTags: Map<String, List<UserTag>>,
    catalog: List<Tag>,
    filterIds: Collection<String>,
): Set<String> {
    val byId = catalog.associateBy { it.id }
    val neededPerGroup = catalog.tagFilterGroups(filterIds)
        .map { group -> group.flatMapTo(mutableSetOf()) { catalog.idsAtOrBelow(it.id) } }
    fun UserTag.coversAll(): Boolean =
        neededPerGroup.all { needed -> tagId in needed || linkedTagIds.any { it in needed } }
    return usersTags.filterValues { tags ->
        val ids = tags.mapTo(mutableSetOf()) { it.tagId }
        neededPerGroup.all { needed -> needed.any { it in ids } } ||
            tags.any { entry -> byId[entry.tagId]?.let { byId.isLookingFor(it) } == true && entry.coversAll() }
    }.keys
}

/**
 * What a tag filter offers (user, 2026-11-29): only tags at least one of [friendsTags] (one list
 * per person, without ended looking-for entries) has or links, plus the categories above them,
 * each with how many people match it (a person counts once). A-Z by the shown name in
 * [language]; the picker puts the most common first.
 */
fun tagFilterOptions(
    catalog: List<Tag>,
    friendsTags: List<List<UserTag>>,
    language: LanguageSetting,
): List<TagSuggestion> =
    // Linked tags of looking-for entries count too: the filter finds them
    tagFilterOptionsForIds(catalog, friendsTags.map { tags -> tags.flatMap { listOf(it.tagId) + it.linkedTagIds } }, language)

/**
 * Filter options from [idsPerItem] (the tag ids of each person or event): every entry one of
 * them has plus the categories above it, with how many items match it (an item counts once).
 * A-Z by the shown name in [language].
 */
fun tagFilterOptionsForIds(
    catalog: List<Tag>,
    idsPerItem: List<Collection<String>>,
    language: LanguageSetting,
): List<TagSuggestion> {
    val byId = catalog.associateBy { it.id }

    // Every entry an item matches: its tags and everything above them
    val entryIdsPerItem = idsPerItem.map { ids ->
        buildSet {
            ids.forEach { id ->
                var current = byId[id]
                while (current != null && add(current.id)) {
                    current = current.parentId?.let { byId[it] }
                }
            }
        }
    }
    val counts = entryIdsPerItem.flatten().groupingBy { it }.eachCount()

    return counts.mapNotNull { (id, count) -> byId[id]?.let { TagSuggestion(tag = it, friendCount = count) } }
        .sortedBy { it.tag.names.nameFor(language).lowercase() }
}

/**
 * What the friend search's tag filter offers (user, 2026-12-03): every tag and group users can
 * have (not the event-only groups), so it finds anyone, e.g. by gender or "looking for".
 * A-Z by the shown name in [language].
 */
fun searchTagFilterOptions(catalog: List<Tag>, language: LanguageSetting): List<TagSuggestion> {
    val byId = catalog.associateBy { it.id }
    return catalog
        .filter { entry -> byId.categoryOf(entry)?.group?.forProfile == true }
        .map { TagSuggestion(tag = it, friendCount = 0) }
        .sortedBy { it.tag.names.nameFor(language).lowercase() }
}
