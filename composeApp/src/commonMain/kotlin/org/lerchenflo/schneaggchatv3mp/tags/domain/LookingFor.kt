package org.lerchenflo.schneaggchatv3mp.tags.domain

import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting

/*
 * "Looking for" entries (user, 2026-12-03): each can carry up to [TagLimits.MAX_LINKED_TAGS]
 * tags of normal groups or gender ("Sportpartner · Skifahren, Weiblich") and ends 30 days after
 * it was added or renewed (the server sets [UserTag.expiresAt]). Others never see an ended one.
 */

/** "Renew" shows from this many days before the end on, so it is no clutter on a fresh entry. */
const val RENEW_OFFER_DAYS = 7

private const val DAY_MILLIS = 24L * 60 * 60 * 1000

/** True once this looking-for entry passed its end; other tags never end. */
fun UserTag.isExpiredAt(nowMillis: Long): Boolean = expiresAt?.let { it <= nowMillis } == true

/** Whole days until the end, rounded up (0 once it ended), null for a tag that never ends. */
fun UserTag.daysLeftAt(nowMillis: Long): Int? =
    expiresAt?.let { end -> ((end - nowMillis).coerceAtLeast(0) + DAY_MILLIS - 1) / DAY_MILLIS }?.toInt()

/** These tags without the looking-for entries that ended, as others see them (also from an older sync). */
fun List<UserTag>.withoutExpired(nowMillis: Long): List<UserTag> = filterNot { it.isExpiredAt(nowMillis) }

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

/** How an own looking-for entry stands: whole days left (0 once it ended) and whether it ended. */
data class LookingForStatus(val daysLeft: Int, val expired: Boolean) {
    /** "Renew" is offered once it ended or ends within [RENEW_OFFER_DAYS]. */
    val canRenew: Boolean get() = expired || daysLeft <= RENEW_OFFER_DAYS
}

/** The status of a looking-for entry the server gave an end, null for other tags. */
fun UserTag.lookingForStatusAt(nowMillis: Long): LookingForStatus? =
    daysLeftAt(nowMillis)?.let { LookingForStatus(daysLeft = it, expired = isExpiredAt(nowMillis)) }
