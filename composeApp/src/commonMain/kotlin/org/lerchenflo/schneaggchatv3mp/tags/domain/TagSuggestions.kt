package org.lerchenflo.schneaggchatv3mp.tags.domain

import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting

/**
 * A tag a picker offers, with how many of the user's friends have it. [selected]: one of the
 * user's own tags (adding) or an active filter (filtering); [level]: the own tag's level.
 */
data class TagSuggestion(
    val tag: Tag,
    val friendCount: Int,
    val selected: Boolean = false,
    val level: TagLevel? = null,
)

/**
 * How many of [friendsTags] (one list per friend) contain each tag id; a friend counts once
 * per tag.
 */
fun friendTagCounts(friendsTags: List<List<UserTag>>): Map<String, Int> =
    friendsTags
        .flatMap { tags -> tags.map { it.tagId }.distinct() }
        .groupingBy { it }
        .eachCount()

/**
 * Every tag the "add tag" picker offers (user, 2026-11-29 / 2026-12-03): the tags of every
 * profile group, never the groups themselves.
 * The user's own ones stay in, [TagSuggestion.selected] with their level, so the picker shows
 * them checked. A-Z by the shown name in [language] (resolved, never SYSTEM).
 */
fun tagSuggestions(
    catalog: List<Tag>,
    ownTags: List<UserTag>,
    friendCounts: Map<String, Int>,
    language: LanguageSetting,
): List<TagSuggestion> {
    val ownById = ownTags.associateBy { it.tagId }
    val byId = catalog.associateBy { it.id }
    return catalog
        .filter { !it.isCategory && byId.categoryOf(it)?.group?.forProfile == true }
        .map { tag ->
            val own = ownById[tag.id]
            TagSuggestion(tag = tag, friendCount = friendCounts[tag.id] ?: 0, selected = own != null, level = own?.level)
        }
        .sortedBy { it.tag.names.nameFor(language).lowercase() }
}

/**
 * The options matching [query]: an option matches when its name or the name of an entry above it
 * contains the query, in [language] or in English (in Vori also in German). A blank query keeps
 * all; the order stays.
 */
fun List<TagSuggestion>.matching(query: String, catalog: List<Tag>, language: LanguageSetting): List<TagSuggestion> {
    val needle = query.trim().lowercase()
    if (needle.isEmpty()) return this
    val byId = catalog.associateBy { it.id }

    fun Tag.matches(): Boolean =
        names.searchableNames(language).any { it.lowercase().contains(needle) }

    fun Tag.matchesHereOrAbove(): Boolean {
        var current: Tag? = this
        val seen = mutableSetOf<String>() // A broken parent chain must not loop forever
        while (current != null && seen.add(current.id)) {
            if (current.matches()) return true
            current = current.parentId?.let { byId[it] }
        }
        return false
    }

    return filter { it.tag.matchesHereOrAbove() }
}

/**
 * Where a new tag may go ("Add X": profile groups users may add to), A-Z by the shown name, each
 * group followed by its branches A-Z (server, 2026-12-06: a branch may be the parent too).
 */
fun tagCategories(catalog: List<Tag>, language: LanguageSetting): List<Tag> {
    val parentIds = catalog.mapNotNullTo(mutableSetOf()) { it.parentId }
    fun byName(tag: Tag) = tag.names.nameFor(language).lowercase()
    return catalog
        .filter { it.isCategory && it.group?.forProfile == true && it.group.userCreatable }
        .sortedBy(::byName)
        .flatMap { group ->
            listOf(group) + catalog.filter { it.parentId == group.id && it.id in parentIds }.sortedBy(::byName)
        }
}

/**
 * True when a tag already has [name] in any of its languages (case-insensitive), the same check
 * the server makes before it creates one: "Add X" is offered only when this is false.
 */
fun hasTagNamed(catalog: List<Tag>, name: String): Boolean {
    val wanted = name.trim().lowercase()
    if (wanted.isEmpty()) return false
    return catalog.any { tag ->
        !tag.isCategory && with(tag.names) {
            listOfNotNull(english, german, italian, vori).any { it.lowercase() == wanted }
        }
    }
}
