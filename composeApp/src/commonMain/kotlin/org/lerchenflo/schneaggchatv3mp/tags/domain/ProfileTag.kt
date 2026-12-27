package org.lerchenflo.schneaggchatv3mp.tags.domain

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendshipStatus
import org.lerchenflo.schneaggchatv3mp.chat.domain.User
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.settings.domain.ProfilePicVisibility
import kotlin.time.Clock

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
    /** A looking-for entry's linked tags (e.g. Skifahren, Weiblich), in the user's order. */
    val linkedTags: List<Tag> = emptyList(),
    /** When a looking-for entry ends (epoch millis), null for other tags. */
    val expiresAt: Long? = null,
    /** A relationship entry's linked partner, null when there is none or the viewer may not see who it is. */
    val partner: LinkedPartner? = null,
)

/** The partner linked to a relationship entry, by the name the viewer knows them. */
data class LinkedPartner(
    val userId: String,
    val name: String,
    /** The profile's owner is together with the viewer. */
    val isViewer: Boolean,
)

/**
 * This user as the partner of [ownerId], or null when [viewerId] may not see who it is (user,
 * 2026-12-27): only friends of the partner get the name, and only when the partner lets them see
 * the relationship too (else the server leaves it out of their tags).
 */
private fun User.asPartnerOf(ownerId: String, viewerId: String?): LinkedPartner? {
    val isViewer = id == viewerId
    val visible = isViewer || (friendshipStatus == FriendshipStatus.ACCEPTED && tags.any { it.partnerId == ownerId })
    return if (visible) LinkedPartner(userId = id, name = displayName, isViewer = isViewer) else null
}

/** True for an entry of the "looking for" group ("Sucht Sportpartner"). */
val ProfileTag.isLookingFor: Boolean get() = group?.group?.kind == TagGroupKind.LOOKING_FOR

/**
 * The viewer has this tag too, in a normal group (hobbies, languages ...): shown in "in common".
 * Looking-for entries and the fixed groups (relationship, gender) never count as common.
 */
val ProfileTag.isInCommon: Boolean get() = sharedWithViewer && group?.group?.kind == TagGroupKind.NORMAL

/** True for the relationship entry ("Single", "Vergeben"). */
val ProfileTag.isRelationship: Boolean get() = group?.group?.kind == TagGroupKind.RELATIONSHIP

/**
 * The tags of one profile as someone else sees them (user, 2026-12-03): the ones in common in
 * their own section on top, below them one row with the [relationship] next to the birthday, the
 * looking-for entries (at most [LOOKING_FOR_LIMIT] there), then the starred ones, then the rest,
 * and "+N" for the full list. [all] is starred first, the rest in the order they were added.
 */
data class ProfileTags(
    val all: List<ProfileTag> = emptyList(),
) {
    val shared: List<ProfileTag> get() = all.filter { it.isInCommon }
    val shownShared: List<ProfileTag> get() = shared.take(SHARED_LIMIT)

    val relationship: ProfileTag? get() = all.firstOrNull { it.isRelationship }

    val shownOthers: List<ProfileTag>
        get() {
            val others = all.filterNot { it.isInCommon || it.isRelationship }
            val lookingFor = others.filter { it.isLookingFor }.take(LOOKING_FOR_LIMIT)
            return (lookingFor + others.filterNot { it.isLookingFor }).take(SHOWN_LIMIT)
        }

    /** Anything below the ones in common: relationship, the short row or "+N". */
    val hasOthers: Boolean get() = relationship != null || shownOthers.isNotEmpty() || moreCount > 0

    /** How many only the full list shows. */
    val moreCount: Int get() = all.size - shownShared.size - shownOthers.size - (if (relationship != null) 1 else 0)

    companion object {
        const val SHARED_LIMIT = 6
        const val SHOWN_LIMIT = 8
        const val LOOKING_FOR_LIMIT = 3
    }
}

/** One group of a profile's tags, e.g. "Sprachen: Englisch, Italienisch". */
data class ProfileTagGroup(
    val group: Tag,
    val tags: List<ProfileTag>,
)

/** The full list of a profile's tags: the ones in common first, then the rest by group. */
data class ProfileTagList(
    val shared: List<ProfileTag>,
    val groups: List<ProfileTagGroup>,
)

/**
 * The full list for the "+N" sheet: [ProfileTags.shared] on top, every other tag under its group
 * (fixed groups first, then A-Z by the shown name in [language], like "About me").
 */
fun ProfileTags.toList(language: LanguageSetting): ProfileTagList = ProfileTagList(
    shared = shared,
    groups = all.filterNot { it.isInCommon }.byGroup(language).map { (group, tags) -> ProfileTagGroup(group, tags) },
)

/**
 * Resolves a profile's tags against the [catalog] (id to entry) for showing them. Tags the
 * catalog doesn't know yet (created after the last catalog sync) are left out until it has them.
 * [viewerTagIds] are the viewer's own tags, for marking the shared ones; [partner] goes to the
 * relationship entry that links them.
 */
fun List<UserTag>.toProfileTags(
    catalog: Map<String, Tag>,
    viewerTagIds: Set<String>,
    partner: LinkedPartner? = null,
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
            linkedTags = userTag.linkedTagIds.mapNotNull { catalog[it] },
            expiresAt = userTag.expiresAt,
            partner = partner?.takeIf { it.userId == userTag.partnerId },
        )
    }.sortedByDescending { it.favourite } // Stable sort: the rest keeps the order they were added
)

/**
 * The tags in common for a new-friend search result (user, 2026-12-05): the ones in [firstIds]
 * (the search's tag filter with everything below it) first, the rest in profile order.
 */
fun ProfileTags.sharedWithFirst(firstIds: Set<String>): List<ProfileTag> =
    shared.sortedByDescending { it.tag.id in firstIds }

/**
 * [userTags] of [ownerId] (someone else) resolved against the [catalog], marked against the
 * [viewer]'s tags and with the linked partner, again whenever one of them changes (e.g. the catalog
 * sync brings a tag the profile already has). [userById] observes a user stored on this device.
 * Looking-for entries that ended are left out, as the server does.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun profileTagsFlow(
    ownerId: String,
    userTags: Flow<List<UserTag>>,
    viewer: Flow<User?>,
    catalog: Flow<List<Tag>>,
    userById: (userId: String) -> Flow<User?>,
): Flow<ProfileTags> = userTags.distinctUntilChanged().flatMapLatest { tags ->
    val partnerId = tags.firstNotNullOfOrNull { it.partnerId }
    combine(
        viewer,
        catalog.map { entries -> entries.associateBy { it.id } },
        if (partnerId == null) flowOf(null) else userById(partnerId),
    ) { viewerUser, catalogById, partner ->
        tags.withoutExpired(Clock.System.now().toEpochMilliseconds()).toProfileTags(
            catalog = catalogById,
            viewerTagIds = viewerUser?.tags.orEmpty().mapTo(HashSet()) { it.tagId },
            partner = partner?.asPartnerOf(ownerId = ownerId, viewerId = viewerUser?.id),
        )
    }
}

/** The own tags of one group on "About me", with who sees that group (user, 2026-12-03). */
data class ProfileTagSection(
    val group: Tag,
    val visibility: ProfilePicVisibility,
    val tags: List<ProfileTag>,
)

/**
 * These tags split by their group: the fixed groups first (looking for, relationship, gender),
 * then the others A-Z by the shown name in [language]; within a group the tags keep their order.
 * [visibilityByGroup] holds the user's own choices; a group without one uses its default.
 */
fun List<ProfileTag>.toSections(
    visibilityByGroup: Map<String, ProfilePicVisibility>,
    language: LanguageSetting,
): List<ProfileTagSection> = byGroup(language).mapNotNull { (group, tags) ->
    val rules = group.group ?: return@mapNotNull null
    ProfileTagSection(group = group, visibility = visibilityByGroup[group.id] ?: rules.defaultVisibility, tags = tags)
}

/** Who sees the section of group [kind]; null when no tag of that group is set. */
fun List<ProfileTagSection>.visibilityOf(kind: TagGroupKind): ProfilePicVisibility? =
    firstOrNull { it.group.group?.kind == kind }?.visibility

/**
 * These tags by their group: the fixed groups first (looking for, relationship, gender), then the
 * others A-Z by the shown name in [language]; within a group the tags keep their order. Tags whose
 * group isn't synced yet are left out.
 */
private fun List<ProfileTag>.byGroup(language: LanguageSetting): List<Pair<Tag, List<ProfileTag>>> =
    mapNotNull { tag -> tag.group?.takeIf { it.group != null }?.let { group -> group to tag } }
        .groupBy(keySelector = { it.first }, valueTransform = { it.second })
        .toList()
        .sortedWith(
            compareBy<Pair<Tag, List<ProfileTag>>> { SECTION_ORDER.indexOf(it.first.group?.kind) }
                .thenBy { it.first.names.nameFor(language).lowercase() }
        )

private val SECTION_ORDER = listOf(TagGroupKind.LOOKING_FOR, TagGroupKind.RELATIONSHIP, TagGroupKind.GENDER, TagGroupKind.NORMAL)
