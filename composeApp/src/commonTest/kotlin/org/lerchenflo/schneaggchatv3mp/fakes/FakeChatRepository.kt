package org.lerchenflo.schneaggchatv3mp.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.chat.domain.Chat
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMember
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMemberAction
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.HistoryVisibility

/**
 * In-memory [ChatRepository]. The reads serve [chats]; the writes are recorded and answer with
 * [writeResult] / [createdGroupId] (they don't change [chats]).
 */
class FakeChatRepository : ChatRepository {

    data class CreateCall(
        val name: String,
        val description: String,
        val memberIds: List<String>,
        val profilePic: ByteArray,
        val historyVisibility: HistoryVisibility,
        val forkedFromChatId: String?,
    )

    data class MemberCall(val action: ChatMemberAction, val memberId: String, val chatId: String)

    val chats = MutableStateFlow<List<Chat>>(emptyList())

    /** Whether every write succeeds. */
    var writeResult: Boolean = true

    /** What [createGroup] answers; null means the creation failed. */
    var createdGroupId: String? = "created-group"

    /** Runs on every [syncChats]; its result is what the sync reports as removed chat ids. */
    var onSyncChats: suspend () -> List<String> = { emptyList() }
    var onFetchMissingChatPictures: suspend () -> Unit = {}

    val syncCalls = CallLog<Unit>()
    val fetchMissingChatPictureCalls = CallLog<Unit>()
    val profilePictureRequests = CallLog<List<String>>()
    val createCalls = CallLog<CreateCall>()
    val profilePicChanges = CallLog<Pair<String, ByteArray>>()
    val descriptionChanges = CallLog<Pair<String, String>>()
    val nameChanges = CallLog<Pair<String, String>>()
    val membersCanAddChanges = CallLog<Pair<String, Boolean>>()
    val muteChanges = CallLog<Pair<String, Boolean>>()
    val memberChanges = CallLog<MemberCall>()
    val expiryChanges = CallLog<Pair<String, Long?>>()
    val deleteCalls = CallLog<String>()

    // ─── Reads ────────────────────────────────────────────────────────────────

    override fun getAllChatsFlow(): Flow<List<Chat>> = chats

    override fun getChatByIdFlow(chatId: String): Flow<Chat?> = chats.map { list -> list.firstOrNull { it.id == chatId } }

    override suspend fun getChatById(chatId: String): Chat? = chats.value.firstOrNull { it.id == chatId }

    override suspend fun getChatMembers(chatId: String): List<ChatMember> =
        getChatById(chatId)?.members ?: emptyList()

    override suspend fun getCommonGroupChats(ownId: String, otherUserId: String): List<Chat> =
        chats.value.filter { chat ->
            val memberIds = chat.members.map { it.userId }
            chat.type == ChatType.GROUP && ownId in memberIds && otherUserId in memberIds
        }

    override suspend fun getDirectChatIdForUser(userId: String): String? =
        chats.value.firstOrNull { it.type == ChatType.DIRECT && it.partnerUserId == userId }?.id

    // ─── Sync / pictures ──────────────────────────────────────────────────────

    override suspend fun syncChats(): DataResult<List<String>, DataError> {
        syncCalls.record(Unit)
        return DataResult.Success(onSyncChats())
    }

    override suspend fun getProfilePicturesForChatIds(chatIds: List<String>) = profilePictureRequests.record(chatIds)

    override suspend fun fetchMissingChatPictures() {
        fetchMissingChatPictureCalls.record(Unit)
        onFetchMissingChatPictures()
    }

    // ─── Writes ───────────────────────────────────────────────────────────────

    override suspend fun createGroup(
        name: String,
        description: String,
        memberIds: List<String>,
        profilePic: ByteArray,
        membersCanAdd: Boolean,
        historyVisibility: HistoryVisibility,
        forkedFromChatId: String?,
    ): DataResult<String, DataError> {
        createCalls.record(CreateCall(name, description, memberIds, profilePic, historyVisibility, forkedFromChatId))
        return createdGroupId.toFakeDataResult()
    }

    override suspend fun changeGroupProfilePic(chatId: String, newPic: ByteArray): EmptyDataResult<DataError> {
        profilePicChanges.record(chatId to newPic)
        return writeResult.toFakeResult()
    }

    override suspend fun changeGroupSettings(
        chatId: String,
        name: String?,
        description: String?,
        membersCanAdd: Boolean?,
    ): EmptyDataResult<DataError> {
        name?.let { nameChanges.record(chatId to it) }
        description?.let { descriptionChanges.record(chatId to it) }
        membersCanAdd?.let { membersCanAddChanges.record(chatId to it) }
        return writeResult.toFakeResult()
    }

    override suspend fun setMuted(chatId: String, muted: Boolean): EmptyDataResult<DataError> {
        muteChanges.record(chatId to muted)
        return writeResult.toFakeResult()
    }

    override suspend fun changeGroupMembers(action: ChatMemberAction, memberId: String, chatId: String): EmptyDataResult<DataError> {
        memberChanges.record(MemberCall(action, memberId, chatId))
        return writeResult.toFakeResult()
    }

    override suspend fun changeGroupExpiry(chatId: String, expiresAt: Long?): EmptyDataResult<DataError> {
        expiryChanges.record(chatId to expiresAt)
        return writeResult.toFakeResult()
    }

    override suspend fun deleteGroup(chatId: String): EmptyDataResult<DataError> {
        deleteCalls.record(chatId)
        return writeResult.toFakeResult()
    }

    override suspend fun deleteLeftChat(chatId: String) {
        chats.value = chats.value.filterNot { it.id == chatId }
    }
}
