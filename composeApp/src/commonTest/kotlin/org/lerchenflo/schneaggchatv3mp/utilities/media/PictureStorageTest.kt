package org.lerchenflo.schneaggchatv3mp.utilities.media

import kotlinx.coroutines.test.runTest
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import org.lerchenflo.schneaggchatv3mp.PICTURE_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.USERPROFILEPICTURE_FILE_NAME
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Saves and loads real picture files through a platform's [PictureManager]. Each platform runs the
 * same tests with its own one (Desktop: jvmTest, iOS: iosTest).
 */
abstract class PictureStorageTest {

    protected abstract val pictureManager: PictureManager

    private val messagePicture = "test-message$PICTURE_FILE_NAME"
    private val profilePicture = "test-user$USERPROFILEPICTURE_FILE_NAME"

    /** Every byte value, so a text or encoding mix-up would show. */
    private val bytes = ByteArray(100_000) { it.toByte() }
    private val otherBytes = ByteArray(50) { (it * 3).toByte() }

    @AfterTest
    fun deleteTestPictures() = runTest {
        pictureManager.deletePicture(messagePicture)
        pictureManager.deletePicture(profilePicture)
    }

    private fun readFile(path: String): ByteArray =
        SystemFileSystem.source(Path(path)).buffered().use { it.readByteArray() }

    @Test
    fun savedPictureLoadsUnchanged() = runTest {
        pictureManager.savePictureToStorage(bytes, messagePicture)

        assertTrue(pictureManager.checkImageExists(messagePicture))
        assertContentEquals(bytes, pictureManager.loadPictureFromStorage(messagePicture))
        assertContentEquals(bytes, readFile(pictureManager.path(messagePicture)))
    }

    @Test
    fun oldAbsolutePathFindsThePictureInTodaysFolder() = runTest {
        pictureManager.savePictureToStorage(bytes, messagePicture)

        val pathBeforeAnUpdate = "/var/mobile/Containers/Data/Application/OLD-ID/Documents/$messagePicture"
        val windowsPath = "C:\\Users\\me\\AppData\\Roaming\\Schneaggchat\\$messagePicture"

        assertTrue(pictureManager.checkImageExists(pathBeforeAnUpdate))
        assertContentEquals(bytes, readFile(pictureManager.path(pathBeforeAnUpdate)))
        assertEquals(pictureManager.path(messagePicture), pictureManager.path(windowsPath))
    }

    @Test
    fun changedPictureReplacesTheFileUnderTheSameName() = runTest {
        pictureManager.savePictureToStorage(bytes, profilePicture)
        pictureManager.savePictureToStorage(otherBytes, profilePicture)

        val stored = versionedPictureName(profilePicture)
        assertNotEquals(profilePicture, stored)
        assertTrue(pictureManager.checkImageExists(stored))
        assertEquals(pictureManager.path(profilePicture), pictureManager.path(stored))
        assertContentEquals(otherBytes, readFile(pictureManager.path(stored)))
    }

    @Test
    fun missingPictureIsReportedAsMissing() = runTest {
        assertFalse(pictureManager.checkImageExists(messagePicture))
        assertNull(pictureManager.loadPictureFromStorage(messagePicture))
        assertFalse(pictureManager.checkImageExists(""))
        assertEquals("", pictureManager.path(""))
    }

    @Test
    fun deletedPictureIsGone() = runTest {
        pictureManager.savePictureToStorage(bytes, messagePicture)

        assertTrue(pictureManager.deletePicture(messagePicture))
        assertFalse(pictureManager.checkImageExists(messagePicture))
    }

    @Test
    fun logoutDeletesEveryPicture() = runTest {
        pictureManager.savePictureToStorage(bytes, messagePicture)
        pictureManager.savePictureToStorage(bytes, profilePicture)

        assertTrue(pictureManager.deleteAllStoredPictures() >= 2)
        assertFalse(pictureManager.checkImageExists(messagePicture))
        assertFalse(pictureManager.checkImageExists(profilePicture))
    }
}
