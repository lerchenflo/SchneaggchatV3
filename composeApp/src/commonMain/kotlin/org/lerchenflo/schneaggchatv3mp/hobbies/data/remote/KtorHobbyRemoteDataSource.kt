package org.lerchenflo.schneaggchatv3mp.hobbies.data.remote

import io.ktor.client.HttpClient
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.datasource.network.ServerClient
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Preferencemanager
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.HobbySyncResponse
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.UserHobbiesResponse
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.HobbyCreateRequest
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.HobbyResponse
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.SetUserHobbiesRequest
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.UserHobbyDto

/** [HobbyRemoteDataSource] over Ktor, against the server URL from [Preferencemanager]. */
class KtorHobbyRemoteDataSource(
    httpClient: HttpClient,
    preferenceManager: Preferencemanager,
    loggingRepository: Logger,
) : HobbyRemoteDataSource {

    private val server = ServerClient(httpClient, preferenceManager, loggingRepository)

    override suspend fun hobbySync(since: Long): DataResult<HobbySyncResponse, DataError> {
        return server.safeGet(endpoint = "/hobbies/sync?since=$since&page_size=500")
    }

    override suspend fun getUserHobbies(userId: String): DataResult<UserHobbiesResponse, DataError> {
        return server.safeGet(endpoint = "/hobbies/user/$userId")
    }

    override suspend fun setOwnHobbies(request: SetUserHobbiesRequest): DataResult<List<UserHobbyDto>, DataError> {
        return server.safePost(endpoint = "/hobbies/mine", body = request)
    }

    override suspend fun createHobby(request: HobbyCreateRequest): DataResult<HobbyResponse, DataError> {
        return server.safePost(endpoint = "/hobbies/create", body = request)
    }
}
