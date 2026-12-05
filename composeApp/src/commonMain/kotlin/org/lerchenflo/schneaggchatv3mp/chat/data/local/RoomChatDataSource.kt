package org.lerchenflo.schneaggchatv3mp.chat.data.local

import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.ChatListRow
import org.lerchenflo.schneaggchatv3mp.utilities.annotations.ComboAnnotationTypes
import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.toChat
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.toEntity
import org.lerchenflo.schneaggchatv3mp.chat.domain.Chat
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMember
import org.lerchenflo.schneaggchatv3mp.chat.domain.MembershipState
import org.lerchenflo.schneaggchatv3mp.datasource.database.AppDatabase
import org.lerchenflo.schneaggchatv3mp.datasource.database.IdChangeDate

class RoomChatDataSource(
    private val database: AppDatabase
) : ChatLocalDataSource {

    override suspend fun upsertChat(chat: Chat) {
        val chatWithMembers = chat.toEntity()
        database.chatDao().upsertChatWithMembers(
            chatWithMembers.chat,
            chatWithMembers.members.map { it.copy(chatId = chatWithMembers.chat.id) }
        )
    }

    override suspend fun getChatIdsWithChangeDates(): List<IdChangeDate> =
        database.chatDao().getChatIdsWithChangeDates()

    override fun getAllChatsFlow(): Flow<List<Chat>> =
        database.chatDao().getAllChatsWithMembersFlow().map { list -> list.map { it.toChat() } }

    override suspend fun getAllChats(): List<Chat> =
        database.chatDao().getAllChatsWithMembers().map { it.toChat() }

    override suspend fun deleteChat(chatId: String) {
        // A deleted chat no longer produces a message-sync signal - purge its messages here so
        // both /chats/sync and the socket chatchange path cover it.
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                database.messageReaderDao().deleteReadersForChatMessages(chatId)
                database.messageDao().deleteMessagesForChat(chatId)
                database.messageDao().deleteHistoryEdge(chatId)
                database.groupExtensionDao().deleteForOwners(listOf(chatId))
                database.chatDao().deleteMembersForChat(chatId)
                database.chatDao().deleteChat(chatId)
            }
        }
    }

    override suspend fun markChatLeft(chatId: String) {
        database.chatDao().setMembershipState(chatId, MembershipState.LEFT)
    }

    override suspend fun updateChatProfilePicUrl(chatId: String, newUrl: String) {
        val stored = database.chatDao().getChatById(chatId) ?: return
        database.chatDao().upsertChat(stored.copy(profilePictureUrl = newUrl))
    }

    override suspend fun getChatMembers(chatId: String): List<ChatMember> =
        database.chatDao().getChatWithMembersById(chatId)?.toChat()?.members ?: emptyList()

    override fun getChatFlow(chatId: String): Flow<Chat?> =
        database.chatDao().getChatWithMembersByIdFlow(chatId).map { it?.toChat() }

    override suspend fun getChatById(chatId: String): Chat? =
        database.chatDao().getChatWithMembersById(chatId)?.toChat()

    override suspend fun getCommonGroupChats(ownId: String, otherUserId: String): List<Chat> =
        database.chatDao().getCommonGroupChatsWithMembers(ownId, otherUserId).map { it.toChat() }

    override suspend fun getDirectChatIdForUser(userId: String): String? =
        database.chatDao().getDirectChatIdForUser(userId)

    override fun getChatListRowsFlow(ownId: String): Flow<List<ChatListRow>> =
        database.chatDao().getChatListRowsFlow(ownId, mentionPattern = "%" + ComboAnnotationTypes.USER.build(ownId) + "%")

    override suspend fun getUnknownChatIds(chatIds: Collection<String>): Set<String> {
        if (chatIds.isEmpty()) return emptySet()
        val distinct = chatIds.toSet()
        return distinct - database.chatDao().getStoredChatIds(distinct.toList()).toSet()
    }
}
