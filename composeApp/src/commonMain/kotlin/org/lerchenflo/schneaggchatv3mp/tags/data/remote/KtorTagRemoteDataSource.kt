package org.lerchenflo.schneaggchatv3mp.tags.data.remote

import io.ktor.client.HttpClient
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.datasource.network.ServerClient
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Preferencemanager
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto.TagSyncResponse
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto.UserTagsResponse
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto.TagCreateRequest
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto.TagResponse
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto.SetUserTagsRequest
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto.UserTagDto

/** [TagRemoteDataSource] over Ktor, against the server URL from [Preferencemanager]. */
class KtorTagRemoteDataSource(
    httpClient: HttpClient,
    preferenceManager: Preferencemanager,
    loggingRepository: Logger,
) : TagRemoteDataSource {

    private val server = ServerClient(httpClient, preferenceManager, loggingRepository)

    override suspend fun tagSync(since: Long): DataResult<TagSyncResponse, DataError> {
        return server.safeGet(endpoint = "/hobbies/sync?since=$since&page_size=500")
    }

    override suspend fun getUserTags(userId: String): DataResult<UserTagsResponse, DataError> {
        return server.safeGet(endpoint = "/hobbies/user/$userId")
    }

    override suspend fun setOwnTags(request: SetUserTagsRequest): DataResult<List<UserTagDto>, DataError> {
        return server.safePost(endpoint = "/hobbies/mine", body = request)
    }

    override suspend fun createTag(request: TagCreateRequest): DataResult<TagResponse, DataError> {
        return server.safePost(endpoint = "/hobbies/create", body = request)
    }
}
