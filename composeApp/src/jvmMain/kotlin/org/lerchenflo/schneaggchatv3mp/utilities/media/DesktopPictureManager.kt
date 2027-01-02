package org.lerchenflo.schneaggchatv3mp.utilities.media

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.registerSkikoComposeImplementation
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.createFontFamilyResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.ByteString.Companion.decodeBase64
import coil3.Image as CoilImage
import coil3.toBitmap
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.lerchenflo.schneaggchatv3mp.STORED_PICTURE_FILE_ENDINGS
import org.lerchenflo.schneaggchatv3mp.utilities.device.desktopAppDataDir
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URI
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import javax.imageio.ImageWriter
import java.awt.Image as AwtImage

/** [folder] holds the stored pictures. Tests pass their own, so they never touch the app's real files. */
class DesktopPictureManager(private val folder: File = desktopAppDataDir()) : PictureManager {

    private fun getPath(filename: String): String = File(folder, filename).absolutePath

    private fun saveBytesToFile(data: ByteArray, filename: String): String {
        writeWholeFile(folder.absolutePath, filename, data)
        return path(filename)
    }

    override suspend fun savePictureToStorage(base64Pic: String, filename: String): String {
        // Remove data URL prefix if present :cite[7]
        val pureBase64 = base64Pic.substringAfterLast(",", base64Pic)
        val bytes = pureBase64.decodeBase64()?.toByteArray() ?: throw IllegalArgumentException("Invalid Base64 string")
        return saveBytesToFile(bytes, filename)
    }

    override suspend fun savePictureToStorage(data: ByteArray, filename: String): String {
        return saveBytesToFile(data, filename)
    }

    override suspend fun loadPictureFromStorage(filename: String): ByteArray? {
        val file = File(getPath(filename))
        if (!file.exists()) return null

        return try {
            file.readBytes()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    override suspend fun deletePicture(filename: String): Boolean {
        return File(getPath(filename)).delete()
    }

    override suspend fun deleteAllStoredPictures(): Int = withContext(Dispatchers.IO) {
        folder
            .listFiles { file -> file.isFile && STORED_PICTURE_FILE_ENDINGS.any { file.name.endsWith(it) } }
            .orEmpty()
            .count { it.delete() }
    }

    override suspend fun storedPictureNames(): List<String> =
        withContext(Dispatchers.IO) { listStoredPictureNames(folder.absolutePath) }

    override fun path(fileName: String): String {
        val name = storedFileName(fileName)
        return if (name.isBlank()) "" else getPath(name)
    }

    override fun checkImageExists(fileName: String): Boolean = File(path(fileName)).isFile

    // Decoding and re-encoding a big picture takes a while: never on the caller's (UI) thread
    override suspend fun downscaleImage(
        imageBytes: ByteArray,
        targetSizeBytes: Int
    ): ByteArray = withContext(Dispatchers.Default) { downscaleImageBlocking(imageBytes, targetSizeBytes) }

    private fun downscaleImageBlocking(imageBytes: ByteArray, targetSizeBytes: Int): ByteArray {
        val orientation = readJpegExifOrientation(imageBytes)

        // A rotated image has to be re-encoded even when it is small enough already: the
        // orientation is only an EXIF tag, and every later step (upload, server PNG conversion)
        // drops it, leaving the picture sideways. Other formats than JPEG, PNG and GIF are
        // re-encoded too: the server does not take them.
        if (imageBytes.size <= targetSizeBytes && orientation == EXIF_ORIENTATION_NORMAL && isUploadableImage(imageBytes)) {
            println("Desktop: Image already under target (${imageBytes.size} <= $targetSizeBytes), returning original")
            return imageBytes
        }

        var originalImage = ImageIO.read(ByteArrayInputStream(imageBytes))
            ?: throw IllegalArgumentException("Invalid image data")

        // Convert to RGB if needed (JPEG doesn't support alpha channel)
        var bufferedImage = if (originalImage.type != BufferedImage.TYPE_INT_RGB) {
            val rgbImage = BufferedImage(originalImage.width, originalImage.height, BufferedImage.TYPE_INT_RGB)
            val g = rgbImage.createGraphics()
            g.drawImage(originalImage, 0, 0, null)
            g.dispose()
            rgbImage
        } else {
            originalImage
        }

        bufferedImage = applyExifOrientation(bufferedImage, orientation)

        val writer: ImageWriter = ImageIO.getImageWritersByFormatName("jpeg").next()
        val writeParam = writer.defaultWriteParam

        // Enable compression
        writeParam.compressionMode = ImageWriteParam.MODE_EXPLICIT

        var quality = 0.9f
        var resultBytes: ByteArray

        // First try with original size at reduced quality
        do {
            val outputStream = ByteArrayOutputStream()
            val ios = ImageIO.createImageOutputStream(outputStream)
            writer.output = ios
            writeParam.compressionQuality = quality

            writer.write(null, IIOImage(bufferedImage, null, null), writeParam)
            ios.close()

            resultBytes = outputStream.toByteArray()

            if (resultBytes.size <= targetSizeBytes) {
                break
            }
            quality -= 0.1f
        } while (quality > 0.1f)

        // If still too large, resize the image
        if (resultBytes.size > targetSizeBytes) {
            var scale = 0.9
            while (scale > 0.1) {
                val newWidth = (bufferedImage.width * scale).toInt()
                val newHeight = (bufferedImage.height * scale).toInt()

                // Create scaled image
                val scaledImage = bufferedImage.getScaledInstance(
                    newWidth,
                    newHeight,
                    AwtImage.SCALE_SMOOTH
                )

                // Convert to BufferedImage (RGB for JPEG)
                val resizedBufferedImage = BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_RGB)
                val g = resizedBufferedImage.createGraphics()
                g.drawImage(scaledImage, 0, 0, null)
                g.dispose()

                bufferedImage = resizedBufferedImage
                quality = 0.9f

                // Try compression again with resized image
                do {
                    val outputStream = ByteArrayOutputStream()
                    val ios = ImageIO.createImageOutputStream(outputStream)
                    writer.output = ios
                    writeParam.compressionQuality = quality

                    writer.write(null, IIOImage(bufferedImage, null, null), writeParam)
                    ios.close()

                    resultBytes = outputStream.toByteArray()

                    if (resultBytes.size <= targetSizeBytes) {
                        break
                    }
                    quality -= 0.1f
                } while (quality > 0.1f)

                if (resultBytes.size <= targetSizeBytes) {
                    break
                }

                scale -= 0.1
            }
        }

        writer.dispose()

        println("Desktop downscale: ${imageBytes.size} bytes -> ${resultBytes.size} bytes")
        return resultBytes
    }

    override suspend fun downloadImage(
        filePath: String,
        fileName: String
    ): GallerySave = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val sourceFile = File(filePath)
        if (!sourceFile.exists()) {
            println("Desktop Download: Source file not found: $sourceFile")
            return@withContext GallerySave.FILE_MISSING
        }

        try {
            // 1. Determine the user's Downloads folder
            val userHome = System.getProperty("user.home")
            val downloadsDir = File(userHome, "Downloads")

            if (!downloadsDir.exists()) {
                downloadsDir.mkdirs()
            }

            // 2. Prepare the destination file
            // Use the fileName provided, ensuring it doesn't conflict easily
            val destinationFile = File(downloadsDir, fileName)

            // 3. Copy the file
            // java.nio.file.Files.copy is efficient for OS-level file transfers
            sourceFile.inputStream().use { input ->
                destinationFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            println("Desktop Download: File exported to ${destinationFile.absolutePath}")
            GallerySave.SAVED
        } catch (e: Exception) {
            e.printStackTrace()
            GallerySave.FAILED
        }
    }

    /** ImageIO can't carry EXIF from PNG / HEIC into a JPEG, so Desktop sends the upright copy without metadata. */
    override suspend fun encodeJpegKeepingMetadata(imageBytes: ByteArray, maxBytes: Int): ByteArray =
        downscaleImage(imageBytes, maxBytes)

    /** The Desktop picker reports `file:/...` uris (java.net.URI), not `file://`. */
    override suspend fun readPickedImage(uri: String): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val file = if (uri.startsWith("file:")) File(URI(uri)) else File(uri)
            file.readBytes()
        }.onFailure { println("Desktop picked image: could not read $uri: ${it.message}") }.getOrNull()
    }

    /** Into ~/Pictures/Schneaggchat; a picture saved there before under the same name stays. */
    override suspend fun saveToGallery(filePath: String, baseName: String): GallerySave =
        withContext(Dispatchers.IO) {
            val sourceFile = File(filePath)
            if (!sourceFile.exists()) {
                println("Desktop gallery copy: source file not found: $filePath")
                return@withContext GallerySave.FILE_MISSING
            }
            try {
                val header = sourceFile.inputStream().use { it.readNBytes(ImageFileFormat.HEADER_SIZE) }
                val format = ImageFileFormat.detect(header) ?: ImageFileFormat.JPEG
                val galleryDir = File(System.getProperty("user.home"), "Pictures/Schneaggchat").apply { mkdirs() }
                val destinationFile = File(galleryDir, "$baseName.${format.extension}")
                if (!destinationFile.exists()) sourceFile.copyTo(destinationFile)
                GallerySave.SAVED
            } catch (e: Exception) {
                e.printStackTrace()
                GallerySave.FAILED
            }
        }

    @OptIn(InternalComposeUiApi::class)
    override suspend fun repaintJpeg(
        imageBytes: ByteArray,
        paint: (picture: ImageBitmap, fonts: FontFamily.Resolver) -> Unit,
    ): ByteArray = withContext(Dispatchers.Default) {
        // Compose does this itself with its first window. None may be open yet: the gallery copy of a received
        // picture also runs in the background. A second time changes nothing.
        registerSkikoComposeImplementation()
        // Skia turns the pixels upright itself
        val image = Image.makeFromEncoded(imageBytes)
        val bitmap = Bitmap().apply { allocPixels(ImageInfo.makeS32(image.width, image.height, ColorAlphaType.PREMUL)) }
        Canvas(bitmap).drawImage(image, 0f, 0f)
        paint(bitmap.asComposeImageBitmap(), createFontFamilyResolver())
        Image.makeFromBitmap(bitmap).encodeToData(EncodedImageFormat.JPEG, PAINTED_JPEG_QUALITY)?.bytes
            ?: throw IllegalStateException("Picture could not be encoded")
    }

    override suspend fun encodeImageBitmap(bitmap: ImageBitmap): ByteArray {
        return Image.makeFromBitmap(bitmap.asSkiaBitmap())
            .encodeToData(EncodedImageFormat.PNG)
            ?.bytes
            ?: throw RuntimeException("Failed to encode ImageBitmap to PNG")
    }

    override fun toImageBitmap(image: CoilImage): ImageBitmap = image.toBitmap().asComposeImageBitmap()
}
