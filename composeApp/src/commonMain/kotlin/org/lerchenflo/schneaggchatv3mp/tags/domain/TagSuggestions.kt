package org.lerchenflo.schneaggchatv3mp.tags.domain

import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting

/** A tag the picker offers, with how many of the user's friends have it. */
data class TagSuggestion(
    val tag: Tag,
    val friendCount: Int,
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
 * The tags the picker offers for [query] (user, 2026-11-29): only tags, never categories,
 * and none the user already has ([ownTagIds]). A tag matches when its name or the name of a
 * category above it contains the query, in [language] (resolved, never SYSTEM) or in English.
 * Tags most friends have come first, then A-Z by the shown name. A blank query offers all.
 */
fun tagSuggestions(
    catalog: List<Tag>,
    ownTagIds: Set<String>,
    friendCounts: Map<String, Int>,
    query: String,
    language: LanguageSetting,
): List<TagSuggestion> {
    val byId = catalog.associateBy { it.id }
    val needle = query.trim().lowercase()

    fun Tag.matches(): Boolean =
        names.nameFor(language).lowercase().contains(needle) || names.english.lowercase().contains(needle)

    fun Tag.matchesHereOrAbove(): Boolean {
        var current: Tag? = this
        val seen = mutableSetOf<String>() // A broken parent chain must not loop forever
        while (current != null && seen.add(current.id)) {
            if (current.matches()) return true
            current = current.parentId?.let { byId[it] }
        }
        return false
    }

    return catalog
        .filter { !it.isCategory && it.id !in ownTagIds }
        .filter { needle.isEmpty() || it.matchesHereOrAbove() }
        .map { TagSuggestion(tag = it, friendCount = friendCounts[it.id] ?: 0) }
        .sortedWith(
            compareByDescending<TagSuggestion> { it.friendCount }
                .thenBy { it.tag.names.nameFor(language).lowercase() }
        )
}

/** Categories a new tag may go below ("Add X"), A-Z by the shown name. */
fun tagCategories(catalog: List<Tag>, language: LanguageSetting): List<Tag> =
    catalog
        .filter { it.isCategory && it.forTags == true }
        .sortedBy { it.names.nameFor(language).lowercase() }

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
