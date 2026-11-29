package org.lerchenflo.schneaggchatv3mp.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.Hobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyRepository

/** In-memory [HobbyRepository]. The reads serve [hobbies]; the syncs are recorded only. */
class FakeHobbyRepository : HobbyRepository {

    val hobbies = MutableStateFlow<List<Hobby>>(emptyList())

    val syncCalls = CallLog<Unit>()

    override fun getAllHobbiesFlow(): Flow<List<Hobby>> = hobbies

    override suspend fun syncCatalog() {
        syncCalls.record(Unit)
    }

    override suspend fun syncCatalogIfOutdated(newVersion: Long) {
        syncCalls.record(Unit)
    }
}
