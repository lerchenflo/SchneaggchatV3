package org.lerchenflo.schneaggchatv3mp.chat.data.local

import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.ChatListRow
import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.chat.domain.Chat
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMember
import org.lerchenflo.schneaggchatv3mp.datasource.database.IdChangeDate

/**
 * Local (Room) storage for chats (DIRECT and GROUP) and their members.
 */
interface ChatLocalDataSource {

    /** Upserts the chat and fully replaces its members (same pattern as Message + Readers). */
    suspend fun upsertChat(chat: Chat)

    suspend fun getChatIdsWithChangeDates(): List<IdChangeDate>

    fun getAllChatsFlow(): Flow<List<Chat>>

    suspend fun getAllChats(): List<Chat>

    /** Deletes the chat with its members, messages, readers, loaded-history edge and group extensions. */
    suspend fun deleteChat(chatId: String)

    /** The own user left or was removed: the chat stays with its history, read-only. */
    suspend fun markChatLeft(chatId: String)

    suspend fun updateChatProfilePicUrl(chatId: String, newUrl: String)

    /** The members of a chat as domain objects (empty list when not found). */
    suspend fun getChatMembers(chatId: String): List<ChatMember>

    fun getChatFlow(chatId: String): Flow<Chat?>

    suspend fun getChatById(chatId: String): Chat?

    /** Every ACTIVE GROUP chat that both [ownId] and [otherUserId] are members of. */
    suspend fun getCommonGroupChats(ownId: String, otherUserId: String): List<Chat>

    /** The DIRECT chat with this partner, null when there is none. */
    suspend fun getDirectChatIdForUser(userId: String): String?

    /** Every chat selector row in one query (see ChatDao.getChatListRowsFlow); [ownId] finds the mentions. */
    fun getChatListRowsFlow(ownId: String): Flow<List<ChatListRow>>

    /** The ids of [chatIds] that are not stored (an incoming message of such a chat needs a chat sync first). */
    suspend fun getUnknownChatIds(chatIds: Collection<String>): Set<String>
}
