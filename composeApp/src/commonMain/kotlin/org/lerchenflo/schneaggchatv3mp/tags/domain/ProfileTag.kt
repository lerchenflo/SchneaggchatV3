package org.lerchenflo.schneaggchatv3mp.tags.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * A tag on someone's profile together with its catalog entry and [group], ready to be shown.
 * [level] is null in a group without levels.
 */
data class ProfileTag(
    val tag: Tag,
    val group: Tag?,
    val level: TagLevel?,
    val note: String?,
    val favourite: Boolean,
    /** The viewer has this tag too. */
    val sharedWithViewer: Boolean,
)

/**
 * The tags of one profile in showing order: starred ones first, the rest in the order they
 * were added. [shown] is the short list for a badge row (user, 2026-11-29: starred first, then a
 * few, then "+N"), [moreCount] how many only the full list shows.
 */
data class ProfileTags(
    val all: List<ProfileTag> = emptyList(),
) {
    val shown: List<ProfileTag> get() = all.take(SHOWN_LIMIT)
    val moreCount: Int get() = all.size - shown.size

    companion object {
        const val SHOWN_LIMIT = 8
    }
}

/**
 * Resolves a profile's tags against the [catalog] (id to entry) for showing them. Tags the
 * catalog doesn't know yet (created after the last catalog sync) are left out until it has them.
 * [viewerTagIds] are the viewer's own tags, for marking the shared ones.
 */
fun List<UserTag>.toProfileTags(
    catalog: Map<String, Tag>,
    viewerTagIds: Set<String>,
): ProfileTags = ProfileTags(
    all = mapNotNull { userTag ->
        val tag = catalog[userTag.tagId] ?: return@mapNotNull null
        ProfileTag(
            tag = tag,
            group = catalog.categoryOf(tag),
            level = userTag.level,
            note = userTag.note,
            favourite = userTag.favourite,
            sharedWithViewer = userTag.tagId in viewerTagIds,
        )
    }.sortedByDescending { it.favourite } // Stable sort: the rest keeps the order they were added
)

/**
 * [userTags] resolved against the [catalog] and marked against the [viewerTags], again
 * whenever one of them changes (e.g. the catalog sync brings a tag the profile already has).
 */
fun profileTagsFlow(
    userTags: Flow<List<UserTag>>,
    viewerTags: Flow<List<UserTag>>,
    catalog: Flow<List<Tag>>,
): Flow<ProfileTags> = combine(
    userTags,
    viewerTags.map { tags -> tags.mapTo(HashSet()) { it.tagId } },
    catalog.map { entries -> entries.associateBy { it.id } },
) { tags, viewerTagIds, catalogById ->
    tags.toProfileTags(catalog = catalogById, viewerTagIds = viewerTagIds)
}
