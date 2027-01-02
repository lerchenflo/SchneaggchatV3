package org.lerchenflo.schneaggchatv3mp.chat.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.chat.data.local.ChatLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.MessageLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.UserLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.toChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendshipStatus
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageSearchResult
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.applySearchAndFilter
import org.lerchenflo.schneaggchatv3mp.chat.domain.toChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatselector.ChatFilter
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.UserSettingsRequest
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.PinnedChat
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.OfflineQueue
import org.lerchenflo.schneaggchatv3mp.settings.data.remote.SettingsRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.utilities.format.getCurrentTimeMillisString
import org.lerchenflo.schneaggchatv3mp.utilities.format.isBirthdayToday

//Message search in the chat selector: how much the user has to type before the message table is
//scanned, and how many hits are kept so a common word cannot build a list of thousands of rows.
private const val MESSAGE_SEARCH_MIN_TERM_LENGTH = 2
private const val MESSAGE_SEARCH_RESULT_LIMIT = 50

/**
 * [ChatListRepository] on top of the local Chat/User/Message data sources, with pinned chats from
 * [SettingsRepository].
 *
 * @param defaultDispatcher runs the in-memory list building (`flowOn`); tests pass their own.
 */
class OfflineFirstChatListRepository(
    private val userLocalDataSource: UserLocalDataSource,
    private val chatLocalDataSource: ChatLocalDataSource,
    private val messageLocalDataSource: MessageLocalDataSource,
    private val userIdentityRepository: UserIdentityRepository,
    private val settingsRepository: SettingsRepository,
    private val settingsRemoteDataSource: SettingsRemoteDataSource,
    private val offlineQueue: OfflineQueue,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ChatListRepository {

    /** A request answered offline leaves the list at once. */
    override fun getPendingFriends(searchTerm: String): Flow<List<ChatListItem>> {
        return userLocalDataSource.getAllUsersFlow(searchTerm)
            .withWaitingFriendRequests(offlineQueue)
            .map { list ->
                list.filter {
                    it.friendshipStatus == FriendshipStatus.PENDING
                }.map { user ->
                    user.toChatListItem()
                }
            }
    }


    /** Chats with unread messages, for the chat tab's nav bar badge. */
    override fun getUnreadChatCountFlow(): Flow<Int> = messageLocalDataSource.getUnreadChatCountFlow()

    /**
     * Every chat of the logged in user, unfiltered and sorted, for the chat selector.
     *
     * Three sources only: every row with its partner, counters and badges from one SQL query
     * ([ChatLocalDataSource.getChatListRowsFlow]), the newest message per chat
     * ([MessageLocalDataSource.getLastMessagePerChatFlow]) and the pins. Nothing here scales with
     * the number of messages. The rows hold only the shown user columns and pass
     * `distinctUntilChanged`, so a write to another user column (a friend's location tick) builds
     * no new list.
     *
     * Search and filter are deliberately not part of this flow: they run on the emitted list via
     * [applySearchAndFilter], so typing never re-subscribes to the database.
     */
    override fun getChatListFlow(userId: String): Flow<List<ChatListItem>> {
        val rowsFlow = chatLocalDataSource.getChatListRowsFlow(userId).distinctUntilChanged()
        val lastMessagesFlow = messageLocalDataSource.getLastMessagePerChatFlow()
            .distinctUntilChanged()
            .withNames { messages -> messages.flatMapTo(mutableSetOf()) { it.previewUserIds() } }
        val pinnedFlow = settingsRepository.getPinnedChatsFlow()

        return combine(rowsFlow, lastMessagesFlow, pinnedFlow) { rows, (lastMessages, previewNames), pinnedList ->
            val pinnedMap = pinnedList.associate { it.chatId to it.pinTimePoint }
            val lastMessageMap = lastMessages.associateBy { it.chatId }

            rows.map { row ->
                val last = lastMessageMap[row.chatId]
                row.toChatListItem(
                    lastMessage = last,
                    lastMessageNames = last?.previewNames(previewNames).orEmpty(),
                    pinned = pinnedMap[row.chatId] ?: 0L,
                )
            }.sortedForChatSelector()
        }.flowOn(defaultDispatcher)
    }

    /**
     * Get main screen available items as flow
     */
    override fun getChatSelectorFlow(
        searchTerm: String,
        userId: String,
        filter: ChatFilter
    ): Flow<List<ChatListItem>> {
        return getChatListFlow(userId).map { chats ->
            chats.applySearchAndFilter(searchTerm, filter)
        }
    }


    /**
     * Messages whose text matches [searchTerm], newest first, for the message section of the chat
     * selector search. Returns an empty flow for terms shorter than [MESSAGE_SEARCH_MIN_TERM_LENGTH]
     * so typing a single character never scans the whole message table.
     *
     * Matches message text (which doubles as the caption of image/audio/file messages), the name of a
     * sent file, plus poll title, description and vote options. Deleted messages are skipped - their content is a tombstone - and
     * so are view-once messages.
     */
    override fun getMessageSearchFlow(
        searchTerm: String,
        userId: String
    ): Flow<List<MessageSearchResult>> {
        val loweredSearch = searchTerm.trim().lowercase()
        if (loweredSearch.length < MESSAGE_SEARCH_MIN_TERM_LENGTH) return flowOf(emptyList())

        val messagesFlow = messageLocalDataSource.getAllMessages()
            .map { messages ->
                messages.asSequence()
                    .filter { it.matchesSearchTerm(loweredSearch) }
                    .sortedByDescending { it.getSendDateAsLong() }
                    .take(MESSAGE_SEARCH_RESULT_LIMIT)
                    .toList()
            }
            .withNames { messages -> messages.mapNotNullTo(mutableSetOf()) { it.senderId } }
        // The chats the selector lists: a hit in a hidden chat is not shown either
        val chatsFlow = chatLocalDataSource.getChatListRowsFlow(userId)
            .map { rows -> rows.associate { it.chatId to it.toChatListItem(lastMessage = null, lastMessageNames = emptyMap(), pinned = 0L) } }
            .distinctUntilChanged()

        return combine(messagesFlow, chatsFlow) { (messages, senderNames), chats ->
            messages
                .asSequence()
                .mapNotNull { message ->
                    val messageId = message.id ?: return@mapNotNull null
                    val chat = chats[message.chatId] ?: return@mapNotNull null

                    MessageSearchResult(
                        messageId = messageId,
                        chatId = chat.id,
                        chatName = chat.displayName,
                        chatProfilePictureUrl = chat.profilePictureUrl,
                        senderName = message.senderId?.let { senderNames[it] } ?: UserIdentityName.Unknown,
                        preview = message.searchPreview(),
                        sendDate = message.getSendDateAsLong(),
                    )
                }
                .toList()
        }.flowOn(defaultDispatcher)
    }

    /**
     * Pairs every emission with the names of the user ids [userIdsOf] picks from it. Subscribes to
     * the names again only when that set of ids changes.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> Flow<T>.withNames(userIdsOf: (T) -> Set<String>): Flow<Pair<T, Map<String, UserIdentityName>>> =
        flatMapLatest { value ->
            userIdentityRepository.observeUsers(userIdsOf(value))
                .map { users -> value to users.mapValues { (_, identity) -> identity.name } }
        }

    /** The names of [Message.previewUserIds], taken from [names]. */
    private fun Message.previewNames(names: Map<String, UserIdentityName>): Map<String, UserIdentityName> =
        previewUserIds().associateWith { names[it] ?: UserIdentityName.Unknown }

    /**
     * True when any searchable text of this message contains the already lowercased [term]. Never for a
     * view-once message: a hit would tell what is in it.
     * Keywords: message, search, match, term, caption, file name, poll
     */
    private fun Message.matchesSearchTerm(term: String): Boolean {
        if (deleted || viewOnce) return false
        if (content.lowercase().contains(term)) return true
        if (file?.name?.lowercase()?.contains(term) == true) return true

        val poll = poll ?: return false
        return poll.title.lowercase().contains(term) ||
                poll.description?.lowercase()?.contains(term) == true ||
                poll.voteOptions.any { it.text.lowercase().contains(term) }
    }

    /**
     * Text shown underneath a search result - without a text the poll title or the file name.
     * Keywords: message, search, result, preview, text, file name, poll
     */
    private fun Message.searchPreview(): String =
        content.ifBlank { poll?.title ?: file?.name.orEmpty() }


    // Pinned chats follow the same push pattern as the settings in SettingsRepository: write the
    // local preference first, then fire the partial-update request and ignore its result.

    /** Pins or unpins a chat locally, then pushes the whole resulting list (server stores it wholesale). */
    override suspend fun setPinnedChat(chatId: String, pinned: Boolean) {
        if (pinned) {
            settingsRepository.addPinnedChat(PinnedChat(chatId, getCurrentTimeMillisString().toLong()))
        } else {
            settingsRepository.removePinnedChat(chatId)
        }
        settingsRemoteDataSource.updateSettings(UserSettingsRequest(pinnedChats = settingsRepository.getPinnedChats())).trackConnectivity()
    }
}

/**
 * Chat selector order: pinned chats first (newest pin on top), then today's birthdays, then
 * everything else by last message. Birthdays are resolved once per item instead of inside the
 * comparator, which would re-parse the date and re-read the clock on every comparison.
 */
private fun List<ChatListItem>.sortedForChatSelector(): List<ChatListItem> =
    map { ChatSortKey(chat = it, birthdayToday = isBirthdayToday(it.birthDate)) }
        .sortedWith { a, b ->
            val aPinned = a.chat.pinned > 0L
            val bPinned = b.chat.pinned > 0L
            when {
                aPinned && bPinned -> b.chat.pinned.compareTo(a.chat.pinned)
                aPinned -> -1
                bPinned -> 1

                a.birthdayToday && !b.birthdayToday -> -1
                b.birthdayToday && !a.birthdayToday -> 1

                else -> {
                    val timeA = a.chat.lastMessage?.getSendDateAsLong() ?: 0L
                    val timeB = b.chat.lastMessage?.getSendDateAsLong() ?: 0L
                    timeB.compareTo(timeA)
                }
            }
        }
        .map { it.chat }

private class ChatSortKey(val chat: ChatListItem, val birthdayToday: Boolean)
