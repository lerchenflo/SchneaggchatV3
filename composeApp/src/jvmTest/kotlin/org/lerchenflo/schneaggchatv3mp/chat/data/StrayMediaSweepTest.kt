package org.lerchenflo.schneaggchatv3mp.chat.data

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.lerchenflo.schneaggchatv3mp.PICTURE_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.USERPROFILEPICTURE_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.VOICEMSG_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.ChatHistoryEdgeEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.MessageEntity
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.datasource.database.MESSAGE_SYNC_CURSOR
import org.lerchenflo.schneaggchatv3mp.datasource.database.SyncCursorEntity
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.MessageResponse
import org.lerchenflo.schneaggchatv3mp.testutil.CHAT_ID
import org.lerchenflo.schneaggchatv3mp.testutil.FRIEND_ID
import org.lerchenflo.schneaggchatv3mp.testutil.OWN_USER_ID
import org.lerchenflo.schneaggchatv3mp.testutil.SendPathFixture
import org.lerchenflo.schneaggchatv3mp.testutil.loginTestUser
import org.lerchenflo.schneaggchatv3mp.testutil.resetGlobalState
import org.lerchenflo.schneaggchatv3mp.utilities.media.DesktopPictureManager
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

// Server message ids are 24 hex digits (MongoDB ObjectIds)
private const val PICTURE_ID = "65a1b2c3d4e5f60718293a40"
private const val DELETED_PICTURE_ID = "65a1b2c3d4e5f60718293a41"
private const val GONE_PICTURE_ID = "65a1b2c3d4e5f60718293a42"
private const val VOICE_ID = "65a1b2c3d4e5f60718293a43"
private const val GONE_VOICE_ID = "65a1b2c3d4e5f60718293a44"

/**
 * The sweep of stray files: only picture and voice files no message on the device uses go, and only
 * once every chat's history is loaded. Voice files are real files in a temporary folder.
 */
class StrayMediaSweepTest {

    private lateinit var fixture: SendPathFixture

    @BeforeTest
    fun setUp() {
        resetGlobalState()
        loginTestUser(OWN_USER_ID)
    }

    private fun runSweepTest(testBody: suspend TestScope.() -> Unit) = runTest(StandardTestDispatcher()) {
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

    private suspend fun storeFile(name: String) = fixture.pictureManager.savePictureToStorage(byteArrayOf(1), name)

    @Test
    fun `the sweep deletes only files no message uses`() = runSweepTest {
        fixture.messageHandler.applySocket(friendMedia(PICTURE_ID, MessageType.IMAGE), OWN_USER_ID)
        fixture.messageHandler.applySocket(friendMedia(VOICE_ID, MessageType.AUDIO), OWN_USER_ID)
        fixture.messageHandler.applySocket(friendMedia(DELETED_PICTURE_ID, MessageType.IMAGE, deleted = true), OWN_USER_ID)
        val unsentPK = fixture.database.messageDao().insertMessageEntity(
            MessageEntity(msgType = MessageType.IMAGE, senderId = OWN_USER_ID, chatId = CHAT_ID, myMessage = true, readByMe = true),
        )
        val keptPictures = setOf(
            PICTURE_ID + PICTURE_FILE_NAME,
            "unsent_$unsentPK$PICTURE_FILE_NAME",
            FRIEND_ID + USERPROFILEPICTURE_FILE_NAME,
        )
        keptPictures.forEach { storeFile(it) }
        storeFile(DELETED_PICTURE_ID + PICTURE_FILE_NAME)
        storeFile(GONE_PICTURE_ID + PICTURE_FILE_NAME)
        storeFile("unsent_999$PICTURE_FILE_NAME")
        storeFile("unfinished_$PICTURE_ID$PICTURE_FILE_NAME")
        val recording = "1734800000000$VOICEMSG_FILE_NAME"
        fixture.voiceFiles.save(VOICE_ID + VOICEMSG_FILE_NAME, byteArrayOf(1))
        fixture.voiceFiles.save(recording, byteArrayOf(1))
        fixture.voiceFiles.save(GONE_VOICE_ID + VOICEMSG_FILE_NAME, byteArrayOf(1))
        File(fixture.voiceFiles.directory, "unfinished_$GONE_VOICE_ID$VOICEMSG_FILE_NAME").writeBytes(byteArrayOf(1))

        val deleted = fixture.messageHandler.deleteStrayMediaFiles()

        assertThat(fixture.pictureManager.storedPictures.keys.toSet()).isEqualTo(keptPictures)
        assertThat(fixture.voiceFiles.fileNames().toSet()).isEqualTo(setOf(VOICE_ID + VOICEMSG_FILE_NAME, recording))
        assertThat(deleted).isEqualTo(6)
    }

    @Test
    fun `stray files stay until every chat's history is loaded`() = runSweepTest {
        val stray = GONE_PICTURE_ID + PICTURE_FILE_NAME
        storeFile(stray)

        // Before the first message load (new or wiped database) nothing counts as loaded
        fixture.repository.loadFullHistory { false }
        assertThat(stray in fixture.pictureManager.storedPictures).isTrue()

        // A chat without an edge counts as not loaded
        fixture.database.syncCursorDao().upsertSyncCursor(SyncCursorEntity(MESSAGE_SYNC_CURSOR, 42L))
        fixture.repository.loadFullHistory { false }
        assertThat(stray in fixture.pictureManager.storedPictures).isTrue()

        fixture.database.messageDao().upsertHistoryEdges(listOf(ChatHistoryEdgeEntity(CHAT_ID, edge = 43L, complete = false)))
        fixture.repository.loadFullHistory { false }
        assertThat(stray in fixture.pictureManager.storedPictures).isTrue()

        fixture.database.messageDao().upsertHistoryEdges(listOf(ChatHistoryEdgeEntity(CHAT_ID, edge = 43L, complete = true)))
        fixture.repository.loadFullHistory { false }
        assertThat(stray in fixture.pictureManager.storedPictures).isFalse()
    }

    @Test
    fun `the desktop picture folder lists stored pictures and leftovers, no other app files`() = runSweepTest {
        val folder = Files.createTempDirectory("sweep-pictures").toFile()
        try {
            val pictures = setOf("a$PICTURE_FILE_NAME", "unfinished_b$PICTURE_FILE_NAME", "u$USERPROFILEPICTURE_FILE_NAME")
            (pictures + "settings.json").forEach { File(folder, it).writeBytes(byteArrayOf(1)) }

            assertThat(DesktopPictureManager(folder).storedPictureNames().toSet()).isEqualTo(pictures)
        } finally {
            folder.deleteRecursively()
        }
    }
}
