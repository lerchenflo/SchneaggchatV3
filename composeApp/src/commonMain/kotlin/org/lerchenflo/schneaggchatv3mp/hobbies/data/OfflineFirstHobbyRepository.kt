package org.lerchenflo.schneaggchatv3mp.hobbies.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Preferencemanager
import org.lerchenflo.schneaggchatv3mp.hobbies.data.local.HobbyLocalDataSource
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.HobbyRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.toHobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.Hobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyRepository
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.map
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.toUserHobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.UserHobby
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.HobbyCreateRequest
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.SetUserHobbiesRequest
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.toDto
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyNames

class OfflineFirstHobbyRepository(
    private val hobbyLocalDataSource: HobbyLocalDataSource,
    private val hobbyRemoteDataSource: HobbyRemoteDataSource,
    private val preferenceManager: Preferencemanager,
    private val loggingRepository: Logger,
) : HobbyRepository {

    /** Two overlapping runs would both start from the same version and write the same pages twice. */
    private val catalogSyncLock = Mutex()

    override fun getAllHobbiesFlow(): Flow<List<Hobby>> =
        hobbyLocalDataSource.getAllHobbiesFlow()

    override suspend fun syncCatalog() {
        SessionCache.requireLoggedIn() ?: return

        catalogSyncLock.withLock {
            var since = syncStartVersion()
            var moreEntries = true

            while (moreEntries) {
                when (val response = hobbyRemoteDataSource.hobbySync(since = since).trackConnectivity()) {
                    is DataResult.Error<*> -> {
                        loggingRepository.logWarning("Hobby catalog sync error: ${response.error}")
                        break // Never store a version past a page that was not applied
                    }

                    is DataResult.Success -> {
                        val page = response.data
                        // Merged entries need no re-pointing here: the server rewrites the users'
                        // hobbies and the event tags itself, and their own syncs bring the new ids.
                        hobbyLocalDataSource.deleteHobbies(page.deletedEntries.map { it.id })
                        hobbyLocalDataSource.upsertHobbies(page.updatedEntries.map { it.toHobby() })
                        preferenceManager.saveHobbyCatalogVersion(page.newVersion)

                        if (page.moreEntries && page.newVersion <= since) {
                            loggingRepository.logWarning("Hobby catalog sync: version did not advance ($since), stopping")
                            break
                        }
                        since = page.newVersion
                        moreEntries = page.moreEntries
                    }
                }
            }
        }
    }

    override suspend fun fetchUserHobbies(userId: String): DataResult<List<UserHobby>, DataError> =
        hobbyRemoteDataSource.getUserHobbies(userId).trackConnectivity()
            .map { response -> response.hobbies.map { it.toUserHobby() } }

    override suspend fun setOwnHobbies(hobbies: List<UserHobby>): DataResult<List<UserHobby>, DataError> {
        val result = hobbyRemoteDataSource.setOwnHobbies(SetUserHobbiesRequest(hobbies.map { it.toDto() }))
            .trackConnectivity()
        if (result is DataResult.Error && result.error is DataError.Conflict) syncCatalog() // "Catalog outdated"
        return result.map { stored -> stored.map { it.toUserHobby() } }
    }

    override suspend fun createHobby(categoryId: String, names: HobbyNames): DataResult<Hobby, DataError> =
        hobbyRemoteDataSource.createHobby(
            HobbyCreateRequest(
                parentId = categoryId,
                nameEn = names.english,
                nameDe = names.german,
                nameIt = names.italian,
                nameDeAt = names.vori,
            )
        ).trackConnectivity()
            .map { it.toHobby() }
            .onSuccess { hobby -> hobbyLocalDataSource.upsertHobbies(listOf(hobby)) }

    override suspend fun syncCatalogIfOutdated(newVersion: Long) {
        val storedVersion = preferenceManager.getHobbyCatalogVersion() ?: 0L
        if (newVersion > storedVersion) syncCatalog()
    }

    /**
     * The stored version, or 0 when the table is empty: after a database rebuild the stored
     * version would skip every entry the new table never got.
     */
    private suspend fun syncStartVersion(): Long =
        if (hobbyLocalDataSource.isEmpty()) 0L
        else preferenceManager.getHobbyCatalogVersion() ?: 0L
}
