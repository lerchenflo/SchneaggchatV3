package org.lerchenflo.schneaggchatv3mp.tags.domain

import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.settings.domain.ProfilePicVisibility

/*
 * "Looking for" entries (user, 2026-12-03): each can carry up to [TagLimits.MAX_LINKED_TAGS]
 * tags of normal groups or gender ("Sportpartner · Skifahren, Weiblich") and ends 30 days after
 * it was added or renewed (the server sets [UserTag.expiresAt]). Others never see an ended one.
 */

private const val DAY_MILLIS = 24L * 60 * 60 * 1000

/** True once this looking-for entry passed its end; other tags never end. */
fun UserTag.isExpiredAt(nowMillis: Long): Boolean = expiresAt?.let { it <= nowMillis } == true

/**
 * Days until the end, rounded to the nearest day (a fresh entry shows 30 even with the phone's
 * clock a bit off the server's), at least 1 while it runs, 0 once it ended; null for a tag that
 * never ends.
 */
fun UserTag.daysLeftAt(nowMillis: Long): Int? = expiresAt?.let { end ->
    val left = end - nowMillis
    if (left <= 0) 0 else ((left + DAY_MILLIS / 2) / DAY_MILLIS).coerceAtLeast(1).toInt()
}

/** These tags without the looking-for entries that ended, as others see them (also from an older sync). */
fun List<UserTag>.withoutExpired(nowMillis: Long): List<UserTag> = filterNot { it.isExpiredAt(nowMillis) }

/** The dating entries of "looking for" (server catalog ids, user 2026-12-06). */
val DATING_TAG_IDS: Set<String> = setOf("partner", "date")

/**
 * A dating entry only helps once strangers can find it: "looking for" and gender must be public to
 * match in the new-friend search (a search filters by gender), and the profile picture public to show
 * the face (user, 2026-12-06; gender 2026-12-11). A null visibility means no tag of that group is set,
 * so the search can't find it either.
 */
fun needsFindableHint(
    ownTagIds: Collection<String>,
    lookingForVisibility: ProfilePicVisibility?,
    genderVisibility: ProfilePicVisibility?,
    profilePicVisibility: ProfilePicVisibility,
): Boolean = ownTagIds.any { it in DATING_TAG_IDS } &&
    listOf(lookingForVisibility, genderVisibility, profilePicVisibility).any { it != ProfilePicVisibility.PUBLIC }

/** True when [tag] is an entry of the "looking for" group. */
fun Map<String, Tag>.isLookingFor(tag: Tag): Boolean = categoryOf(tag)?.group?.kind == TagGroupKind.LOOKING_FOR

/**
 * What a looking-for entry can link (the server's rule): every tag of a profile group of kind
 * normal or gender, never a group itself. [linkedIds] come back [TagSuggestion.selected].
 * A-Z by the shown name in [language].
 */
fun linkableTagOptions(catalog: List<Tag>, linkedIds: Collection<String>, language: LanguageSetting): List<TagSuggestion> {
    val byId = catalog.associateBy { it.id }
    return catalog
        .filter { tag ->
            val group = byId.categoryOf(tag)?.group
            !tag.isCategory && group?.forProfile == true && (group.kind == TagGroupKind.NORMAL || group.kind == TagGroupKind.GENDER)
        }
        .map { TagSuggestion(tag = it, friendCount = 0, selected = it.id in linkedIds) }
        .sortedBy { it.tag.names.nameFor(language).lowercase() }
}

/**
 * How an own looking-for entry stands: whole days left (0 once it ended) and whether it ended.
 * "Renew" is always offered (user, 2026-12-03: for someone who keeps looking).
 */
data class LookingForStatus(val daysLeft: Int, val expired: Boolean)

/** The status of a looking-for entry the server gave an end, null for other tags. */
fun UserTag.lookingForStatusAt(nowMillis: Long): LookingForStatus? =
    daysLeftAt(nowMillis)?.let { LookingForStatus(daysLeft = it, expired = isExpiredAt(nowMillis)) }
