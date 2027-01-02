package org.lerchenflo.schneaggchatv3mp.datasource.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.app.logging.LogEntry
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.ChatEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.ChatHistoryEdgeEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.ChatListRow
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.ChatMemberEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.LookedUpUserEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.MessageEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.MessageReaderEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.SnailTrailPointEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.UserEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.relations.ChatWithMembers
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.relations.MessageWithReaders
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.MembershipState
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.local.entity.ChatExtensionEntity
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.NetworkFriendshipStatus
import org.lerchenflo.schneaggchatv3mp.events.data.local.entity.EventEntity
import org.lerchenflo.schneaggchatv3mp.feedback.data.local.entity.FeedbackCommentSeenEntity
import org.lerchenflo.schneaggchatv3mp.feedback.data.local.entity.FeedbackEntryEntity
import org.lerchenflo.schneaggchatv3mp.games.data.local.entity.PlayerEntity
import org.lerchenflo.schneaggchatv3mp.offlinequeue.data.local.entity.QueuedActionEntity
import org.lerchenflo.schneaggchatv3mp.schneaggmap.data.local.entity.MapEntryEntity
import org.lerchenflo.schneaggchatv3mp.tags.data.local.entity.TagEntity
import org.lerchenflo.schneaggchatv3mp.utilities.annotations.ComboAnnotationTypes

/**
 * The rows of `messages m` a chat shows: not deleted (tombstones stay hidden), and inside the
 * loaded history - `createdVersion` at or above the chat's edge ([ChatHistoryEdgeEntity]) - or a
 * local row (`createdVersion` 0: pending send, push row). The chat screen, the chat list, unread
 * counts, search and shared content all use it, so they agree on what a chat holds.
 */
private const val SHOWN_MESSAGE =
    "m.deleted = 0 AND (m.createdVersion = 0 OR m.createdVersion >= " +
        "COALESCE((SELECT e.edge FROM chat_history_edges e WHERE e.chatId = m.chatId), 0))"

/** The message types that have a file on the device. */
private val MEDIA_MESSAGE_TYPES = listOf(MessageType.IMAGE.name, MessageType.AUDIO.name, MessageType.FILE.name)

@Dao
interface UserDao {

    @Upsert()
    suspend fun upsert(userEntity: UserEntity) //Suspend: Async mit warten

    @Query("DELETE FROM users WHERE id = :userid")
    suspend fun delete(userid: String)

    @Query("SELECT * FROM users WHERE name LIKE '%' || :searchterm || '%'")
    fun getAllUsersFlow(searchterm: String = ""): Flow<List<UserEntity>>

    @Query("SELECT * FROM users")
    suspend fun getAllUsers() : List<UserEntity>

    @Query("SELECT * FROM users WHERE id = :userid")
    fun getUserbyIdFlow(userid: String?): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :userid")
    suspend fun getUserbyId(userid: String?): UserEntity?

    @Query("SELECT id, updatedAt FROM users")
    suspend fun getUserIdsWithChangeDates(): List<IdChangeDate>

    @Query("SELECT * FROM users WHERE id IN (:userids)")
    suspend fun getUsersByIds(userids: List<String>): List<UserEntity>

    @Query("SELECT * FROM users WHERE id IN (:userids)")
    fun getUsersByIdsFlow(userids: List<String>): Flow<List<UserEntity>>

}

@Dao
interface LookedUpUserDao {

    @Upsert
    suspend fun upsertAll(users: List<LookedUpUserEntity>)

    @Query("SELECT * FROM looked_up_users WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<LookedUpUserEntity>

    @Query("SELECT * FROM looked_up_users WHERE id IN (:ids)")
    fun getByIdsAsFlow(ids: List<String>): Flow<List<LookedUpUserEntity>>

    @Query("SELECT * FROM looked_up_users")
    fun getAllAsFlow(): Flow<List<LookedUpUserEntity>>

    @Query("SELECT * FROM looked_up_users WHERE fetchedAt < :fetchedBefore")
    suspend fun getFetchedBefore(fetchedBefore: Long): List<LookedUpUserEntity>

    /**
     * Stores a loaded picture file, but only while the row still names the picture version it was
     * loaded for (a lookup may have changed or hidden it meanwhile). @return the number of updated rows
     */
    @Query("UPDATE looked_up_users SET profilePictureUrl = :url WHERE id = :id AND profilePicUpdatedAt = :pictureUpdatedAt")
    suspend fun updateProfilePictureUrl(id: String, url: String, pictureUpdatedAt: Long): Int

    @Query("UPDATE looked_up_users SET profilePictureUrl = '' WHERE id IN (:ids)")
    suspend fun clearProfilePictureUrls(ids: List<String>)

    @Query("SELECT * FROM looked_up_users WHERE profilePictureUrl != ''")
    suspend fun getWithProfilePicture(): List<LookedUpUserEntity>

    @Query("DELETE FROM looked_up_users WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)
}

@Dao
interface SnailTrailDao {

    @Upsert
    suspend fun upsertPoints(points: List<SnailTrailPointEntity>): List<Long>

    @Query("DELETE FROM snail_trail_points WHERE userId = :userId")
    suspend fun deletePointsForUser(userId: String)

    @Query("SELECT * FROM snail_trail_points WHERE userId = :userId ORDER BY locationTime ASC")
    fun getPointsForUserFlow(userId: String): Flow<List<SnailTrailPointEntity>>

    @Query("SELECT * FROM snail_trail_points WHERE userId = :userId ORDER BY locationTime ASC")
    suspend fun getPointsForUser(userId: String): List<SnailTrailPointEntity>
}


@Dao
interface MessageDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessageEntity(messageEntity: MessageEntity): Long

    @Update
    suspend fun updateMessageEntity(messageEntity: MessageEntity)

    /**
     * Stores the file name of a message, unless it has no content any more: deleted, or a view-once message
     * that was opened. Changes only this column, so a write at the same time is not undone.
     * @return number of changed rows, 0 or 1
     * Keywords: media, file, path, name, link, update
     */
    @Query("UPDATE messages SET mediaPath = :fileName WHERE id = :messageId AND deleted = 0 AND NOT (viewOnce = 1 AND mediaExpired = 1)")
    suspend fun updateMediaPath(messageId: String, fileName: String): Int

    /**
     * Marks the media of a message as deleted on the server. A view-once message also loses its text and file
     * name, a normal one keeps its caption.
     * Keywords: media, expired, gone, view once, empty, update
     */
    @Query("""
        UPDATE messages SET
            mediaExpired = 1,
            content = CASE WHEN viewOnce = 1 THEN '' ELSE content END,
            mediaPath = CASE WHEN viewOnce = 1 THEN NULL ELSE mediaPath END
        WHERE id = :messageId
    """)
    suspend fun markMediaExpired(messageId: String)


    @Query("DELETE FROM messages WHERE localPK = :pk")
    suspend fun deleteMessageEntityByPk(pk: Long)

    @Query("SELECT * FROM messages WHERE id = :id")
    suspend fun getMessageEntityById(id: String): MessageEntity?

    @Query("SELECT * FROM messages WHERE id IN (:ids)")
    suspend fun getMessageEntitiesByIds(ids: List<String>): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE clientMessageId IN (:clientMessageIds)")
    suspend fun getMessageEntitiesByClientMessageIds(clientMessageIds: List<String>): List<MessageEntity>

    @Upsert
    suspend fun upsertReaders(readers: List<MessageReaderEntity>): List<Long>

    @Query("DELETE FROM message_readers WHERE messageId IN (:messageIds)")
    suspend fun deleteReadersForMessages(messageIds: List<String>)

    /**
     * Upserts a whole sync page in one transaction, so Room's invalidation tracker fires once for
     * the page instead of once per message - every fire re-runs the chat selector's query chain.
     */
    @Transaction
    suspend fun upsertMessagesWithReaders(messages: List<MessageWithReaders>) {
        val readersByMessageId = mutableMapOf<String, List<MessageReaderEntity>>()

        messages.forEach { message ->
            val upsertedId = upsertMessageEntity(message.messageEntity).id
            if (upsertedId != null && message.readers.isNotEmpty()) {
                readersByMessageId[upsertedId] = message.readers.map { it.copy(messageId = upsertedId) }
            }
        }

        if (readersByMessageId.isNotEmpty()) {
            deleteReadersForMessages(readersByMessageId.keys.toList())
            upsertReaders(readersByMessageId.values.flatten())
        }
    }

    /** Deletes the messages with these server ids, readers included, in one transaction. */
    @Transaction
    suspend fun deleteMessagesByIds(ids: List<String>) {
        deleteReadersForMessages(ids)
        deleteMessageEntitiesByIds(ids)
    }

    @Query("DELETE FROM messages WHERE id IN (:ids)")
    suspend fun deleteMessageEntitiesByIds(ids: List<String>)

    @Transaction
    suspend fun upsertMessageEntity(messageEntity: MessageEntity): MessageEntity {
        val existing = getMessageEntityById(messageEntity.id.orEmpty())
        if (existing != null) {
            updateMessageEntity(messageEntity.copy(localPK = existing.localPK))
        } else {
            insertMessageEntity(messageEntity)
        }
        // Get the message after insert/update
        val returnedMessage = getMessageEntityById(messageEntity.id.orEmpty())
        return returnedMessage ?: messageEntity
    }



    @Transaction
    @Query("SELECT * FROM messages WHERE id = :id")
    fun getMessageWithReadersByIdFlow(id: String): Flow<MessageWithReaders>


    @Transaction
    @Query("SELECT * FROM messages")
    fun getAllMessagesWithReadersFlow(): Flow<List<MessageWithReaders>>

    /**
     * The newest shown message of every chat - one row per chat instead of the whole message
     * table. Readers are deliberately not joined: the chat selector preview never reads them.
     *
     * The inner query leans on SQLite's bare-column rule: when a grouped query selects MAX() of one
     * column, the other selected columns are taken from the very row that MAX matched, so localPK
     * is the newest message's own primary key.
     */
    @Query("""
        SELECT * FROM messages WHERE localPK IN (
            SELECT localPK FROM (
                SELECT m.localPK AS localPK, MAX(m.sendDate) AS lastSendDate
                FROM messages m
                WHERE """ + SHOWN_MESSAGE + """
                GROUP BY m.chatId
            )
        )
    """)
    fun getLastMessagePerChatFlow(): Flow<List<MessageEntity>>

    /**
     * The newest [limit] shown messages of one chat, newest first - the order the chat screen
     * renders and relies on (see ChatViewModel.newestMessageId and MessageDisplayMapper, which read
     * the newest message off the front and group consecutive messages by walking the list in this
     * order).
     *
     * Limited because the chat screen re-runs this on every write to messages or readers: loading
     * the whole history (readers included) and remapping it each time made long chats slow. The
     * chat screen grows [limit] as the user scrolls up. The {chatId, sendDate} index answers it
     * newest first and stops after [limit] rows.
     */
    @Transaction
    @Query("""
        SELECT * FROM messages m
        WHERE m.chatId = :chatId AND """ + SHOWN_MESSAGE + """
        ORDER BY m.sendDate DESC
        LIMIT :limit
    """)
    fun getMessagesByChatIdFlow(chatId: String, limit: Int): Flow<List<MessageWithReaders>>

    /**
     * Number of shown messages in one chat sent at or after [sinceMillis] - how big the chat
     * screen's window has to be so a given message (the oldest unread, a search hit) is inside it.
     */
    @Query("""
        SELECT COUNT(*) FROM messages m
        WHERE m.chatId = :chatId
          AND m.sendDate >= :sinceMillis
          AND """ + SHOWN_MESSAGE)
    suspend fun getMessageCountSince(chatId: String, sinceMillis: Long): Int

    /**
     * Send date of the oldest shown unread message in one chat, or null when everything is read.
     * Same unread rule as ChatViewModel.captureNewMessagesBoundary: my own messages are always read.
     */
    @Query("""
        SELECT MIN(m.sendDate) FROM messages m
        WHERE m.chatId = :chatId
          AND m.myMessage = 0
          AND m.readByMe = 0
          AND """ + SHOWN_MESSAGE)
    suspend fun getOldestUnreadSendDate(chatId: String): Long?

    /**
     * Every shown image in one chat, newest first, for the chat's shared content screen.
     * Readers are deliberately not joined: the grid never reads them.
     */
    @Query("""
        SELECT * FROM messages m
        WHERE m.chatId = :chatId
          AND m.msgType = :imageType
          AND """ + SHOWN_MESSAGE + """
        ORDER BY m.sendDate DESC
    """)
    fun getImageMessagesForChatFlow(
        chatId: String,
        imageType: String = MessageType.IMAGE.name,
    ): Flow<List<MessageEntity>>

    /**
     * Every shown message of one [msgType] (a MessageType name) in one chat, newest first, for the
     * shared content screen's message list. Readers are not joined - the list never reads them.
     */
    @Query("""
        SELECT * FROM messages m
        WHERE m.chatId = :chatId
          AND m.msgType = :msgType
          AND """ + SHOWN_MESSAGE + """
        ORDER BY m.sendDate DESC
    """)
    fun getMessagesOfTypeForChatFlow(
        chatId: String,
        msgType: String,
    ): Flow<List<MessageEntity>>

    /** Number of shown messages in one chat, all types, for the chat details row. */
    @Query("""
        SELECT COUNT(*) FROM messages m
        WHERE m.chatId = :chatId
          AND """ + SHOWN_MESSAGE)
    fun getMessageCountForChatFlow(chatId: String): Flow<Int>

    /**
     * Shown messages of one chat whose text might carry a url, newest first, for the shared content
     * screen's link list. The two LIKEs are only a cheap prefilter and have to stay as wide as the
     * regex in extractLinks, which is what decides whether a row really counts - 'www.' is in there
     * because a link typed without a scheme carries no 'http' to match on.
     *
     * Image captions are included on purpose: a link pasted under a picture is still a shared link.
     * View-once messages are left out: neither the list nor the counter may tell what is in them.
     */
    @Query("""
        SELECT * FROM messages m
        WHERE m.chatId = :chatId
          AND m.viewOnce = 0
          AND (m.content LIKE '%http%' OR m.content LIKE '%www.%')
          AND """ + SHOWN_MESSAGE + """
        ORDER BY m.sendDate DESC
    """)
    fun getLinkCandidateMessagesForChatFlow(chatId: String): Flow<List<MessageEntity>>

    @Transaction
    @Query("SELECT * FROM messages WHERE id = :msgid")
    suspend fun getMessageById(msgid: String): MessageWithReaders?

    @Transaction
    @Query("SELECT * FROM messages WHERE localPK = :msgid")
    suspend fun getMessageById(msgid: Long): MessageWithReaders?


    @Query("DELETE FROM messages WHERE chatId = :chatId")
    suspend fun deleteMessagesForChat(chatId: String)

    /** Server rows of one chat (a rejoin starts the chat fresh); pending sends stay. */
    @Query("DELETE FROM messages WHERE chatId = :chatId AND sent = 1")
    suspend fun deleteSentMessagesForChat(chatId: String)

    // ─── Loaded history per chat (load on scroll) ───────────────────────────────

    @Query("SELECT * FROM chat_history_edges WHERE chatId = :chatId")
    suspend fun getHistoryEdge(chatId: String): ChatHistoryEdgeEntity?

    @Query("SELECT complete FROM chat_history_edges WHERE chatId = :chatId")
    fun isHistoryCompleteFlow(chatId: String): Flow<Boolean?>

    /** Active chats with older history still to load, the chat with the newest message first. */
    @Query("""
        SELECT e.chatId FROM chat_history_edges e
        JOIN chats c ON c.id = e.chatId
        WHERE e.complete = 0 AND c.membershipState = :active
        ORDER BY COALESCE((SELECT MAX(m.sendDate) FROM messages m WHERE m.chatId = e.chatId), c.updatedAt) DESC
    """)
    suspend fun getChatsWithOpenHistory(active: String = MembershipState.ACTIVE.name): List<String>

    /** True when every active chat's history is fully loaded; a chat without an edge counts as not loaded. */
    @Query("""
        SELECT NOT EXISTS (
            SELECT 1 FROM chats c LEFT JOIN chat_history_edges e ON e.chatId = c.id
            WHERE c.membershipState = :active AND (e.chatId IS NULL OR e.complete = 0)
        )
    """)
    suspend fun isEveryActiveHistoryComplete(active: String = MembershipState.ACTIVE.name): Boolean

    @Upsert
    suspend fun upsertHistoryEdges(edges: List<ChatHistoryEdgeEntity>)

    @Query("DELETE FROM chat_history_edges WHERE chatId = :chatId")
    suspend fun deleteHistoryEdge(chatId: String)

    @Transaction
    // Oldest first - the offline queue sends in this order
    @Query("SELECT * FROM messages WHERE sent = 0 ORDER BY localPK")
    suspend fun getUnsentMessages(): List<MessageWithReaders>

    @Query("SELECT EXISTS(SELECT 1 FROM messages WHERE sent = 0)")
    fun hasUnsentMessagesFlow(): Flow<Boolean>

    // Only shown rows of ACTIVE chats: the server refuses media of a chat the user left or that is
    // gone ("not a member"), so the media job would request them again on every sync; a row below
    // the loaded history gets its media once the backfill reaches it.
    @Transaction
    @Query("""
        SELECT * FROM messages m
        WHERE m.msgType = :type
          AND """ + SHOWN_MESSAGE + """
          AND EXISTS (SELECT 1 FROM chats c WHERE c.id = m.chatId AND c.membershipState = :active)
    """)
    suspend fun getShownMessagesOfType(
        type: String,
        active: String = MembershipState.ACTIVE.name,
    ): List<MessageWithReaders>

    /** Ids of the picture, voice and file messages that are not deleted: the sweep of stray files keeps their files. */
    @Query("SELECT id FROM messages WHERE id IS NOT NULL AND deleted = 0 AND msgType IN (:types)")
    suspend fun getMediaMessageIds(
        types: List<String> = MEDIA_MESSAGE_TYPES,
    ): List<String>

    /** Local numbers of every picture, voice and file message: the sweep keeps the files of unsent ones. */
    @Query("SELECT localPK FROM messages WHERE msgType IN (:types)")
    suspend fun getMediaMessageLocalPKs(
        types: List<String> = MEDIA_MESSAGE_TYPES,
    ): List<Long>

    /** Every picture, voice and file message of one chat, whatever its state (deleted, unsent, outside the loaded history). */
    @Transaction
    @Query("SELECT * FROM messages WHERE chatId = :chatId AND msgType IN (:types)")
    suspend fun getMediaMessagesOfChat(
        chatId: String,
        types: List<String> = MEDIA_MESSAGE_TYPES,
    ): List<MessageWithReaders>

    /**
     * View-once messages that still have their content here although nobody can open them any more: sent before
     * [sentBefore] (epoch ms), or received in a group the own user left. Without readers.
     * Keywords: view once, unopened, old, left, group, expired
     */
    @Query("""
        SELECT * FROM messages
        WHERE viewOnce = 1 AND mediaExpired = 0 AND deleted = 0 AND id IS NOT NULL
          AND (
            (sendDate > 0 AND sendDate < :sentBefore)
            OR (myMessage = 0 AND chatId IN (SELECT c.id FROM chats c WHERE c.membershipState = :left))
          )
    """)
    suspend fun getUnopenableViewOnceMessages(
        sentBefore: Long,
        left: String = MembershipState.LEFT.name,
    ): List<MessageEntity>

    @Transaction
    @Query("UPDATE messages SET id = :serverId, sent = 1 WHERE localPK = :localPK")
    suspend fun markMessageAsSent(serverId: String, localPK: Long)

    /**
     * Number of chats holding at least one shown unread message, for the chat tab's nav bar badge -
     * chats, not messages, so ten unread lines in one group count once.
     *
     * Mirrors the per-chat unread rule of [ChatDao.getChatListRowsFlow]: my own messages are read by
     * definition and SYSTEM lines never raise a badge. Only chats the selector lists count (an
     * ACTIVE GROUP chat, or a DIRECT chat whose partner is an accepted friend), so a chat the
     * user can't see never lights a badge they have no way to clear.
     */
    @Query("""
        SELECT COUNT(DISTINCT m.chatId) FROM messages m
        JOIN chats c ON c.id = m.chatId
        WHERE m.readByMe = 0 AND m.myMessage = 0 AND m.msgType != :systemType
          AND """ + SHOWN_MESSAGE + """
          AND c.membershipState = :active
          AND (
            c.type = :groupType
            OR EXISTS (SELECT 1 FROM users u WHERE u.id = c.partnerUserId AND u.frienshipStatus = :acceptedFriendship)
          )
    """)
    fun getUnreadChatCountFlow(
        systemType: String = MessageType.SYSTEM.name,
        active: String = MembershipState.ACTIVE.name,
        groupType: String = ChatType.GROUP.name,
        acceptedFriendship: String = NetworkFriendshipStatus.ACCEPTED.name,
    ): Flow<Int>
}

@Dao
interface MessageReaderDao {

    @Upsert()
    suspend fun upsertReader(reader: MessageReaderEntity): Long

    @Upsert
    suspend fun upsertReaders(readers: List<MessageReaderEntity>): List<Long>

    @Query("DELETE FROM message_readers WHERE messageId = :messageId")
    suspend fun deleteReadersForMessage(messageId: String)

    @Query("DELETE FROM message_readers WHERE messageId IN (SELECT id FROM messages WHERE chatId = :chatId)")
    suspend fun deleteReadersForChatMessages(chatId: String)

    @Query("DELETE FROM message_readers WHERE messageId IN (SELECT id FROM messages WHERE chatId = :chatId AND sent = 1)")
    suspend fun deleteReadersForSentChatMessages(chatId: String)
}



@Dao
interface ChatDao {
    @Upsert
    suspend fun upsertChat(chat: ChatEntity)

    @Query("SELECT id, updatedAt FROM chats")
    suspend fun getChatIdsWithChangeDates(): List<IdChangeDate>

    @Query("DELETE FROM chats WHERE id = :chatId")
    suspend fun deleteChat(chatId: String)

    @Transaction
    @Query("SELECT * FROM chats")
    fun getAllChatsWithMembersFlow(): Flow<List<ChatWithMembers>>

    @Transaction
    @Query("SELECT * FROM chats")
    suspend fun getAllChatsWithMembers(): List<ChatWithMembers>

    @Upsert
    suspend fun upsertMembers(members: List<ChatMemberEntity>): List<Long>

    @Query("DELETE FROM chat_members WHERE chatId = :chatId")
    suspend fun deleteMembersForChat(chatId: String)

    // Atomic so a concurrent upsert for the same chat (e.g. socket chatchange during a sync) can't
    // interleave delete+insert and leave duplicate member rows
    @Transaction
    suspend fun upsertChatWithMembers(chat: ChatEntity, members: List<ChatMemberEntity>) {
        upsertChat(chat)
        deleteMembersForChat(chat.id)
        upsertMembers(members)
    }

    @Query("UPDATE chats SET membershipState = :state WHERE id = :chatId")
    suspend fun setMembershipState(chatId: String, state: MembershipState)

    @Query("SELECT * FROM chats WHERE id = :chatId")
    suspend fun getChatById(chatId: String): ChatEntity?

    @Transaction
    @Query("SELECT * FROM chats WHERE id = :chatId")
    suspend fun getChatWithMembersById(chatId: String): ChatWithMembers?

    @Transaction
    @Query("SELECT * FROM chats WHERE id = :chatId")
    fun getChatWithMembersByIdFlow(chatId: String): Flow<ChatWithMembers?>

    /** The ids of these chats that are stored, for the unknown-chat check of incoming messages. */
    @Query("SELECT id FROM chats WHERE id IN (:chatIds)")
    suspend fun getStoredChatIds(chatIds: List<String>): List<String>

    /** The DIRECT chat with this partner, null when there is none. */
    @Query("SELECT id FROM chats WHERE type = :directType AND partnerUserId = :userId LIMIT 1")
    suspend fun getDirectChatIdForUser(userId: String, directType: String = ChatType.DIRECT.name): String?

    /** ACTIVE GROUP chats both users are members of. */
    @Transaction
    @Query("""
        SELECT * FROM chats
        WHERE type = :groupType
          AND membershipState = :active
          AND id IN (SELECT chatId FROM chat_members WHERE userId = :memberId1)
          AND id IN (SELECT chatId FROM chat_members WHERE userId = :memberId2)
    """)
    suspend fun getCommonGroupChatsWithMembers(
        memberId1: String,
        memberId2: String,
        groupType: String = ChatType.GROUP.name,
        active: String = MembershipState.ACTIVE.name,
    ): List<ChatWithMembers>

    /**
     * Every row of the chat selector in one query: ACTIVE GROUP chats and DIRECT chats whose
     * partner is an accepted friend (a deleted account has no user row, so its chat is hidden).
     * Counters over the shown rows: my own messages are read by definition and SYSTEM lines never
     * raise a badge (same rule as [MessageDao.getUnreadChatCountFlow]). Mention: an unread GROUP
     * message that names me or answers one of my messages; the text of a view-once message never counts.
     */
    @Query("""
        SELECT
            c.id AS chatId,
            c.type AS type,
            c.partnerUserId AS partnerUserId,
            c.name AS chatName,
            c.profilePictureUrl AS chatPictureUrl,
            c.description AS chatDescription,
            c.membershipState AS membershipState,
            u.name AS partnerName,
            u.nickName AS partnerNickName,
            u.profilePictureUrl AS partnerPictureUrl,
            u.status AS partnerStatus,
            u.description AS partnerDescription,
            u.frienshipStatus AS partnerFriendshipStatus,
            u.requesterId AS partnerRequesterId,
            u.birthDate AS partnerBirthDate,
            u.phoneNumber AS partnerPhoneNumber,
            u.lastSeen AS partnerLastSeen,
            COALESCE(a.unreadCount, 0) AS unreadCount,
            COALESCE(a.unsentCount, 0) AS unsentCount,
            (c.type = :groupType AND EXISTS (
                SELECT 1 FROM messages m
                WHERE m.chatId = c.id
                  AND m.readByMe = 0 AND m.myMessage = 0 AND m.msgType != :systemType
                  AND """ + SHOWN_MESSAGE + """
                  AND (
                    (m.viewOnce = 0 AND m.content LIKE :mentionPattern)
                    OR m.poll LIKE :mentionPattern
                    OR EXISTS (SELECT 1 FROM messages r WHERE r.id = m.answerId AND r.senderId = :ownId)
                    -- A tag mention: the cheap LIKE first, so only messages with any @tag read the own tags
                    OR (
                        m.viewOnce = 0
                        AND (m.content LIKE '%' || :tagMentionPrefix || '%' OR m.poll LIKE '%' || :tagMentionPrefix || '%')
                        AND EXISTS (
                            SELECT 1 FROM users me, json_each(me.tags) t
                            WHERE me.id = :ownId
                              AND (
                                m.content LIKE '%' || :tagMentionPrefix || json_extract(t.value, '$.tagId') || '%'
                                OR m.poll LIKE '%' || :tagMentionPrefix || json_extract(t.value, '$.tagId') || '%'
                              )
                        )
                    )
                  )
            )) AS hasUnreadMention,
            EXISTS (SELECT 1 FROM events e WHERE e.chatId = c.id) AS hasEvent,
            (c.forkParentChatId IS NOT NULL) AS isFork,
            c.expiresAt AS expiresAt
        FROM chats c
        LEFT JOIN users u ON u.id = c.partnerUserId
        LEFT JOIN (
            SELECT
                m.chatId AS chatId,
                SUM(CASE WHEN m.myMessage = 0 AND m.readByMe = 0 AND m.msgType != :systemType THEN 1 ELSE 0 END) AS unreadCount,
                SUM(CASE WHEN m.sent = 0 THEN 1 ELSE 0 END) AS unsentCount
            FROM messages m
            WHERE """ + SHOWN_MESSAGE + """
            GROUP BY m.chatId
        ) a ON a.chatId = c.id
        -- Groups also when LEFT (read-only, history kept), DIRECT chats only with a friend
        WHERE c.type = :groupType
           OR (c.membershipState = :active AND u.frienshipStatus = :acceptedFriendship)
    """)
    fun getChatListRowsFlow(
        ownId: String,
        mentionPattern: String,
        /** `@tag/`: a mention of one of the own tags (the own user row's tags) counts too (user, 2026-12-05). */
        tagMentionPrefix: String = ComboAnnotationTypes.TAG.build(""),
        systemType: String = MessageType.SYSTEM.name,
        groupType: String = ChatType.GROUP.name,
        active: String = MembershipState.ACTIVE.name,
        acceptedFriendship: String = NetworkFriendshipStatus.ACCEPTED.name,
    ): Flow<List<ChatListRow>>
}

@Dao
interface LogDao {
    @Upsert
    suspend fun upsertLog(logEntry: LogEntry)

    @Query("SELECT * FROM logentry")
    fun getLogs() : Flow<List<LogEntry>>

    @Query("DELETE FROM logentry")
    suspend fun clearLogs()

    @Query("SELECT COUNT(*) FROM logentry")
    suspend fun getLogCount(): Int

    @Query("DELETE FROM logentry WHERE id NOT IN (SELECT id FROM logentry ORDER BY id DESC LIMIT 50)")
    suspend fun deleteOldLogs()
}



@Dao
interface AllDatabaseDao {
    @Query("DELETE FROM message_readers")
    suspend fun clearMessageReaders()

    @Query("DELETE FROM messages")
    suspend fun clearMessages()

    @Query("DELETE FROM sync_cursors")
    suspend fun clearSyncCursors()

    @Query("DELETE FROM users")
    suspend fun clearUsers()

    @Query("DELETE FROM snail_trail_points")
    suspend fun clearSnailTrailPoints()

    @Query("DELETE FROM chats")
    suspend fun clearChats()

    @Query("DELETE FROM chat_members")
    suspend fun clearChatMembers()

    @Query("DELETE FROM chat_history_edges")
    suspend fun clearChatHistoryEdges()

    @Query("DELETE FROM map_entries")
    suspend fun clearMapEntries()

    @Query("DELETE FROM events")
    suspend fun clearEvents()

    @Query("DELETE FROM chat_extensions")
    suspend fun clearChatExtensions()

    @Query("DELETE FROM feedback_entries")
    suspend fun clearFeedbackEntries()

    @Query("DELETE FROM feedback_comments_seen")
    suspend fun clearFeedbackCommentsSeen()

    @Query("DELETE FROM looked_up_users")
    suspend fun clearLookedUpUsers()

    @Query("DELETE FROM tags")
    suspend fun clearTags()

    @Query("DELETE FROM queued_actions")
    suspend fun clearQueuedActions()


    @Transaction
    suspend fun clearAll() {
        // Clear tables in proper order to respect foreign key constraints
        clearMessageReaders()  // Child table first
        clearMessages()        // Then parent table
        clearSyncCursors()     // A cursor kept past an empty message table would skip the whole history
        clearSnailTrailPoints() // Child of users - clear before users
        clearUsers()           // Finally users table
        clearChatMembers()
        clearChats()
        clearChatHistoryEdges() // Kept edges would hide the history of a chat the next login loads again
        clearMapEntries()
        clearEvents()
        clearChatExtensions()
        clearFeedbackEntries()
        clearFeedbackCommentsSeen()
        clearLookedUpUsers()
        clearTags()         // Logout also resets the stored catalog version, so the next sync refills it from 0
        clearQueuedActions() // Waiting changes belong to the account that made them
    }
}

@Dao
interface QueuedActionDao {

    /** Inserts [entity]; the unique target index removes a waiting row for the same target first. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReplacingTarget(entity: QueuedActionEntity)

    @Query("SELECT * FROM queued_actions WHERE target = :target")
    suspend fun getByTarget(target: String): QueuedActionEntity?

    @Query("SELECT * FROM queued_actions WHERE refusal IS NULL ORDER BY createdAt ASC")
    fun getWaitingFlow(): Flow<List<QueuedActionEntity>>

    @Query("SELECT * FROM queued_actions WHERE refusal IS NULL ORDER BY createdAt ASC")
    suspend fun getWaiting(): List<QueuedActionEntity>

    @Query("SELECT * FROM queued_actions WHERE refusal IS NOT NULL ORDER BY createdAt ASC")
    fun getRefusedFlow(): Flow<List<QueuedActionEntity>>

    @Query("UPDATE queued_actions SET attempts = attempts + 1 WHERE id = :id")
    suspend fun countFailedAttempt(id: String)

    @Query("UPDATE queued_actions SET refusal = :refusal WHERE id = :id")
    suspend fun markRefused(id: String, refusal: String)

    @Query("DELETE FROM queued_actions WHERE id = :id")
    suspend fun delete(id: String)
}

/** The stored positions of the server sync streams ([SyncCursorEntity]); shared by every feature that syncs by version. */
@Dao
interface SyncCursorDao {

    @Query("SELECT version FROM sync_cursors WHERE name = :name")
    suspend fun getSyncCursor(name: String): Long?

    @Upsert
    suspend fun upsertSyncCursor(cursor: SyncCursorEntity)
}

@Dao
interface MapEntryDao {

    @Upsert
    suspend fun upsert(mapEntryEntity: MapEntryEntity)

    @Query("SELECT updatedAt FROM map_entries WHERE id = :id")
    suspend fun getUpdatedAt(id: String): Long?

    @Query("DELETE FROM map_entries WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("SELECT * FROM map_entries")
    fun getAllFlow(): Flow<List<MapEntryEntity>>

    @Query("DELETE FROM map_entries WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface FeedbackEntryDao {

    @Upsert
    suspend fun upsertAll(entries: List<FeedbackEntryEntity>)

    @Query("SELECT id, updatedAt FROM feedback_entries")
    suspend fun getFeedbackEntryIdsWithChangeDates(): List<IdChangeDate>

    @Query("SELECT * FROM feedback_entries")
    fun getAllFlow(): Flow<List<FeedbackEntryEntity>>

    @Query("DELETE FROM feedback_entries WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    // ─── Seen comment counts (own entries) ─────────────────────────────────────

    @Query("SELECT * FROM feedback_comments_seen")
    fun getSeenCommentCountsFlow(): Flow<List<FeedbackCommentSeenEntity>>

    /** Baseline for entries stored the first time; keeps rows that exist already. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSeenCommentCountsIfMissing(rows: List<FeedbackCommentSeenEntity>)

    @Upsert
    suspend fun upsertSeenCommentCount(row: FeedbackCommentSeenEntity)

    @Query("UPDATE feedback_comments_seen SET seenCommentCount = seenCommentCount + 1 WHERE entryId = :entryId")
    suspend fun incrementSeenCommentCount(entryId: String)

    @Query("DELETE FROM feedback_comments_seen WHERE entryId IN (:ids)")
    suspend fun deleteSeenCommentCounts(ids: List<String>)
}

@Dao
interface EventDao {

    @Upsert
    suspend fun upsert(eventEntity: EventEntity)

    @Query("SELECT id, updatedAt FROM events")
    suspend fun getEventIdsWithChangeDates(): List<IdChangeDate>

    @Query("SELECT * FROM events ORDER BY startDate ASC")
    fun getAllFlow(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE chatId = :chatId LIMIT 1")
    fun getEventFlowByChatId(chatId: String): Flow<EventEntity?>

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface ChatExtensionDao {

    @Upsert
    suspend fun upsert(extension: ChatExtensionEntity)

    @Query("SELECT updatedAt FROM chat_extensions WHERE id = :id")
    suspend fun getUpdatedAt(id: String): Long?

    @Query("SELECT id, updatedAt FROM chat_extensions")
    suspend fun getExtensionIdsWithChangeDates(): List<IdChangeDate>

    @Query("DELETE FROM chat_extensions WHERE id = :id")
    suspend fun delete(id: String)

    /** Purges everything of groups the user lost (left, removed or deleted). */
    @Query("DELETE FROM chat_extensions WHERE chatId IN (:chatIds)")
    suspend fun deleteForChats(chatIds: List<String>)

    @Query("SELECT * FROM chat_extensions WHERE chatId = :chatId ORDER BY createdAt ASC")
    fun getForChatFlow(chatId: String): Flow<List<ChatExtensionEntity>>

    @Query("SELECT * FROM chat_extensions WHERE id = :id")
    fun getFlow(id: String): Flow<ChatExtensionEntity?>
}

@Dao
interface TagDao {
    @Upsert
    suspend fun upsertAll(tags: List<TagEntity>)

    @Query("DELETE FROM tags WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("SELECT COUNT(*) FROM tags")
    suspend fun count(): Int

    @Query("SELECT * FROM tags")
    suspend fun getAll(): List<TagEntity>

    @Query("SELECT * FROM tags")
    fun getAllAsFlow(): Flow<List<TagEntity>>
}

@Dao
interface PlayerDao {
    @Query("SELECT * FROM players")
    fun getAllPlayersFlow(): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players")
    suspend fun getAllPlayers(): List<PlayerEntity>

    @Upsert
    suspend fun upsert(player: PlayerEntity)

    @Query("DELETE FROM players WHERE id = :playerId")
    suspend fun delete(playerId: String)
}

@Serializable
data class IdChangeDate(
    val id: String,
    val updatedAt: String
)

