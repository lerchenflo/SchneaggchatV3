package org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto

import org.lerchenflo.schneaggchatv3mp.settings.domain.ProfilePicVisibility
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagGroupKind
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagGroupRules
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagNames
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagSelection
import org.lerchenflo.schneaggchatv3mp.tags.domain.UserTag

fun UserTagDto.toUserTag(): UserTag = UserTag(
    tagId = tagId,
    level = level,
    note = note,
    favourite = favourite,
    partnerId = partnerId,
    linkedTagIds = linkedTagIds,
    expiresAt = expiresAt,
)

/** [renew]: a looking-for entry runs another 30 days from now (the server sets [UserTag.expiresAt]). */
fun UserTag.toDto(renew: Boolean = false): UserTagDto = UserTagDto(
    tagId = tagId,
    level = level,
    note = note,
    favourite = favourite,
    partnerId = partnerId,
    linkedTagIds = linkedTagIds,
    renew = renew,
)

fun TagResponse.toTag(): Tag = Tag(
    id = id,
    parentId = parentId,
    names = TagNames(
        english = nameEn,
        german = nameDe,
        italian = nameIt,
        vori = nameDeAt,
    ),
    group = group?.toRules(),
)

/** Unknown enum values fall back to the normal rules, so a newer server can't break the catalog. */
fun TagGroupDto.toRules(): TagGroupRules = TagGroupRules(
    kind = TagGroupKind.entries.firstOrNull { it.name == kind } ?: TagGroupKind.NORMAL,
    selection = TagSelection.entries.firstOrNull { it.name == selection } ?: TagSelection.MANY,
    levels = levels,
    userCreatable = userCreatable,
    defaultVisibility = ProfilePicVisibility.fromName(defaultVisibility, ProfilePicVisibility.TAGS_DEFAULT),
    forProfile = forProfile,
    forEvents = forEvents,
)
