package org.lerchenflo.schneaggchatv3mp.utilities.media

import androidx.compose.ui.graphics.ImageBitmap
import coil3.Image as CoilImage
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import org.lerchenflo.schneaggchatv3mp.utilities.format.getCurrentTimeMillisLong

/**
 * The picture files of the app (profile, group and message pictures), all in one app-private folder
 * and addressed by their file name. Every function that takes a stored picture also accepts an old
 * absolute path and uses only its file name: on iOS the app folder moves with app updates, so a
 * stored absolute path points to nothing afterwards. A picture that can change under the same file
 * name is stored with [versionedPictureName].
 */
interface PictureManager {

    /**
     * Save a base64 encoded picture under [filename].
     * Returns a platform-specific path/uri string on success.
     */
    suspend fun savePictureToStorage(base64Pic: String, filename: String): String

    /**
     * Save a decoded picture byte array under [filename].
     * Returns a platform-specific path/uri string on success.
     */
    suspend fun savePictureToStorage(data: ByteArray, filename: String): String

    /**
     * Load the picture bytes for [filename], or null if not found.
     */
    suspend fun loadPictureFromStorage(filename: String): ByteArray?

    /**
     * Delete picture with [filename]. Returns true if deleted.
     */
    suspend fun deletePicture(filename: String): Boolean

    /**
     * Deletes every picture this app stored (profile, group and message pictures), matched by
     * [org.lerchenflo.schneaggchatv3mp.STORED_PICTURE_FILE_ENDINGS] - the folder also holds other
     * app files. Used on logout. @return the number of deleted files
     */
    suspend fun deleteAllStoredPictures(): Int

    /** Where the stored picture [fileName] is on this device right now, "" for a blank name. */
    fun path(fileName: String): String

    /** Whether the stored picture [fileName] is on this device. False for a blank name. */
    fun checkImageExists(fileName: String): Boolean

    /**
     * Downscale an image to approximately the target size in bytes.
     * Uses iterative quality reduction to achieve target size. An image that is small enough
     * already comes back unchanged only when it is upright and [isUploadableImage] (JPEG, PNG, GIF);
     * HEIC, WebP and rotated images are always re-encoded.
     * @param imageBytes Original image bytes
     * @param targetSizeBytes Target maximum size (default ~500KB)
     * @return Downscaled image bytes as JPEG
     */
    suspend fun downscaleImage(imageBytes: ByteArray, targetSizeBytes: Int = 500_000): ByteArray

    /**
     * The picked image behind [uri] exactly as it is stored, metadata included, without the
     * re-encode of the picker's `loadBytes()`: a gallery `content://` uri on Android, the
     * `file:` uri of a camera photo or of the iOS / Desktop picker. Null if it can't be read.
     */
    suspend fun readPickedImage(uri: String): ByteArray?

    /**
     * Re-encodes [imageBytes] as a JPEG of at most [maxBytes] (lower quality first, then smaller),
     * keeping its metadata: EXIF incl. GPS and the orientation tag, so the pixels are not turned.
     * Desktop can't keep metadata and falls back to [downscaleImage]. Throws when it can't decode.
     */
    suspend fun encodeJpegKeepingMetadata(imageBytes: ByteArray, maxBytes: Int): ByteArray

    /**
     * Saves the stored picture [storedPicture] to the device's external storage / photo gallery.
     * @return The path or URI string where the file was saved.
     */
    suspend fun downloadImage(
        storedPicture: String,
        fileName: String
    ): String

    /**
     * Copies the picture file at [filePath] into the device's gallery as it is: full quality, all
     * metadata. Android: album Pictures/Schneaggchat, iOS: Photos (add-only permission, asked on
     * the first save), desktop: ~/Pictures/Schneaggchat. [baseName] gets the extension of the
     * file's real format ([ImageFileFormat]). [filePath] is a real path, for a stored picture the one
     * from [path]: camera photos that are not in the app's storage are saved this way too.
     * @return where the copy landed, "" when it failed or the permission was denied
     */
    suspend fun saveToGallery(filePath: String, baseName: String): String

    /**
     * Encode a Compose [ImageBitmap] to PNG bytes.
     */
    suspend fun encodeImageBitmap(bitmap: ImageBitmap): ByteArray

    /** A picture Coil loaded, as a Compose [ImageBitmap] for code that draws it itself (the 360° photo view). */
    fun toImageBitmap(image: CoilImage): ImageBitmap
}

/** The server's cap for a message image (413 above 6 MiB), a bit lower for the multipart overhead. */
const val MAX_FULL_QUALITY_IMAGE_BYTES = 6_000_000

/** JPEG qualities (percent) a full-quality image is tried with before it gets smaller. */
internal val FULL_QUALITY_JPEG_QUALITIES = listOf(90, 80, 70)

/** Per step the long side shrinks by this factor, at most [FULL_QUALITY_SCALE_STEPS] times. */
internal const val FULL_QUALITY_SCALE_FACTOR = 0.8
internal const val FULL_QUALITY_SCALE_STEPS = 8

/**
 * A picked image as it is sent with full quality: [original] untouched when the server takes it
 * as it is (JPEG, PNG or GIF of at most [maxBytes]), else re-encoded with its metadata kept.
 */
suspend fun PictureManager.fullQualityImage(original: ByteArray, maxBytes: Int = MAX_FULL_QUALITY_IMAGE_BYTES): ByteArray =
    if (isUploadableImage(original) && original.size <= maxBytes) original
    else encodeJpegKeepingMetadata(original, maxBytes)

private const val PICTURE_VERSION_SEPARATOR = '#'

/**
 * The value to store for a picture just saved as [fileName] that can change later (profile and group
 * pictures): the file name plus the time it was saved. The file itself is overwritten, so storage
 * does not grow, but the new stored value makes every screen showing the picture load it again.
 */
fun versionedPictureName(fileName: String): String =
    "$fileName$PICTURE_VERSION_SEPARATOR${getCurrentTimeMillisLong()}"

/**
 * The file name in [stored], which is the file name itself, one from [versionedPictureName] or an
 * old absolute path.
 */
internal fun storedFileName(stored: String): String =
    stored.substringAfterLast('/').substringAfterLast('\\').substringBefore(PICTURE_VERSION_SEPARATOR)

/**
 * Writes [data] to [fileName] in [directory], replacing an older file. It is written next to it first
 * and then renamed, so an app killed in the middle never leaves a half-written file under the real
 * name. The temporary name keeps the file ending, so a logout deletes a leftover too.
 */
internal fun writeWholeFile(directory: String, fileName: String, data: ByteArray) {
    val directoryPath = Path(directory)
    SystemFileSystem.createDirectories(directoryPath)
    val unfinished = Path(directoryPath, "unfinished_$fileName")
    try {
        SystemFileSystem.sink(unfinished).buffered().use { it.write(data) }
        SystemFileSystem.atomicMove(unfinished, Path(directoryPath, fileName))
    } finally {
        SystemFileSystem.delete(unfinished, mustExist = false)
    }
}
