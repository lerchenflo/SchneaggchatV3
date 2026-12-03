package org.lerchenflo.schneaggchatv3mp.tags.data.local

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag

/** Local (Room) storage for the tag catalog. */
interface TagLocalDataSource {

    suspend fun upsertTags(tags: List<Tag>)

    suspend fun deleteTags(ids: List<String>)

    /** True when no catalog is stored, e.g. after the database was rebuilt. */
    suspend fun isEmpty(): Boolean

    fun getAllTagsFlow(): Flow<List<Tag>>
}
