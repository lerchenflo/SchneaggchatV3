package org.lerchenflo.schneaggchatv3mp.chat.data.remote

import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.ChatSettingsRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.ChatSyncResponse
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.NetworkChatMemberAction
import org.lerchenflo.schneaggchatv3mp.chat.domain.HistoryVisibility
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.ChatResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.IdTimeStamp

/** Server calls for chats (`/chats/...`): sync, group creation, picture, settings and members. */
interface ChatRemoteDataSource {

    suspend fun getProfilePicForChatId(chatId: String): DataResult<ByteArray, DataError>

    /** [forkedFromChatId] set: creates a fork of that GROUP chat, all members must be in it. */
    suspend fun createGroup(
        name: String,
        description: String,
        memberIds: List<String>, //Userids
        profilePicBytes: ByteArray,
        membersCanAdd: Boolean,
        historyVisibility: HistoryVisibility,
        forkedFromChatId: String? = null,
    ): DataResult<ChatResponse, DataError>

    suspend fun chatIdSync(chatIds: List<IdTimeStamp>): DataResult<ChatSyncResponse, DataError>

    /** Answers with the changed chat (new `profilePicUpdatedAt`). */
    suspend fun changeGroupProfilePic(newProfilePic: ByteArray, chatId: String, fileName: String = "profile.jpg"): DataResult<ChatResponse, DataError>

    /**
     * Answers with the chat in `updatedChats`; the own user left: its id in `leftChats`, or in
     * `deletedChats` when they were the last member.
     */
    suspend fun changeGroupMembers(action: NetworkChatMemberAction, userId: String, chatId: String): DataResult<ChatSyncResponse, DataError>

    /**
     * One partial update (name, description, delete timer, members-can-add, own mute); only the set
     * fields change. Answers with the chat, also when nothing changed.
     */
    suspend fun updateChatSettings(request: ChatSettingsRequest): DataResult<ChatResponse, DataError>

    /** Deletes the whole GROUP chat for every member (admins only). */
    suspend fun deleteGroup(chatId: String): DataResult<Unit, DataError>
}
