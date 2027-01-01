package org.lerchenflo.schneaggchatv3mp.testutil

import io.github.lerchenflo.voicemessages.VoiceMessageFiles
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.chat.data.ChatHistoryLoader
import org.lerchenflo.schneaggchatv3mp.chat.data.MessageContentCodec
import org.lerchenflo.schneaggchatv3mp.chat.data.MessageHandler
import org.lerchenflo.schneaggchatv3mp.chat.data.OfflineFirstMessageRepository
import org.lerchenflo.schneaggchatv3mp.chat.data.PlainMessageContentCodec
import org.lerchenflo.schneaggchatv3mp.chat.data.ReceivedImageGallerySaver
import org.lerchenflo.schneaggchatv3mp.chat.data.local.RoomChatDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.RoomMessageDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.KtorMessageRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.MessageRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageContent
import org.lerchenflo.schneaggchatv3mp.datasource.database.AppDatabase
import org.lerchenflo.schneaggchatv3mp.datasource.network.createHttpClient
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.MediaDownloadThrottle
import org.lerchenflo.schneaggchatv3mp.fakes.FakeAppVersion
import org.lerchenflo.schneaggchatv3mp.fakes.FakeChatRepository
import org.lerchenflo.schneaggchatv3mp.fakes.FakeLogger
import org.lerchenflo.schneaggchatv3mp.fakes.FakeErrorChannel
import org.lerchenflo.schneaggchatv3mp.fakes.FakePictureManager
import org.lerchenflo.schneaggchatv3mp.fakes.FakeSettingsRepository
import org.lerchenflo.schneaggchatv3mp.offlinequeue.data.RoomOfflineQueue
import java.io.File
import java.nio.file.Files

/** The logged-in user of the send-path tests. */
const val OWN_USER_ID = "me"

/** The chat partner the send-path tests write to. */
const val FRIEND_ID = "friend"

/** The DIRECT chat of [OWN_USER_ID] with [FRIEND_ID], stored by [SendPathFixture]. */
const val CHAT_ID = "chat-friend"

/**
 * Builds the object under test for the message send-path tests and everything
 * around it:
 * - a real in-memory [AppDatabase] with a real [RoomMessageDataSource];
 * - a real [KtorMessageRemoteDataSource] ([createTestMessageRemoteDataSource]) on a Ktor client
 *   built by the app's own `createHttpClient()` (JSON set up like in the app), whose engine is
 *   [FakeMessageServer]'s `MockEngine`;
 * - a [FakeLogger];
 * - a [FakePictureManager] and voice files in a temporary folder, for the media files of messages;
 * - [unusedDependency] stubs for every constructor parameter the send path never touches.
 *
 * The object under test is the [OfflineFirstMessageRepository] ([repository]); Phase 5b moved
 * `sendMessage`, `sendOfflineMessages` and `messageIdSync` (now `syncMessages`) there from
 * `AppRepository`. Its `externalScope` is `testScope.backgroundScope` and its `ioDispatcher` runs
 * on `testScope.testScheduler`, so build the fixture inside `runTest`.
 *
 * Call [close] in `@AfterTest`.
 */
class SendPathFixture(
    testScope: TestScope,
    val ownUserId: String = OWN_USER_ID,
    codec: MessageContentCodec = PlainMessageContentCodec(),
) {

    val server = FakeMessageServer(ownUserId)

    val database: AppDatabase = createInMemoryAppDatabase()

    val logger = FakeLogger()

    private val httpClient = createHttpClient(server.engine)

    private val messageLocalDataSource = RoomMessageDataSource(database)

    val chatLocalDataSource = RoomChatDataSource(database)

    /** Records the chat syncs a message of an unknown chat asks for. */
    val chatRepository = FakeChatRepository()

    val messageRemoteDataSource: MessageRemoteDataSource = createTestMessageRemoteDataSource(httpClient, logger)

    /** Picture files of messages, in memory. */
    val pictureManager = FakePictureManager()

    /** Voice files of messages, real files in a temporary folder that [close] deletes. */
    /** Mobile data by default: media older than 7 days does not download by itself. */
    val appVersion = FakeAppVersion(onWifi = false)

    val voiceFiles = VoiceMessageFiles(directory = Files.createTempDirectory("send-path-voice").toString())

    /** The one door for message data, on the same local data source as [repository]. */
    val messageHandler = MessageHandler(
        messageLocalDataSource = messageLocalDataSource,
        chatLocalDataSource = chatLocalDataSource,
        codec = codec,
        pictureManager = pictureManager,
        voiceFiles = voiceFiles,
        chatRepository = lazy { chatRepository },
    )

    val repository: OfflineFirstMessageRepository = OfflineFirstMessageRepository(
        database = database,
        messageLocalDataSource = messageLocalDataSource,
        messageRemoteDataSource = messageRemoteDataSource,
        pictureManager = pictureManager,
        voiceFiles = voiceFiles,
        loggingRepository = logger,
        externalScope = testScope.backgroundScope,
        mediaDownloadThrottle = MediaDownloadThrottle(),
        receivedImageGallerySaver = ReceivedImageGallerySaver(
            pictureManager = unusedDependency(),
            settingsRepository = FakeSettingsRepository(),
            appVersion = FakeAppVersion(),
            logger = logger,
            errorChannel = FakeErrorChannel(),
        ),
        messageHandler = messageHandler,
        chatHistoryLoader = ChatHistoryLoader(messageLocalDataSource, messageRemoteDataSource, messageHandler),
        // The repository is the queue's only sender here, as in the app (edits go through the queue)
        offlineQueue = RoomOfflineQueue(database = database, senders = lazy { listOf(repository) }, logger = logger),
        appVersion = appVersion,
        ioDispatcher = StandardTestDispatcher(testScope.testScheduler),
    )

    init {
        // Messages of an unknown chat are dropped, so the friend's chat is stored up front
        runBlocking { chatLocalDataSource.upsertChat(testDirectChat(CHAT_ID, ownId = ownUserId, partnerUserId = FRIEND_ID)) }
    }

    // The three entry points under test, called exactly like the app calls them (ChatViewModel,
    // GlobalViewModel, dataSync). Kept here so a moved signature or a moved MessageContent
    // only changes this file.

    /** A new text message, as `ChatViewModel` sends it. */
    suspend fun sendText(
        text: String,
        chatId: String = CHAT_ID,
        answerId: String? = null,
    ) = repository.sendMessage(
        ownId = ownUserId,
        messageId = null,
        chatId = chatId,
        content = MessageContent.TextContent(text),
        answerid = answerId,
    )

    /** Drains the offline queue, as `GlobalViewModel` does on resume / reconnect. */
    suspend fun sendOfflineMessages(onError: suspend (DataError) -> Unit = {}) =
        repository.sendOfflineMessages(ownUserId, onError = onError)

    /** One message sync; needs a logged-in `SessionCache` ([loginTestUser]). */
    suspend fun syncMessages() = repository.syncMessages()

    /** Every row of the local messages table, oldest local row first. */
    suspend fun storedMessages(): List<Message> =
        messageLocalDataSource.getAllMessages().first().sortedBy { it.localPK }

    fun close() {
        httpClient.close()
        database.close()
        File(voiceFiles.directory).deleteRecursively()
    }
}
