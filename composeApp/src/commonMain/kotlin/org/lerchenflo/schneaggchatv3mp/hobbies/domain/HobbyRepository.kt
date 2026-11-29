package org.lerchenflo.schneaggchatv3mp.hobbies.domain

import kotlinx.coroutines.flow.Flow

/** The hobby catalog: reads come from the local database, the server's changes are pulled in by a sync. */
interface HobbyRepository {

    /** Every category and hobby of the catalog. */
    fun getAllHobbiesFlow(): Flow<List<Hobby>>

    /** Pulls changed and deleted catalog entries from the server into the local database. */
    suspend fun syncCatalog()

    /** Runs [syncCatalog] only when the server's catalog [newVersion] is newer than the stored one. */
    suspend fun syncCatalogIfOutdated(newVersion: Long)
}
