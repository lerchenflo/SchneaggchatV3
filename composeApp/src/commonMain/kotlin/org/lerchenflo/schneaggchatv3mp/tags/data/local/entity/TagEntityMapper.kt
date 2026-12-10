package org.lerchenflo.schneaggchatv3mp.tags.data.local.entity

import org.lerchenflo.schneaggchatv3mp.settings.domain.ProfilePicVisibility
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagGroupKind
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagGroupRules
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagNames
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagSelection

fun Tag.toEntity(): TagEntity = TagEntity(
    id = id,
    parentId = parentId,
    nameEn = names.english,
    nameDe = names.german,
    nameIt = names.italian,
    nameDeAt = names.vori,
    group = group?.let {
        TagGroupEntity(
            kind = it.kind.name,
            selection = it.selection.name,
            levels = it.levels,
            userCreatable = it.userCreatable,
            defaultVisibility = it.defaultVisibility.name,
            forProfile = it.forProfile,
            forEvents = it.forEvents,
        )
    },
)

fun TagEntity.toTag(): Tag = Tag(
    id = id,
    parentId = parentId,
    names = TagNames(
        english = nameEn,
        german = nameDe,
        italian = nameIt,
        vori = nameDeAt,
    ),
    group = group?.let {
        TagGroupRules(
            kind = TagGroupKind.entries.firstOrNull { kind -> kind.name == it.kind } ?: TagGroupKind.NORMAL,
            selection = TagSelection.entries.firstOrNull { selection -> selection.name == it.selection } ?: TagSelection.MANY,
            levels = it.levels,
            userCreatable = it.userCreatable,
            defaultVisibility = ProfilePicVisibility.fromName(it.defaultVisibility, ProfilePicVisibility.TAGS_DEFAULT),
            forProfile = it.forProfile,
            forEvents = it.forEvents,
        )
    },
)
