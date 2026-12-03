package org.lerchenflo.schneaggchatv3mp.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagNames
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.UserTag

/** In-memory [TagRepository]. The reads serve [tags] and [userTags]; the syncs are recorded only. */
class FakeTagRepository : TagRepository {

    val tags = MutableStateFlow<List<Tag>>(emptyList())

    /** What [fetchUserTags] answers, per user id. */
    var userTags: Map<String, List<UserTag>> = emptyMap()

    val syncCalls = CallLog<Unit>()

    override fun getAllTagsFlow(): Flow<List<Tag>> = tags

    override suspend fun syncCatalog() {
        syncCalls.record(Unit)
    }

    override suspend fun syncCatalogIfOutdated(newVersion: Long) {
        syncCalls.record(Unit)
    }

    override suspend fun fetchUserTags(userId: String): DataResult<List<UserTag>, DataError> =
        DataResult.Success(userTags[userId].orEmpty())

    val savedOwnTags = CallLog<List<UserTag>>()

    override suspend fun setOwnTags(tags: List<UserTag>, renewTagIds: Set<String>): DataResult<List<UserTag>, DataError> {
        savedOwnTags.record(tags)
        return DataResult.Success(tags)
    }

    override suspend fun createTag(categoryId: String, names: TagNames): DataResult<Tag, DataError> {
        val tag = Tag(id = names.english, parentId = categoryId, names = names, group = null)
        tags.value = tags.value + tag
        return DataResult.Success(tag)
    }
}
