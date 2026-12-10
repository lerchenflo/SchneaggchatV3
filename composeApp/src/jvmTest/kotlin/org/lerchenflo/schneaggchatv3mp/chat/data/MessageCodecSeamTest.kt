package org.lerchenflo.schneaggchatv3mp.chat.data

import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.prop
import assertk.assertions.single
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.lerchenflo.schneaggchatv3mp.chat.data.local.RoomMessageDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.EditMessageRequest
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.MessageRequest
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.MessageResponse
import org.lerchenflo.schneaggchatv3mp.testutil.CHAT_ID
import org.lerchenflo.schneaggchatv3mp.testutil.FRIEND_ID
import org.lerchenflo.schneaggchatv3mp.testutil.OWN_USER_ID
import org.lerchenflo.schneaggchatv3mp.testutil.SendPathFixture
import org.lerchenflo.schneaggchatv3mp.testutil.loginTestUser
import org.lerchenflo.schneaggchatv3mp.testutil.resetGlobalState
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.DecodedNotification
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * The encryption seam (E2E plan 1b.11): every text that comes in passes
 * [MessageContentCodec.decode] or [MessageContentCodec.decodePush], every text that leaves passes
 * [MessageContentCodec.encode], all inside [MessageHandler]. A marking codec wraps the text, so a
 * path that skips the seam shows up as plain text. Stage 3 swaps in the encrypting codec and
 * relies on this.
 */
class MessageCodecSeamTest {

    private class MarkingCodec : MessageContentCodec {
        override suspend fun decode(response: MessageResponse, stored: Message?) = "dec(${response.content})"
        override suspend fun decodePush(push: DecodedNotification.Message) = "dec(${push.content})"
        override suspend fun encode(text: String, chatId: String) = "enc($text)"
    }

    private lateinit var fixture: SendPathFixture

    @BeforeTest
    fun setUp() {
        resetGlobalState()
        loginTestUser(OWN_USER_ID)
    }

    private fun runSeamTest(testBody: suspend TestScope.() -> Unit) = runTest(StandardTestDispatcher()) {
        fixture = SendPathFixture(this, codec = MarkingCodec())
        testBody()
    }

    @AfterTest
    fun tearDown() {
        try {
            assertThat(fixture.server.unexpectedRequests).isEmpty()
        } finally {
            fixture.close()
            resetGlobalState()
        }
    }

    private fun friendMessage(id: String, content: String, version: Long) = MessageResponse(
        messageId = id,
        senderId = FRIEND_ID,
        chatId = CHAT_ID,
        msgType = MessageType.TEXT,
        content = content,
        pollResponse = null,
        answerId = null,
        sendDate = 1_700_000_000_000L + version,
        lastChanged = 1_700_000_000_000L + version,
        deleted = false,
        readers = emptyList(),
        version = version,
    )

    private suspend fun storedContent(id: String): String =
        fixture.storedMessages().single { it.id == id }.content

    @Test
    fun `a synced message is stored decoded`() = runSeamTest {
        fixture.server.enqueueSyncPage(listOf(friendMessage("srv-50", "hello", version = 50)))

        fixture.syncMessages()

        assertThat(storedContent("srv-50")).isEqualTo("dec(hello)")
    }

    @Test
    fun `a socket message is stored decoded`() = runSeamTest {
        fixture.messageHandler.applySocket(friendMessage("srv-50", "hello", version = 50), OWN_USER_ID)

        assertThat(storedContent("srv-50")).isEqualTo("dec(hello)")
    }

    @Test
    fun `a write answer (edit, reaction, poll) is stored decoded`() = runSeamTest {
        fixture.messageHandler.applySocket(friendMessage("srv-50", "hello", version = 50), OWN_USER_ID)

        fixture.messageHandler.applyWriteResponse(friendMessage("srv-50", "reacted", version = 51), OWN_USER_ID)

        assertThat(storedContent("srv-50")).isEqualTo("dec(reacted)")
    }

    @Test
    fun `a pushed text is stored decoded`() = runSeamTest {
        fixture.repository.applyPushMessage(
            DecodedNotification.Message(
                msgId = "srv-9",
                senderName = "Friend",
                messageType = MessageType.TEXT,
                chatId = CHAT_ID,
                chatType = ChatType.DIRECT,
                chatName = "",
                content = "Hi there",
                senderId = FRIEND_ID,
                reaction = false,
                sendDate = 1_700_000_000_123L,
                answerId = "",
            )
        )

        assertThat(storedContent("srv-9")).isEqualTo("dec(Hi there)")
    }

    @Test
    fun `a sent text leaves encoded and its answer is stored decoded`() = runSeamTest {
        fixture.sendText("hi")

        assertThat(fixture.server.textSendRequests).single().prop(MessageRequest::content).isEqualTo("enc(hi)")
        assertThat(storedContent("srv-1")).isEqualTo("dec(enc(hi))")
    }

    @Test
    fun `an edit leaves encoded and its answer is stored decoded`() = runSeamTest {
        fixture.sendText("hi")

        fixture.repository.editMessage(fixture.storedMessages().single(), "changed")

        assertThat(fixture.server.editRequests).single().prop(EditMessageRequest::newContent).isEqualTo("enc(changed)")
        assertThat(storedContent("srv-1")).isEqualTo("dec(enc(changed))")
    }

    @Test
    fun `a stuck edit is retried encoded`() = runSeamTest {
        fixture.sendText("hi")
        // An older app version marked a sent message unsent after a failed edit
        val sent = fixture.storedMessages().single()
        RoomMessageDataSource(fixture.database).upsertMessage(sent.copy(content = "changed", sent = false))

        fixture.sendOfflineMessages()

        assertThat(fixture.server.editRequests).single().prop(EditMessageRequest::newContent).isEqualTo("enc(changed)")
    }
}
