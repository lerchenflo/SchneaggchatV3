package org.lerchenflo.schneaggchatv3mp.tags.domain

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult

/** The tag catalog: reads come from the local database, the server's changes are pulled in by a sync. */
interface TagRepository {

    /** Every category and tag of the catalog. */
    fun getAllTagsFlow(): Flow<List<Tag>>

    /** Pulls changed and deleted catalog entries from the server into the local database. */
    suspend fun syncCatalog()

    /** Runs [syncCatalog] only when the server's catalog [newVersion] is newer than the stored one. */
    suspend fun syncCatalogIfOutdated(newVersion: Long)

    /**
     * The tags of a user this device does not store (not a friend, no shared group), straight
     * from the server. Empty when they have none or hide them from the own user.
     */
    suspend fun fetchUserTags(userId: String): DataResult<List<UserTag>, DataError>

    /**
     * Replaces the own tags on the server with [tags] (the whole list, in showing order) and
     * returns them as stored. The looking-for entries in [renewTagIds] get 30 more days from now.
     * When the server says the catalog is outdated (a tag was merged or deleted meanwhile) the
     * catalog is pulled before the error returns, so a retry can work.
     */
    suspend fun setOwnTags(tags: List<UserTag>, renewTagIds: Set<String> = emptySet()): DataResult<List<UserTag>, DataError>

    /**
     * Creates a tag below the category [categoryId], usable by everyone at once, and stores it in
     * the local catalog. A name that already exists returns that tag instead.
     */
    suspend fun createTag(categoryId: String, names: TagNames): DataResult<Tag, DataError>
}
