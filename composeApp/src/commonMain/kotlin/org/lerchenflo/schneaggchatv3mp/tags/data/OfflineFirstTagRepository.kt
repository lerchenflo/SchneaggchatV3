package org.lerchenflo.schneaggchatv3mp.tags.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Preferencemanager
import org.lerchenflo.schneaggchatv3mp.tags.data.local.TagLocalDataSource
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.TagRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto.toTag
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagRepository
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.map
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto.toUserTag
import org.lerchenflo.schneaggchatv3mp.tags.domain.UserTag
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto.TagCreateRequest
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto.SetUserTagsRequest
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto.toDto
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagNames

class OfflineFirstTagRepository(
    private val tagLocalDataSource: TagLocalDataSource,
    private val tagRemoteDataSource: TagRemoteDataSource,
    private val preferenceManager: Preferencemanager,
    private val loggingRepository: Logger,
) : TagRepository {

    /** Two overlapping runs would both start from the same version and write the same pages twice. */
    private val catalogSyncLock = Mutex()

    override fun getAllTagsFlow(): Flow<List<Tag>> =
        tagLocalDataSource.getAllTagsFlow()

    override suspend fun syncCatalog() {
        SessionCache.requireLoggedIn() ?: return

        catalogSyncLock.withLock {
            var since = syncStartVersion()
            var moreEntries = true

            while (moreEntries) {
                when (val response = tagRemoteDataSource.tagSync(since = since).trackConnectivity()) {
                    is DataResult.Error<*> -> {
                        loggingRepository.logWarning("Tag catalog sync error: ${response.error}")
                        break // Never store a version past a page that was not applied
                    }

                    is DataResult.Success -> {
                        val page = response.data
                        // Merged entries need no re-pointing here: the server rewrites the users'
                        // tags and the event tags itself, and their own syncs bring the new ids.
                        tagLocalDataSource.deleteTags(page.deletedEntries.map { it.id })
                        tagLocalDataSource.upsertTags(page.updatedEntries.map { it.toTag() })
                        preferenceManager.saveTagCatalogVersion(page.newVersion)

                        if (page.moreEntries && page.newVersion <= since) {
                            loggingRepository.logWarning("Tag catalog sync: version did not advance ($since), stopping")
                            break
                        }
                        since = page.newVersion
                        moreEntries = page.moreEntries
                    }
                }
            }
        }
    }

    override suspend fun fetchUserTags(userId: String): DataResult<List<UserTag>, DataError> =
        tagRemoteDataSource.getUserTags(userId).trackConnectivity()
            .map { response -> response.tags.map { it.toUserTag() } }

    override suspend fun setOwnTags(tags: List<UserTag>, renewTagIds: Set<String>): DataResult<List<UserTag>, DataError> {
        val result = tagRemoteDataSource.setOwnTags(SetUserTagsRequest(tags.map { it.toDto(renew = it.tagId in renewTagIds) }))
            .trackConnectivity()
        if (result is DataResult.Error && result.error is DataError.Conflict) syncCatalog() // "Catalog outdated"
        return result.map { stored -> stored.map { it.toUserTag() } }
    }

    override suspend fun createTag(categoryId: String, names: TagNames): DataResult<Tag, DataError> =
        tagRemoteDataSource.createTag(
            TagCreateRequest(
                parentId = categoryId,
                nameEn = names.english,
                nameDe = names.german,
                nameIt = names.italian,
                nameDeAt = names.vori,
            )
        ).trackConnectivity()
            .map { it.toTag() }
            .onSuccess { tag -> tagLocalDataSource.upsertTags(listOf(tag)) }

    override suspend fun syncCatalogIfOutdated(newVersion: Long) {
        val storedVersion = preferenceManager.getTagCatalogVersion() ?: 0L
        if (newVersion > storedVersion) syncCatalog()
    }

    /**
     * The stored version, or 0 when the table is empty: after a database rebuild the stored
     * version would skip every entry the new table never got.
     */
    private suspend fun syncStartVersion(): Long =
        if (tagLocalDataSource.isEmpty()) 0L
        else preferenceManager.getTagCatalogVersion() ?: 0L
}
