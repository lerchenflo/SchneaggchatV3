package org.lerchenflo.schneaggchatv3mp.utilities.media

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.request.SuccessResult
import coil3.toBitmap
import kotlinx.coroutines.runBlocking
import org.lerchenflo.schneaggchatv3mp.USERPROFILEPICTURE_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.storedPictureRequest
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopPictureStorageTest : PictureStorageTest() {

    private val folder: File = Files.createTempDirectory("picture-storage-test").toFile()
    override val pictureManager = DesktopPictureManager(folder)

    @AfterTest
    fun deleteFolder() {
        folder.deleteRecursively()
    }

    private val picture = "test-user$USERPROFILEPICTURE_FILE_NAME"

    @Test
    fun onlyTheFinishedFileIsLeftAndAHalfWrittenOneDoesNotCount() = runBlocking {
        File(folder, "unfinished_$picture").writeBytes(byteArrayOf(1))
        assertFalse(pictureManager.checkImageExists(picture))

        pictureManager.savePictureToStorage(byteArrayOf(1, 2, 3), picture)
        assertEquals(listOf(picture), folder.list()?.toList())
    }

    @Test
    fun logoutKeepsOtherAppFiles() = runBlocking {
        val database = File(folder, "database.db").apply { writeBytes(byteArrayOf(1)) }
        pictureManager.savePictureToStorage(byteArrayOf(1), picture)
        File(folder, "unfinished_$picture").writeBytes(byteArrayOf(1))

        pictureManager.deleteAllStoredPictures()
        assertEquals(listOf(database.name), folder.list()?.toList())
    }

    /** The way every screen loads a profile picture, with one image loader like in the running app. */
    @Test
    fun changedProfilePictureIsReadAgainWithoutARestart() = runBlocking {
        val imageLoader = ImageLoader.Builder(PlatformContext.INSTANCE).build()
        suspend fun shownColor(stored: String): Int {
            val result = imageLoader.execute(storedPictureRequest(PlatformContext.INSTANCE, pictureManager, stored))
            assertTrue(result is SuccessResult, "Picture did not load: $result")
            return result.image.toBitmap().getColor(5, 5)
        }

        pictureManager.savePictureToStorage(png(Color.RED), picture)
        assertEquals(Color.RED.rgb, shownColor("$picture#1"))

        pictureManager.savePictureToStorage(png(Color.BLUE), picture)
        assertEquals(Color.RED.rgb, shownColor("$picture#1"), "The cache is not in use, the test proves nothing")
        assertEquals(Color.BLUE.rgb, shownColor("$picture#2"))
    }

    private fun png(color: Color): ByteArray {
        val image = BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB)
        image.createGraphics().apply { this.color = color; fillRect(0, 0, 10, 10); dispose() }
        return ByteArrayOutputStream().also { ImageIO.write(image, "png", it) }.toByteArray()
    }
}
