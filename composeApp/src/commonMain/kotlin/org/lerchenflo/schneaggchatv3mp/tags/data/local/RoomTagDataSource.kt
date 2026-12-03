package org.lerchenflo.schneaggchatv3mp.tags.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.datasource.database.AppDatabase
import org.lerchenflo.schneaggchatv3mp.tags.data.local.entity.toEntity
import org.lerchenflo.schneaggchatv3mp.tags.data.local.entity.toTag
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag

class RoomTagDataSource(
    private val database: AppDatabase,
) : TagLocalDataSource {

    override suspend fun upsertTags(tags: List<Tag>) {
        if (tags.isEmpty()) return
        database.tagDao().upsertAll(tags.map { it.toEntity() })
    }

    override suspend fun deleteTags(ids: List<String>) {
        if (ids.isEmpty()) return
        database.tagDao().deleteByIds(ids)
    }

    override suspend fun isEmpty(): Boolean =
        database.tagDao().count() == 0

    override fun getAllTagsFlow(): Flow<List<Tag>> =
        database.tagDao().getAllAsFlow().map { list -> list.map { it.toTag() } }
}
