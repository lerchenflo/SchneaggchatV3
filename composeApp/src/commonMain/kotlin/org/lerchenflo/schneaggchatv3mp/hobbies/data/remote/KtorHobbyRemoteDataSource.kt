package org.lerchenflo.schneaggchatv3mp.hobbies.data.remote

import io.ktor.client.HttpClient
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.datasource.network.ServerClient
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Preferencemanager
import org.lerchenflo.schneaggchatv3mp.hobbies.data.remote.dto.HobbySyncResponse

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
}
