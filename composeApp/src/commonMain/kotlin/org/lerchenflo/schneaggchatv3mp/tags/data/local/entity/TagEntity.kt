package org.lerchenflo.schneaggchatv3mp.tags.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One row of the tag catalog (categories and tags), see [org.lerchenflo.schneaggchatv3mp.tags.domain.Tag]. */
@Entity(
    tableName = "tags",
    indices = [Index(value = ["parentId"])]
)
data class TagEntity(
    @PrimaryKey val id: String,
    val parentId: String?,
    val nameEn: String,
    val nameDe: String?,
    val nameIt: String?,
    val nameDeAt: String?,
    val forTags: Boolean?,
    val forEvents: Boolean?,
)
