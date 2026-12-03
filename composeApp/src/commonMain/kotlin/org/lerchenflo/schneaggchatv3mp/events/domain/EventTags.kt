package org.lerchenflo.schneaggchatv3mp.events.domain

import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagGroupKind
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagSuggestion
import org.lerchenflo.schneaggchatv3mp.tags.domain.categoryOf
import org.lerchenflo.schneaggchatv3mp.tags.domain.idsAtOrBelow
import org.lerchenflo.schneaggchatv3mp.tags.domain.tagFilterGroups

/*
 * Event tags (user, 2026-11-29 / 2026-12-03): the creator tags an event with up to
 * [EVENT_TAGS_MAX] tags or whole groups of the normal profile groups with forEvents (never
 * relationship, looking for or gender). Public events that fit the user's own tags get a badge
 * and come first within their day; events can be filtered by tag like the chat list.
 */

/** An event's tags as catalog entries, and the own tag it fits ([match], public events only). */
data class EventTagInfo(val tags: List<Tag>, val match: Tag?)

/**
 * What the event tag picker offers: every tag and whole group of the normal profile groups with
 * forEvents; [selectedIds] come back [TagSuggestion.selected]. A-Z by the shown name in [language].
 */
fun eventTagOptions(catalog: List<Tag>, selectedIds: Collection<String>, language: LanguageSetting): List<TagSuggestion> {
    val byId = catalog.associateBy { it.id }
    val parentIds = catalog.mapNotNullTo(HashSet()) { it.parentId }
    return catalog
        .filter { entry ->
            val group = byId.categoryOf(entry)?.group
            group != null && group.kind == TagGroupKind.NORMAL && group.forProfile && group.forEvents &&
                (!entry.isCategory || entry.id in parentIds) // A group without tags says nothing
        }
        .map { TagSuggestion(tag = it, friendCount = 0, selected = it.id in selectedIds) }
        .sortedBy { it.tag.names.nameFor(language).lowercase() }
}

/**
 * The tag info of every event with tags (event id to info). Someone else's public event fits when
 * one of its tags is one of [ownTagIds] or a group above one (the server's push rule, levels
 * ignored); [EventTagInfo.match] is that own tag. The user's own events never "fit".
 */
fun eventTagInfos(events: List<Event>, catalog: List<Tag>, ownUserId: String?, ownTagIds: Set<String>): Map<String, EventTagInfo> {
    val byId = catalog.associateBy { it.id }
    return events
        .filter { it.tagIds.isNotEmpty() }
        .associate { event ->
            val tags = event.tagIds.mapNotNull { byId[it] }
            val canFit = event.visibility == EventVisibility.PUBLIC && event.creatorId != ownUserId
            val matchId = if (!canFit) null else tags.firstNotNullOfOrNull { tag ->
                catalog.idsAtOrBelow(tag.id).firstOrNull { it in ownTagIds }
            }
            event.id to EventTagInfo(tags = tags, match = matchId?.let { byId[it] })
        }
}

/** These events (of one day) with the ones that fit the user's tags first; the rest keep their order. */
fun List<Event>.matchingFirst(infos: Map<String, EventTagInfo>): List<Event> =
    sortedByDescending { infos[it.id]?.match != null }

/**
 * The events that pass the tag filters, like the chat list's filter: every filter group needs
 * one match (AND), one filter of a group is enough (OR). A filter matches an event tag at or
 * below it, and an event tagged with a whole group matches every tag in it. No filters: all.
 */
fun List<Event>.matchingTagFilters(catalog: List<Tag>, filterIds: Collection<String>): List<Event> {
    if (filterIds.isEmpty()) return this
    val neededPerGroup = catalog.tagFilterGroups(filterIds)
        .map { group -> group.flatMapTo(mutableSetOf()) { catalog.idsAtOrBelow(it.id) } }
    return filter { event ->
        val covered = event.tagIds.flatMapTo(mutableSetOf()) { catalog.idsAtOrBelow(it) }
        neededPerGroup.all { needed -> needed.any { it in covered } }
    }
}
