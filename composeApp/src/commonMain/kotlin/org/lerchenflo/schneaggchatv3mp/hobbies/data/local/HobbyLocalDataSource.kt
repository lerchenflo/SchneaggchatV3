package org.lerchenflo.schneaggchatv3mp.hobbies.data.local

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.Hobby

/** Local (Room) storage for the hobby catalog. */
interface HobbyLocalDataSource {

    suspend fun upsertHobbies(hobbies: List<Hobby>)

    suspend fun deleteHobbies(ids: List<String>)

    /** True when no catalog is stored, e.g. after the database was rebuilt. */
    suspend fun isEmpty(): Boolean

    fun getAllHobbiesFlow(): Flow<List<Hobby>>
}
