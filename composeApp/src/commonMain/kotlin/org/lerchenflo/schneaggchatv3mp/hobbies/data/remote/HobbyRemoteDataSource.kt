package org.lerchenflo.schneaggchatv3mp.hobbies.data.remote

import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.HobbySyncResponse
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.UserHobbiesResponse

/** Server calls for hobbies. */
interface HobbyRemoteDataSource {

    /** One page of catalog changes after the catalog version [since] (0 = everything). */
    suspend fun hobbySync(since: Long): DataResult<HobbySyncResponse, DataError>

    /** The hobbies of one user, as far as their privacy setting lets the own user see them. */
    suspend fun getUserHobbies(userId: String): DataResult<UserHobbiesResponse, DataError>
}
