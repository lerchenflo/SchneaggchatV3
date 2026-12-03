package org.lerchenflo.schneaggchatv3mp.tags.domain

import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting

/**
 * One collapsible category of a tag picker (user, 2026-12-01): the [category], the category
 * itself as a pickable option with its count ([categoryOption], only where categories can be
 * picked) and the offered entries below it at any depth ([entries]).
 */
data class TagCategoryGroup(
    val category: Tag,
    val categoryOption: TagSuggestion?,
    val entries: List<TagSuggestion>,
)

/**
 * Sorts these picker options under the category at the top of their parent chain. Entries keep
 * their order inside a category; the categories go A-Z by the shown name in [language]. A category
 * among the options becomes its group's [TagCategoryGroup.categoryOption]. An option without a
 * category in [catalog] (broken parent chain) is left out.
 */
fun List<TagSuggestion>.groupedByCategory(catalog: List<Tag>, language: LanguageSetting): List<TagCategoryGroup> {
    val byId = catalog.associateBy { it.id }
    return groupBy { byId.categoryOf(it.tag) }
        .mapNotNull { (category, options) ->
            category?.let {
                TagCategoryGroup(
                    category = it,
                    categoryOption = options.firstOrNull { option -> option.tag.id == it.id },
                    entries = options.filter { option -> option.tag.id != it.id },
                )
            }
        }
        .sortedBy { it.category.names.nameFor(language).lowercase() }
}

/** The category at the top of [tag]'s parent chain ([tag] itself for a category), null when the chain breaks. */
private fun Map<String, Tag>.categoryOf(tag: Tag): Tag? {
    var current = tag
    val seen = mutableSetOf(tag.id) // A broken parent chain must not loop forever
    while (true) {
        val parentId = current.parentId ?: return current
        current = this[parentId] ?: return null
        if (!seen.add(current.id)) return null
    }
}
