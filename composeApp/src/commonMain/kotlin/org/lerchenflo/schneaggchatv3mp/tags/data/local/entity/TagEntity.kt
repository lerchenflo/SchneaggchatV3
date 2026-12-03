package org.lerchenflo.schneaggchatv3mp.tags.data.local.entity

import androidx.room.Embedded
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
    /** Groups only; all its columns are null on tags. */
    @Embedded(prefix = "group_") val group: TagGroupEntity?,
)

/** A group's rules as stored; the enums by name, see [org.lerchenflo.schneaggchatv3mp.tags.domain.TagGroupRules]. */
data class TagGroupEntity(
    val kind: String,
    val selection: String,
    val levels: Boolean,
    val userCreatable: Boolean,
    val defaultVisibility: String,
    val forProfile: Boolean,
    val forEvents: Boolean,
)
