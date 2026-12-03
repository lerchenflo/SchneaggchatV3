package org.lerchenflo.schneaggchatv3mp.tags.data.local.entity

import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagNames

fun Tag.toEntity(): TagEntity = TagEntity(
    id = id,
    parentId = parentId,
    nameEn = names.english,
    nameDe = names.german,
    nameIt = names.italian,
    nameDeAt = names.vori,
    forTags = forTags,
    forEvents = forEvents,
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
    forTags = forTags,
    forEvents = forEvents,
)
