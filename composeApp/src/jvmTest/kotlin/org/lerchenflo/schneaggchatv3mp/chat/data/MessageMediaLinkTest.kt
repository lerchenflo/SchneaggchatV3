package org.lerchenflo.schneaggchatv3mp.chat.data

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.lerchenflo.schneaggchatv3mp.PICTURE_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.VOICEMSG_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.chat.data.local.RoomMessageDataSource
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.MessageResponse
import org.lerchenflo.schneaggchatv3mp.testutil.CHAT_ID
import org.lerchenflo.schneaggchatv3mp.testutil.FRIEND_ID
import org.lerchenflo.schneaggchatv3mp.testutil.OWN_USER_ID
import org.lerchenflo.schneaggchatv3mp.testutil.SendPathFixture
import org.lerchenflo.schneaggchatv3mp.testutil.loginTestUser
import org.lerchenflo.schneaggchatv3mp.testutil.resetGlobalState
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * A picture or voice file still on the device under its message's id is linked to the message
 * instead of downloaded again: after an older app update wiped the database, or for media the
 * server deleted already. The messages are years old, so nothing downloads by itself here.
 */
class MessageMediaLinkTest {

    private lateinit var fixture: SendPathFixture

    @BeforeTest
    fun setUp() {
        resetGlobalState()
        loginTestUser(OWN_USER_ID)
    }

    private fun runLinkTest(testBody: suspend TestScope.() -> Unit) = runTest(StandardTestDispatcher()) {
        fixture = SendPathFixture(this)
        testBody()
    }

    @AfterTest
    fun tearDown() {
        try {
            assertThat(fixture.server.unexpectedRequests.size).isEqualTo(0)
        } finally {
            fixture.close()
            resetGlobalState()
        }
    }

    private fun friendMedia(id: String, type: MessageType, deleted: Boolean = false) = MessageResponse(
        messageId = id,
        senderId = FRIEND_ID,
        chatId = CHAT_ID,
        msgType = type,
        content = "",
        pollResponse = null,
        answerId = null,
        sendDate = 1_700_000_000_000L,
        lastChanged = 1_700_000_000_000L,
        deleted = deleted,
        readers = emptyList(),
        version = 50,
    )

    private suspend fun stored(id: String): Message = fixture.storedMessages().single { it.id == id }

    @Test
    fun `an arriving picture message gets the picture that is already on the device`() = runLinkTest {
        fixture.pictureManager.savePictureToStorage(byteArrayOf(1, 2, 3), "srv-50$PICTURE_FILE_NAME")

        fixture.messageHandler.applySocket(friendMedia("srv-50", MessageType.IMAGE), OWN_USER_ID)

        assertThat(stored("srv-50").mediaPath).isEqualTo("srv-50$PICTURE_FILE_NAME")
    }

    @Test
    fun `an arriving voice message gets the voice file that is already on the device`() = runLinkTest {
        fixture.voiceFiles.save("srv-50$VOICEMSG_FILE_NAME", byteArrayOf(1, 2, 3))

        fixture.messageHandler.applySocket(friendMedia("srv-50", MessageType.AUDIO), OWN_USER_ID)

        assertThat(stored("srv-50").mediaPath).isEqualTo("srv-50$VOICEMSG_FILE_NAME")
    }

    @Test
    fun `a picture that is not on the device stays unlinked`() = runLinkTest {
        fixture.messageHandler.applySocket(friendMedia("srv-50", MessageType.IMAGE), OWN_USER_ID)

        assertThat(stored("srv-50").mediaPath).isNull()
    }

    @Test
    fun `a deleted message is not linked to its old file`() = runLinkTest {
        fixture.pictureManager.savePictureToStorage(byteArrayOf(1, 2, 3), "srv-50$PICTURE_FILE_NAME")

        fixture.messageHandler.applySocket(friendMedia("srv-50", MessageType.IMAGE, deleted = true), OWN_USER_ID)

        assertThat(stored("srv-50").mediaPath).isNull()
    }

    @Test
    fun `the missing-media check links files that are on the device, also when the server deleted them`() = runLinkTest {
        // Rows stored without their files, as after a database wipe; the server deleted the picture
        fixture.messageHandler.applySocket(friendMedia("srv-50", MessageType.IMAGE), OWN_USER_ID)
        fixture.messageHandler.applySocket(friendMedia("srv-51", MessageType.AUDIO), OWN_USER_ID)
        RoomMessageDataSource(fixture.database).markMediaExpired("srv-50")
        fixture.pictureManager.savePictureToStorage(byteArrayOf(1, 2, 3), "srv-50$PICTURE_FILE_NAME")
        fixture.voiceFiles.save("srv-51$VOICEMSG_FILE_NAME", byteArrayOf(4, 5, 6))

        fixture.repository.fetchMissingMessageMedia()

        assertThat(stored("srv-50").mediaPath).isEqualTo("srv-50$PICTURE_FILE_NAME")
        assertThat(stored("srv-51").mediaPath).isEqualTo("srv-51$VOICEMSG_FILE_NAME")
    }
}
