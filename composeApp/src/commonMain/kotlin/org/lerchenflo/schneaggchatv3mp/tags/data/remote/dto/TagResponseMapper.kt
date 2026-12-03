package org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto

import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagNames
import org.lerchenflo.schneaggchatv3mp.tags.domain.UserTag

fun UserTagDto.toUserTag(): UserTag = UserTag(
    tagId = tagId,
    level = level,
    note = note,
    favourite = favourite,
)

fun UserTag.toDto(): UserTagDto = UserTagDto(
    tagId = tagId,
    level = level,
    note = note,
    favourite = favourite,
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
    forTags = forTags,
    forEvents = forEvents,
)
