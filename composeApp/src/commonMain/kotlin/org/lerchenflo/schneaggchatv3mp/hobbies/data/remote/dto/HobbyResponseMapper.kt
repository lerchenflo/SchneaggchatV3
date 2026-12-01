package org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto

import org.lerchenflo.schneaggchatv3mp.hobbies.domain.Hobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyNames
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.UserHobby

fun UserHobbyDto.toUserHobby(): UserHobby = UserHobby(
    hobbyId = hobbyId,
    level = level,
    note = note,
    favourite = favourite,
)

fun UserHobby.toDto(): UserHobbyDto = UserHobbyDto(
    hobbyId = hobbyId,
    level = level,
    note = note,
    favourite = favourite,
)

fun HobbyResponse.toHobby(): Hobby = Hobby(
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
