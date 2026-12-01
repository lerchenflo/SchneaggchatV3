package org.lerchenflo.schneaggchatv3mp.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.Hobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyRepository
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.UserHobby

/** In-memory [HobbyRepository]. The reads serve [hobbies] and [userHobbies]; the syncs are recorded only. */
class FakeHobbyRepository : HobbyRepository {

    val hobbies = MutableStateFlow<List<Hobby>>(emptyList())

    /** What [fetchUserHobbies] answers, per user id. */
    var userHobbies: Map<String, List<UserHobby>> = emptyMap()

    val syncCalls = CallLog<Unit>()

    override fun getAllHobbiesFlow(): Flow<List<Hobby>> = hobbies

    override suspend fun syncCatalog() {
        syncCalls.record(Unit)
    }

    override suspend fun syncCatalogIfOutdated(newVersion: Long) {
        syncCalls.record(Unit)
    }

    override suspend fun fetchUserHobbies(userId: String): DataResult<List<UserHobby>, DataError> =
        DataResult.Success(userHobbies[userId].orEmpty())
}
