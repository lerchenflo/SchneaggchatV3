package org.lerchenflo.schneaggchatv3mp.hobbies.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One row of the hobby catalog (categories and hobbies), see [org.lerchenflo.schneaggchatv3mp.hobbies.domain.Hobby]. */
@Entity(
    tableName = "hobbies",
    indices = [Index(value = ["parentId"])]
)
data class HobbyEntity(
    @PrimaryKey val id: String,
    val parentId: String?,
    val nameEn: String,
    val nameDe: String?,
    val nameIt: String?,
    val nameDeAt: String?,
    val forHobbies: Boolean?,
    val forEvents: Boolean?,
)
