package org.lerchenflo.schneaggchatv3mp.hobbies.data.remote

import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.HobbySyncResponse
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.UserHobbiesResponse
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.HobbyCreateRequest
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.HobbyResponse
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.SetUserHobbiesRequest
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.UserHobbyDto

/** Server calls for hobbies. */
interface HobbyRemoteDataSource {

    /** One page of catalog changes after the catalog version [since] (0 = everything). */
    suspend fun hobbySync(since: Long): DataResult<HobbySyncResponse, DataError>

    /** The hobbies of one user, as far as their privacy setting lets the own user see them. */
    suspend fun getUserHobbies(userId: String): DataResult<UserHobbiesResponse, DataError>

    /** Replaces the own hobbies; answers them as stored. */
    suspend fun setOwnHobbies(request: SetUserHobbiesRequest): DataResult<List<UserHobbyDto>, DataError>

    /** Creates a hobby, or answers the existing one with the same name. */
    suspend fun createHobby(request: HobbyCreateRequest): DataResult<HobbyResponse, DataError>
}
