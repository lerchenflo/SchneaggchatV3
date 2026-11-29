package org.lerchenflo.schneaggchatv3mp.hobbies.data.local.entity

import org.lerchenflo.schneaggchatv3mp.hobbies.domain.Hobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyNames

fun Hobby.toEntity(): HobbyEntity = HobbyEntity(
    id = id,
    parentId = parentId,
    nameEn = names.english,
    nameDe = names.german,
    nameIt = names.italian,
    nameDeAt = names.vori,
    forHobbies = forHobbies,
    forEvents = forEvents,
)

fun HobbyEntity.toHobby(): Hobby = Hobby(
    id = id,
    parentId = parentId,
    names = HobbyNames(
        english = nameEn,
        german = nameDe,
        italian = nameIt,
        vori = nameDeAt,
    ),
    forHobbies = forHobbies,
    forEvents = forEvents,
)
