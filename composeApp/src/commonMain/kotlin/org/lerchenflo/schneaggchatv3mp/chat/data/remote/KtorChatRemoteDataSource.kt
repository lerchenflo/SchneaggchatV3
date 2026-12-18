package org.lerchenflo.schneaggchatv3mp.chat.data.remote

import io.ktor.client.HttpClient
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.ChatMemberActionRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.ChatSettingsRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.ChatSyncResponse
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.NetworkChatMemberAction
import org.lerchenflo.schneaggchatv3mp.chat.domain.HistoryVisibility
import org.lerchenflo.schneaggchatv3mp.datasource.network.ServerClient
import org.lerchenflo.schneaggchatv3mp.datasource.network.appendProfilePic
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.ChatResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.IdTimeStamp
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Preferencemanager

/** [ChatRemoteDataSource] over Ktor, against the server URL from [Preferencemanager]. */
class KtorChatRemoteDataSource(
    httpClient: HttpClient,
    preferenceManager: Preferencemanager,
    loggingRepository: Logger,
) : ChatRemoteDataSource {

    private val server = ServerClient(httpClient, preferenceManager, loggingRepository)

    override suspend fun getProfilePicForChatId(chatId: String): DataResult<ByteArray, DataError> {
        return server.safeGet(endpoint = "/chats/profilepic/$chatId")
    }

    override suspend fun createGroup(
        name: String,
        description: String,
        memberIds: List<String>,
        profilePicBytes: ByteArray,
        membersCanAdd: Boolean,
        historyVisibility: HistoryVisibility,
        forkedFromChatId: String?,
    ): DataResult<ChatResponse, DataError> {
        return server.safePostMultipart(
            endpoint = "/chats/create",
            parts = {
                append("name", name)
                append("description", description)
                append("memberlist", memberIds.joinToString(","))
                append("membersCanAdd", membersCanAdd.toString())
                append("historyVisibility", historyVisibility.name)
                forkedFromChatId?.let { append("parentChatId", it) }
                appendProfilePic(profilePicBytes, fileName = "image.png")
            }
        )
    }

    override suspend fun chatIdSync(chatIds: List<IdTimeStamp>): DataResult<ChatSyncResponse, DataError> {
        return server.safePost(
            endpoint = "/chats/sync",
            body = chatIds
        )
    }

    override suspend fun changeGroupProfilePic(newProfilePic: ByteArray, chatId: String, fileName: String): DataResult<ChatResponse, DataError> {
        return server.safePostMultipart(
            endpoint = "/chats/setprofilepic?chatid=$chatId",
            parts = { appendProfilePic(newProfilePic, fileName) }
        )
    }

    override suspend fun changeGroupMembers(action: NetworkChatMemberAction, userId: String, chatId: String): DataResult<ChatSyncResponse, DataError> {
        return server.safePost(
            endpoint = "/chats/changemembers",
            body = ChatMemberActionRequest(action = action, chatId = chatId, userId = userId)
        )
    }

    override suspend fun updateChatSettings(request: ChatSettingsRequest): DataResult<ChatResponse, DataError> {
        return server.safePost(
            endpoint = "/chats/settings",
            body = request
        )
    }

    override suspend fun deleteGroup(chatId: String): DataResult<Unit, DataError> {
        return server.safeDelete(endpoint = "/chats/delete?chatid=$chatId")
    }
}
