package org.lerchenflo.schneaggchatv3mp.tags.data.remote

import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto.TagSyncResponse
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto.UserTagsResponse
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto.TagCreateRequest
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto.TagResponse
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto.SetUserTagsRequest
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.dto.UserTagDto

/** Server calls for tags. */
interface TagRemoteDataSource {

    /** One page of catalog changes after the catalog version [since] (0 = everything). */
    suspend fun tagSync(since: Long): DataResult<TagSyncResponse, DataError>

    /** The tags of one user, as far as their privacy setting lets the own user see them. */
    suspend fun getUserTags(userId: String): DataResult<UserTagsResponse, DataError>

    /** Replaces the own tags; answers them as stored. */
    suspend fun setOwnTags(request: SetUserTagsRequest): DataResult<List<UserTagDto>, DataError>

    /** Creates a tag, or answers the existing one with the same name. */
    suspend fun createTag(request: TagCreateRequest): DataResult<TagResponse, DataError>
}
