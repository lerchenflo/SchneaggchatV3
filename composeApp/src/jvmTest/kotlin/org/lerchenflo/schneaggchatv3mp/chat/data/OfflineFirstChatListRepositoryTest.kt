package org.lerchenflo.schneaggchatv3mp.chat.data

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.prop
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.lerchenflo.schneaggchatv3mp.chat.data.local.RoomChatDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.RoomMessageDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.RoomUserDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.toEntity
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendshipStatus
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.datasource.database.AppDatabase
import org.lerchenflo.schneaggchatv3mp.datasource.network.AppJson
import org.lerchenflo.schneaggchatv3mp.datasource.network.createHttpClient
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.UserSettingsRequest
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.PinnedChat
import org.lerchenflo.schneaggchatv3mp.fakes.FakeLogger
import org.lerchenflo.schneaggchatv3mp.fakes.FakeSettingsRepository
import org.lerchenflo.schneaggchatv3mp.fakes.FakeUserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.offlinequeue.data.RoomOfflineQueue
import org.lerchenflo.schneaggchatv3mp.testutil.createInMemoryAppDatabase
import org.lerchenflo.schneaggchatv3mp.testutil.createTestSettingsRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.testutil.resetGlobalState
import org.lerchenflo.schneaggchatv3mp.testutil.testDirectChat
import org.lerchenflo.schneaggchatv3mp.testutil.testGroup
import org.lerchenflo.schneaggchatv3mp.testutil.testMessage
import org.lerchenflo.schneaggchatv3mp.testutil.testUser
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

private const val OWN_ID = "me"

/**
 * [OfflineFirstChatListRepository] on a real in-memory Room database: which chats the list shows
 * (direct chats vs groups), their last message and counters, the unread badge, and pins.
 */
class OfflineFirstChatListRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: OfflineFirstChatListRepository
    private lateinit var userDataSource: RoomUserDataSource
    private lateinit var chatDataSource: RoomChatDataSource
    private lateinit var messageDataSource: RoomMessageDataSource
    private val settingsRepository = FakeSettingsRepository()
    private val userIdentityRepository = FakeUserIdentityRepository()

    /** Bodies of every `POST /users/settings`; any other request is recorded in [unexpectedRequests]. */
    private val settingsPushes = CopyOnWriteArrayList<UserSettingsRequest>()
    private val unexpectedRequests = CopyOnWriteArrayList<String>()

    private val server = MockEngine { request ->
        if (request.method == HttpMethod.Post && request.url.encodedPath == "/users/settings") {
            settingsPushes += AppJson.instance.decodeFromString(
                UserSettingsRequest.serializer(),
                request.body.toByteArray().decodeToString(),
            )
            respond("", HttpStatusCode.OK)
        } else {
            unexpectedRequests += "${request.method.value} ${request.url}"
            respond("Not served by this test", HttpStatusCode.NotFound)
        }
    }
    private val httpClient = createHttpClient(server)

    @BeforeTest
    fun setUp() {
        resetGlobalState()
    }

    @AfterTest
    fun tearDown() {
        try {
            assertThat(unexpectedRequests).isEmpty()
        } finally {
            httpClient.close()
            if (::database.isInitialized) database.close()
            resetGlobalState()
        }
    }

    /** `runTest` that first builds the repository with its list building on the test scheduler. */
    private fun runChatListTest(testBody: suspend TestScope.() -> Unit) = runTest {
        database = createInMemoryAppDatabase()
        userDataSource = RoomUserDataSource(database)
        chatDataSource = RoomChatDataSource(database)
        messageDataSource = RoomMessageDataSource(database)
        repository = OfflineFirstChatListRepository(
            userLocalDataSource = userDataSource,
            chatLocalDataSource = chatDataSource,
            messageLocalDataSource = messageDataSource,
            userIdentityRepository = userIdentityRepository,
            settingsRepository = settingsRepository,
            settingsRemoteDataSource = createTestSettingsRemoteDataSource(httpClient, FakeLogger()),
            offlineQueue = RoomOfflineQueue(database = database, senders = lazy { emptyList() }, logger = FakeLogger()),
            defaultDispatcher = StandardTestDispatcher(testScheduler),
        )
        testBody()
    }

    /**
     * Own user, two accepted friends (anna with messages, ben without), a pending request (dave),
     * their DIRECT chats ("c-<name>") and the group "hiking" with own, anna and ben.
     */
    private suspend fun seedUsersAndGroup() {
        listOf(
            testUser(OWN_ID, name = "Me", friendshipStatus = null),
            testUser("anna", name = "Anna"),
            testUser("ben", name = "Ben"),
            testUser("dave", name = "Dave", friendshipStatus = FriendshipStatus.PENDING, requesterId = "dave"),
        ).forEach { userDataSource.upsertUser(it.toEntity()) }
        listOf("anna", "ben", "dave").forEach { partner ->
            chatDataSource.upsertChat(testDirectChat("c-$partner", ownId = OWN_ID, partnerUserId = partner))
        }
        chatDataSource.upsertChat(testGroup("hiking", name = "Hiking", memberIds = listOf(OWN_ID, "anna", "ben")))
    }

    private suspend fun insert(vararg messages: Message) = messages.forEach { messageDataSource.upsertMessage(it) }

    private fun List<ChatListItem>.chat(id: String) = single { it.id == id }

    @Test
    fun `lists accepted friends and groups, without pending users or the own user`() = runChatListTest {
        seedUsersAndGroup()
        insert(
            testMessage("m1", senderId = "anna", chatId = "c-anna", sendDate = 1_000L),
            testMessage("m2", senderId = OWN_ID, chatId = "hiking", sendDate = 3_000L, myMessage = true),
            testMessage("m3", senderId = "dave", chatId = "c-dave", sendDate = 5_000L),
        )

        val chats = repository.getChatListFlow(OWN_ID).first()

        // Newest last message first; a chat without messages last
        assertThat(chats.map { it.id to it.type }).containsExactly("hiking" to ChatType.GROUP, "c-anna" to ChatType.DIRECT, "c-ben" to ChatType.DIRECT)
    }

    @Test
    fun `a direct chat collects both directions, a group chat its group messages`() = runChatListTest {
        seedUsersAndGroup()
        insert(
            testMessage("m1", senderId = "anna", chatId = "c-anna", sendDate = 1_000L, readByMe = false),
            testMessage("m2", senderId = "anna", chatId = "c-anna", sendDate = 2_000L, readByMe = false),
            testMessage("m3", senderId = OWN_ID, chatId = "c-anna", sendDate = 3_000L, myMessage = true),
            // still queued (offline send): no server id yet
            testMessage(null, senderId = OWN_ID, chatId = "c-anna", sendDate = 4_000L, myMessage = true, sent = false),
            testMessage("g1", senderId = "anna", chatId = "hiking", sendDate = 1_500L, readByMe = false),
            testMessage("g2", senderId = OWN_ID, chatId = "hiking", sendDate = 2_500L, myMessage = true),
            testMessage("g3", senderId = "ben", chatId = "hiking", sendDate = 3_500L, readByMe = true),
        )

        userIdentityRepository.identities.value = mapOf("ben" to UserIdentity("ben", UserIdentityName.Known("Ben")))

        val chats = repository.getChatListFlow(OWN_ID).first()

        val anna = chats.chat("c-anna")
        assertThat(anna.unreadMessageCount).isEqualTo(2)
        assertThat(anna.unsentMessageCount).isEqualTo(1)
        assertThat(anna.lastMessage).isNotNull().prop(Message::sent).isFalse()
        assertThat(anna.lastMessage?.getSendDateAsLong()).isEqualTo(4_000L)

        val hiking = chats.chat("hiking")
        assertThat(hiking.type).isEqualTo(ChatType.GROUP)
        assertThat(hiking.unreadMessageCount).isEqualTo(1)
        assertThat(hiking.unsentMessageCount).isEqualTo(0)
        assertThat(hiking.lastMessage?.id).isEqualTo("g3")
        // The preview names its sender through the one name path
        assertThat(hiking.lastMessageNames).isEqualTo(mapOf("ben" to UserIdentityName.Known("Ben")))

        val ben = chats.chat("c-ben")
        assertThat(ben.lastMessage).isNull()
        assertThat(ben.unreadMessageCount).isEqualTo(0)
    }

    @Test
    fun `unread badge counts chats, only of accepted friends and stored groups`() = runChatListTest {
        seedUsersAndGroup()
        insert(
            // anna: two unread messages, one chat
            testMessage("m1", senderId = "anna", chatId = "c-anna", sendDate = 1_000L, readByMe = false),
            testMessage("m2", senderId = "anna", chatId = "c-anna", sendDate = 2_000L, readByMe = false),
            // hiking: one unread group message
            testMessage("g1", senderId = "ben", chatId = "hiking", sendDate = 1_500L, readByMe = false),
            // not counted: pending request, chat that is not stored, group that is gone, SYSTEM line, read message
            testMessage("p1", senderId = "dave", chatId = "c-dave", sendDate = 3_000L, readByMe = false),
            testMessage("x1", senderId = "stranger", chatId = "c-stranger", sendDate = 3_100L, readByMe = false),
            testMessage("x2", senderId = "anna", chatId = "left-group", sendDate = 3_200L, readByMe = false),
            testMessage("s1", senderId = "ben", chatId = "c-ben", sendDate = 3_300L, readByMe = false, msgType = MessageType.SYSTEM),
            testMessage("r1", senderId = "ben", chatId = "c-ben", sendDate = 3_400L, readByMe = true),
        )

        assertThat(repository.getUnreadChatCountFlow().first()).isEqualTo(2)
    }

    @Test
    fun `pinned chats come first, newest pin on top`() = runChatListTest {
        seedUsersAndGroup()
        insert(testMessage("g1", senderId = "anna", chatId = "hiking", sendDate = 9_000L))
        settingsRepository.pinnedChats.value = listOf(
            PinnedChat(chatId = "c-ben", pinTimePoint = 200L),
            PinnedChat(chatId = "c-anna", pinTimePoint = 100L),
        )

        val chats = repository.getChatListFlow(OWN_ID).first()

        assertThat(chats.map { it.id }).containsExactly("c-ben", "c-anna", "hiking")
        assertThat(chats.chat("c-ben").pinned).isEqualTo(200L)
        assertThat(chats.chat("hiking").pinned).isEqualTo(0L)
    }

    @Test
    fun `setPinnedChat stores the pin and pushes the whole list to the server`() = runChatListTest {
        settingsRepository.pinnedChats.value = listOf(PinnedChat(chatId = "c-anna", pinTimePoint = 100L))

        repository.setPinnedChat(chatId = "hiking", pinned = true)

        assertThat(settingsRepository.pinnedChats.value.map { it.chatId }).containsExactly("hiking", "c-anna")
        assertThat(settingsPushes.single().pinnedChats?.map { it.chatId }).isEqualTo(listOf("hiking", "c-anna"))

        repository.setPinnedChat(chatId = "c-anna", pinned = false)

        assertThat(settingsRepository.pinnedChats.value.map { it.chatId }).containsExactly("hiking")
        assertThat(settingsPushes.last().pinnedChats?.map { it.chatId }).isEqualTo(listOf("hiking"))
    }

    @Test
    fun `pending friends lists requests in both directions`() = runChatListTest {
        seedUsersAndGroup()
        userDataSource.upsertUser(
            testUser("emil", name = "Emil", friendshipStatus = FriendshipStatus.PENDING, requesterId = OWN_ID).toEntity()
        )

        val pending = repository.getPendingFriends("").first()

        assertThat(pending.map { it.id to it.requesterId }).containsExactlyInAnyOrder("dave" to "dave", "emil" to OWN_ID)
    }
}
