package org.lerchenflo.schneaggchatv3mp.hobbies.data.remote

import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.HobbySyncResponse

/** Server calls for hobbies. */
interface HobbyRemoteDataSource {

    /** One page of catalog changes after the catalog version [since] (0 = everything). */
    suspend fun hobbySync(since: Long): DataResult<HobbySyncResponse, DataError>
}
