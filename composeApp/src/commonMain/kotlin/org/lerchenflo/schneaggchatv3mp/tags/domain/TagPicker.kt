package org.lerchenflo.schneaggchatv3mp.tags.domain

import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting

/**
 * One group (= catalog category) of a tag picker: the [category], the category itself as a
 * pickable option ([categoryOption], only where a whole group can be picked) and the offered
 * entries below it at any depth ([entries]). Big groups split into [branches] (e.g. Sport →
 * Winter sports); [looseEntries] are the entries in no branch.
 */
data class TagCategoryGroup(
    val category: Tag,
    val categoryOption: TagSuggestion?,
    val entries: List<TagSuggestion>,
    val branches: List<TagBranch> = emptyList(),
    val looseEntries: List<TagSuggestion> = entries,
) {
    /** How many of the group's options are selected, for the number on its tile. */
    val selectedCount: Int get() = entries.count { it.selected } + (if (categoryOption?.selected == true) 1 else 0)

    /** The branch [tagId] sits in, null for a loose entry or a branch itself. */
    fun branchOf(tagId: String): Tag? = branches.firstOrNull { branch -> branch.entries.any { it.tag.id == tagId } }?.branch
}

/**
 * A branch of a big group (server, 2026-12-06: one level only, group → branch → tag): the
 * [branch], itself pickable ([branchOption], "all of it"), and its offered tags ([entries]).
 */
data class TagBranch(
    val branch: Tag,
    val branchOption: TagSuggestion?,
    val entries: List<TagSuggestion>,
) {
    val selectedCount: Int get() = entries.count { it.selected } + (if (branchOption?.selected == true) 1 else 0)
}

/**
 * What the full-screen tag picker shows (user, 2026-12-03): a search field, one tab per group
 * after "for you" ([selectedGroupId] null), and the chips of the selected tab. While [query] is
 * not blank the tabs give way to the matches of every group.
 */
data class TagPickerContent(
    val query: String = "",
    val selectedGroupId: String? = null,
    val groups: List<TagCategoryGroup> = emptyList(),
    /** "For you": single tags friends have that aren't selected yet, most friends first. */
    val quickPicks: List<TagSuggestion> = emptyList(),
    /** While searching: the matches under their group. */
    val searchResults: List<TagCategoryGroup> = emptyList(),
    /** Nothing in the catalog has exactly the searched name: "Add X" can be offered. */
    val canCreate: Boolean = false,
) {
    val isSearch: Boolean get() = query.isNotBlank()
    val selectedGroup: TagCategoryGroup? get() = groups.firstOrNull { it.category.id == selectedGroupId }
}

/** What a picker was opened with: the app language (it sorts by name), the search and the open tab. */
data class TagPickerInput(
    val language: LanguageSetting,
    val query: String = "",
    val groupId: String? = null,
)

/** At most this many quick picks on the "for you" tab, so it stays one glance. */
const val QUICK_PICKS_MAX = 8

/**
 * Builds the picker content for these [options] (already in A-Z order): the groups as tabs
 * ("looking for" first, then A-Z), the quick picks, and with a [query] the matching options per group. A
 * [selectedGroupId] that no longer has options falls back to "for you". The quick picks are the
 * tags friends have most, or exactly [quickPickIds] when given (e.g. the own tags).
 */
fun tagPickerContent(
    options: List<TagSuggestion>,
    catalog: List<Tag>,
    language: LanguageSetting,
    query: String = "",
    selectedGroupId: String? = null,
    quickPickIds: Set<String>? = null,
): TagPickerContent {
    val groups = options.groupedByCategory(catalog, language)
    val byId = catalog.associateBy { it.id }
    // Friends' popular status tags (relationship, looking for, gender) are no picks for oneself
    fun isNormal(tag: Tag) = byId.categoryOf(tag)?.group?.kind == TagGroupKind.NORMAL
    return TagPickerContent(
        query = query,
        selectedGroupId = selectedGroupId?.takeIf { id -> groups.any { it.category.id == id } },
        groups = groups,
        quickPicks = options
            .filter { !it.tag.isCategory && !it.selected && (quickPickIds?.contains(it.tag.id) ?: (it.friendCount > 0 && isNormal(it.tag))) }
            .sortedByDescending { it.friendCount }
            .take(QUICK_PICKS_MAX),
        searchResults = if (query.isBlank()) emptyList() else options.matching(query, catalog, language).groupedByCategory(catalog, language),
        canCreate = query.isNotBlank() && !hasTagNamed(catalog, query),
    )
}

/**
 * Sorts these picker options under the category at the top of their parent chain. Entries keep
 * their order inside a category; the "looking for" categories come first, the rest A-Z by the
 * shown name in [language]. A category
 * among the options becomes its group's [TagCategoryGroup.categoryOption]. An option without a
 * category in [catalog] (broken parent chain) is left out.
 */
fun List<TagSuggestion>.groupedByCategory(catalog: List<Tag>, language: LanguageSetting): List<TagCategoryGroup> {
    val byId = catalog.associateBy { it.id }
    val parentIds = catalog.mapNotNullTo(mutableSetOf()) { it.parentId }
    return groupBy { byId.categoryOf(it.tag) }
        .mapNotNull { (category, options) ->
            category?.let {
                val entries = options.filter { option -> option.tag.id != it.id }
                val branches = entries.branchesBelow(it, byId, parentIds, language)
                TagCategoryGroup(
                    category = it,
                    categoryOption = options.firstOrNull { option -> option.tag.id == it.id },
                    entries = entries,
                    branches = branches,
                    looseEntries = entries.filter { option -> branches.none { branch -> branch.contains(option) } },
                )
            }
        }
        // "Looking for" first, right after "for you" (user, 2026-12-06), then A-Z
        .sortedWith(
            compareBy<TagCategoryGroup> { it.category.group?.kind != TagGroupKind.LOOKING_FOR }
                .thenBy { it.category.names.nameFor(language).lowercase() }
        )
}

/**
 * The branches of [category] among these entries, A-Z: a branch is an entry right below the
 * category that has entries of its own in the catalog. A branch shows even when only it or only
 * its tags are offered.
 */
private fun List<TagSuggestion>.branchesBelow(
    category: Tag,
    byId: Map<String, Tag>,
    parentIds: Set<String>,
    language: LanguageSetting,
): List<TagBranch> {
    fun branchOf(tag: Tag): Tag? = byId.ancestorBelow(category.id, tag)?.takeIf { it.id in parentIds }
    return groupBy { option -> branchOf(option.tag) }
        .mapNotNull { (branch, options) ->
            branch?.let {
                TagBranch(
                    branch = it,
                    branchOption = options.firstOrNull { option -> option.tag.id == it.id },
                    entries = options.filter { option -> option.tag.id != it.id },
                )
            }
        }
        .sortedBy { it.branch.names.nameFor(language).lowercase() }
}

private fun TagBranch.contains(option: TagSuggestion): Boolean =
    option.tag.id == branch.id || entries.any { it.tag.id == option.tag.id }

/** The entry of [tag]'s parent chain whose parent is [categoryId] ([tag] itself when it is one), null when the chain breaks. */
private fun Map<String, Tag>.ancestorBelow(categoryId: String, tag: Tag): Tag? {
    var current = tag
    val seen = mutableSetOf(tag.id) // A broken parent chain must not loop forever
    while (true) {
        val parentId = current.parentId ?: return null
        if (parentId == categoryId) return current
        current = this[parentId] ?: return null
        if (!seen.add(current.id)) return null
    }
}

/** The category at the top of [tag]'s parent chain ([tag] itself for a category), null when the chain breaks. */
internal fun Map<String, Tag>.categoryOf(tag: Tag): Tag? {
    var current = tag
    val seen = mutableSetOf(tag.id) // A broken parent chain must not loop forever
    while (true) {
        val parentId = current.parentId ?: return current
        current = this[parentId] ?: return null
        if (!seen.add(current.id)) return null
    }
}
