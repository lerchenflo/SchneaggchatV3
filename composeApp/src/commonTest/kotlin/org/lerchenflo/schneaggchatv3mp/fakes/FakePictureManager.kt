package org.lerchenflo.schneaggchatv3mp.fakes

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontFamily
import coil3.Image as CoilImage
import org.lerchenflo.schneaggchatv3mp.utilities.media.GallerySave
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import org.lerchenflo.schneaggchatv3mp.utilities.media.storedFileName

/**
 * In-memory [PictureManager]: "files" live in [storedPictures], paths are `pictures/<name>`.
 * [downscaleImage] returns [downscaledImage] when set, otherwise the input unchanged.
 */
class FakePictureManager : PictureManager {

    val storedPictures = mutableMapOf<String, ByteArray>()

    var downscaledImage: ByteArray? = null

    val downscaleRequests = CallLog<ByteArray>()
    val downloadedImages = CallLog<Pair<String, String>>()
    val galleryCopies = CallLog<Pair<String, String>>()

    override suspend fun savePictureToStorage(base64Pic: String, filename: String): String =
        savePictureToStorage(base64Pic.encodeToByteArray(), filename)

    override suspend fun savePictureToStorage(data: ByteArray, filename: String): String {
        storedPictures[filename] = data
        return path(filename)
    }

    override suspend fun loadPictureFromStorage(filename: String): ByteArray? = storedPictures[filename]

    override suspend fun deletePicture(filename: String): Boolean = storedPictures.remove(filename) != null

    override suspend fun deleteAllStoredPictures(): Int = storedPictures.size.also { storedPictures.clear() }

    override suspend fun storedPictureNames(): List<String> = storedPictures.keys.toList()

    override fun path(fileName: String): String {
        val name = storedFileName(fileName)
        return if (name.isBlank()) "" else "pictures/$name"
    }

    override fun checkImageExists(fileName: String): Boolean = storedFileName(fileName) in storedPictures

    override suspend fun downscaleImage(imageBytes: ByteArray, targetSizeBytes: Int): ByteArray {
        downscaleRequests.record(imageBytes)
        return downscaledImage ?: imageBytes
    }

    /** Picked images by uri; a uri missing here reads as null. */
    val pickedImages = mutableMapOf<String, ByteArray>()
    override suspend fun readPickedImage(uri: String): ByteArray? = pickedImages[uri]

    val reencodeRequests = CallLog<ByteArray>()
    override suspend fun encodeJpegKeepingMetadata(imageBytes: ByteArray, maxBytes: Int): ByteArray {
        reencodeRequests.record(imageBytes)
        return imageBytes
    }

    override suspend fun downloadImage(filePath: String, fileName: String): GallerySave {
        downloadedImages.record(filePath to fileName)
        return GallerySave.SAVED
    }

    override suspend fun saveToGallery(filePath: String, baseName: String): GallerySave {
        galleryCopies.record(filePath to baseName)
        return GallerySave.SAVED
    }

    override suspend fun repaintJpeg(
        imageBytes: ByteArray,
        paint: (picture: ImageBitmap, fonts: FontFamily.Resolver) -> Unit,
    ): ByteArray = imageBytes

    override suspend fun encodeImageBitmap(bitmap: ImageBitmap): ByteArray = ByteArray(0)

    override fun toImageBitmap(image: CoilImage): ImageBitmap = ImageBitmap(image.width, image.height)
}
