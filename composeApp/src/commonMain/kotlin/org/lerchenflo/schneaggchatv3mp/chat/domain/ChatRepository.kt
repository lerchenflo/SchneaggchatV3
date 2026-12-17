package org.lerchenflo.schneaggchatv3mp.chat.domain

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult

/**
 * Chats (DIRECT and GROUP) and their members: reads come from the local database, writes go to
 * the server first. Write calls return their error, the caller maps it to UI.
 */
interface ChatRepository {

    // ─── Reads (local database) ───────────────────────────────────────────────

    /** Every stored chat with its members, LEFT chats included. */
    fun getAllChatsFlow(): Flow<List<Chat>>

    fun getChatByIdFlow(chatId: String): Flow<Chat?>

    suspend fun getChatById(chatId: String): Chat?

    /** The members of a chat (empty list when the chat is not stored). */
    suspend fun getChatMembers(chatId: String): List<ChatMember>

    /** Every stored ACTIVE GROUP chat that both [ownId] and [otherUserId] are members of. */
    suspend fun getCommonGroupChats(ownId: String, otherUserId: String): List<Chat>

    /**
     * The DIRECT chat with [userId], null when there is none (never friends). The client never
     * creates one; the server does at the friendship accept.
     */
    suspend fun getDirectChatIdForUser(userId: String): String?

    // ─── Sync / pictures ──────────────────────────────────────────────────────

    /**
     * Pulls changed, left and deleted chats from the server into the local database. A left chat
     * stays (read-only, LEFT), a new or rejoined chat starts with an empty history.
     * @return the ids of the chats deleted during this sync, so the caller can purge their
     * messages once a parallel message sync settled.
     */
    suspend fun syncChats(): DataResult<List<String>, DataError>

    /** Downloads the profile pictures of these GROUP chats and stores their local paths. */
    suspend fun getProfilePicturesForChatIds(chatIds: List<String>)

    /** Downloads every stored GROUP chat's profile picture whose file is missing locally. */
    suspend fun fetchMissingChatPictures()

    // ─── Writes ───────────────────────────────────────────────────────────────

    /**
     * Creates a GROUP chat. [historyVisibility] is fixed for the chat's life.
     * [forkedFromChatId] set: a fork of that GROUP chat. Its members may be non-friends, but the
     * server only takes members of the parent.
     * @return the id of the created chat to directly open it
     */
    suspend fun createGroup(
        name: String,
        description: String,
        memberIds: List<String>,
        profilePic: ByteArray,
        membersCanAdd: Boolean,
        historyVisibility: HistoryVisibility,
        forkedFromChatId: String? = null,
    ): DataResult<String, DataError>

    suspend fun changeGroupProfilePic(chatId: String, newPic: ByteArray): EmptyDataResult<DataError>

    /**
     * One save of the GROUP chat settings; null = unchanged, so pass only what changed. Name and
     * description: any member. [membersCanAdd]: admins only (see [Chat.membersCanAdd]).
     */
    suspend fun changeGroupSettings(
        chatId: String,
        name: String? = null,
        description: String? = null,
        membersCanAdd: Boolean? = null,
    ): EmptyDataResult<DataError>

    /** Mutes or unmutes a chat for the own user only (DIRECT and GROUP); the own other devices follow. */
    suspend fun setMuted(chatId: String, muted: Boolean): EmptyDataResult<DataError>

    /** Adds or removes a member of a GROUP chat, or changes their admin flag. */
    suspend fun changeGroupMembers(action: ChatMemberAction, memberId: String, chatId: String): EmptyDataResult<DataError>

    /** Pass null for [expiresAt] to clear the expiry (the group never auto-expires). */
    suspend fun changeGroupExpiry(chatId: String, expiresAt: Long?): EmptyDataResult<DataError>

    /**
     * Deletes the whole GROUP chat for every member (admins only). A connected event is detached
     * and survives.
     */
    suspend fun deleteGroup(chatId: String): EmptyDataResult<DataError>

    /**
     * Removes a group the own user left from this device only, with its messages (user,
     * 2026-12-05). Nothing goes to the server; the other members keep the chat.
     */
    suspend fun deleteLeftChat(chatId: String)
}
