package org.lerchenflo.schneaggchatv3mp.hobbies.domain

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult

/** The hobby catalog: reads come from the local database, the server's changes are pulled in by a sync. */
interface HobbyRepository {

    /** Every category and hobby of the catalog. */
    fun getAllHobbiesFlow(): Flow<List<Hobby>>

    /** Pulls changed and deleted catalog entries from the server into the local database. */
    suspend fun syncCatalog()

    /** Runs [syncCatalog] only when the server's catalog [newVersion] is newer than the stored one. */
    suspend fun syncCatalogIfOutdated(newVersion: Long)

    /**
     * The hobbies of a user this device does not store (not a friend, no shared group), straight
     * from the server. Empty when they have none or hide them from the own user.
     */
    suspend fun fetchUserHobbies(userId: String): DataResult<List<UserHobby>, DataError>

    /**
     * Replaces the own hobbies on the server with [hobbies] (the whole list, in showing order) and
     * returns them as stored. When the server says the catalog is outdated (a hobby was merged or
     * deleted meanwhile) the catalog is pulled before the error returns, so a retry can work.
     */
    suspend fun setOwnHobbies(hobbies: List<UserHobby>): DataResult<List<UserHobby>, DataError>

    /**
     * Creates a hobby below the category [categoryId], usable by everyone at once, and stores it in
     * the local catalog. A name that already exists returns that hobby instead.
     */
    suspend fun createHobby(categoryId: String, names: HobbyNames): DataResult<Hobby, DataError>
}
