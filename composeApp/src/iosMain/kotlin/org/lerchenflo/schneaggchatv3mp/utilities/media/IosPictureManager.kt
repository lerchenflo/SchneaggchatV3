@file:OptIn(ExperimentalForeignApi::class)

package org.lerchenflo.schneaggchatv3mp.utilities.media

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.platform.registerSkikoComposeImplementation
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.createFontFamilyResolver
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.allocArrayOf
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import coil3.Image as CoilImage
import coil3.toBitmap
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.lerchenflo.schneaggchatv3mp.STORED_PICTURE_FILE_ENDINGS
import platform.CoreFoundation.CFDataRef
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFMutableDataRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFRetain
import platform.CoreFoundation.CFStringRef
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSDataBase64DecodingIgnoreUnknownCharacters
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSMakeRange
import platform.Foundation.NSMutableArray
import platform.Foundation.NSMutableData
import platform.Foundation.NSMutableDictionary
import platform.Foundation.NSNumber
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.setValue
import platform.Foundation.subdataWithRange
import platform.Foundation.writeToFile
import platform.ImageIO.CGImageDestinationAddImageFromSource
import platform.ImageIO.CGImageDestinationCreateWithData
import platform.ImageIO.CGImageDestinationFinalize
import platform.ImageIO.CGImageSourceCopyPropertiesAtIndex
import platform.ImageIO.CGImageSourceCreateWithData
import platform.ImageIO.CGImageSourceRef
import platform.ImageIO.kCGImageDestinationImageMaxPixelSize
import platform.ImageIO.kCGImageDestinationLossyCompressionQuality
import platform.ImageIO.kCGImagePropertyPixelHeight
import platform.ImageIO.kCGImagePropertyPixelWidth
import platform.Foundation.NSPredicate
import platform.Photos.PHAccessLevelAddOnly
import platform.Photos.PHAccessLevelReadWrite
import platform.Photos.PHAssetCollection
import platform.Photos.PHAssetCollectionChangeRequest
import platform.Photos.PHAssetCollectionSubtypeAlbumRegular
import platform.Photos.PHAssetCollectionTypeAlbum
import platform.Photos.PHAssetCreationRequest
import platform.Photos.PHAssetResourceCreationOptions
import platform.Photos.PHAssetResourceTypePhoto
import platform.Photos.PHAuthorizationStatusAuthorized
import platform.Photos.PHAuthorizationStatusLimited
import platform.Photos.PHFetchOptions
import platform.Photos.PHPhotoLibrary
import platform.UIKit.UIGraphicsBeginImageContextWithOptions
import platform.UIKit.UIGraphicsEndImageContext
import platform.UIKit.UIGraphicsGetImageFromCurrentImageContext
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImageOrientation
import platform.posix.memcpy
import kotlin.coroutines.resume
import kotlin.math.round

@OptIn(BetaInteropApi::class)
class IosPictureManager : PictureManager {

    private val basePath: String
        get() = NSSearchPathForDirectoriesInDomains(
            NSDocumentDirectory,
            NSUserDomainMask,
            true
        ).first() as String

    override suspend fun savePictureToStorage(
        base64Pic: String,
        filename: String
    ): String = withContext(Dispatchers.Default) {
        val cleanBase64 = base64Pic.substringAfterLast(",")
        val nsData = NSData.create(
            base64EncodedString = cleanBase64,
            options = NSDataBase64DecodingIgnoreUnknownCharacters
        ) ?: throw IllegalArgumentException("Invalid Base64 string")

        return@withContext saveData(nsData, filename)
    }

    override suspend fun savePictureToStorage(
        data: ByteArray,
        filename: String
    ): String = withContext(Dispatchers.Default) {
        val nsData = data.toNSData()
        return@withContext saveData(nsData, filename)
    }

    private fun saveData(data: NSData, filename: String): String {
        val filePath = "$basePath/$filename"
        val success = data.writeToFile(
            path = filePath,
            atomically = true
        )
        if (!success) {
            throw RuntimeException("Failed to save image to: $filePath")
        }
        return filePath
    }

    override suspend fun loadPictureFromStorage(filename: String): ByteArray? =
        withContext(Dispatchers.Default) {
            val filePath = "$basePath/$filename"
            val data = NSData.dataWithContentsOfFile(filePath) ?: return@withContext null
            return@withContext data.toByteArray()
        }

    override suspend fun deletePicture(filename: String): Boolean =
        withContext(Dispatchers.Default) {
            val fileManager = NSFileManager.defaultManager
            val filePath = "$basePath/$filename"
            return@withContext fileManager.removeItemAtPath(filePath, null)
        }

    override suspend fun deleteAllStoredPictures(): Int =
        withContext(Dispatchers.Default) {
            val fileManager = NSFileManager.defaultManager
            fileManager.contentsOfDirectoryAtPath(basePath, null)
                .orEmpty()
                .filterIsInstance<String>()
                .filter { name -> STORED_PICTURE_FILE_ENDINGS.any { name.endsWith(it) } }
                .count { name -> fileManager.removeItemAtPath("$basePath/$name", null) }
        }

    override suspend fun storedPictureNames(): List<String> =
        withContext(Dispatchers.Default) { listStoredPictureNames(basePath) }

    private fun ByteArray.toNSData(): NSData = memScoped {
        NSData.create(
            bytes = allocArrayOf(this@toNSData),
            length = this@toNSData.size.toULong()
        )
    }

    private fun UIImage.toImageBitmap(): ImageBitmap {
        // Convert UIImage to JPEG data first (you could also use PNG)
        val imageData = UIImageJPEGRepresentation(this, 1.0)
            ?: throw RuntimeException("Failed to convert UIImage to data")

        // Convert NSData to ByteArray
        val byteArray = imageData.toByteArray()

        // Create Skia Image and convert to ImageBitmap
        val skiaImage = Image.makeFromEncoded(byteArray)
        return skiaImage.toComposeImageBitmap()
    }

    private fun NSData.toByteArray(): ByteArray = ByteArray(length.toInt()).apply {
        usePinned {
            memcpy(it.addressOf(0), bytes, length)
        }
    }

    override fun path(fileName: String): String {
        val name = storedFileName(fileName)
        return if (name.isBlank()) "" else "$basePath/$name"
    }

    override fun checkImageExists(fileName: String): Boolean {
        val filePath = path(fileName)
        return filePath.isNotEmpty() && NSFileManager.defaultManager.fileExistsAtPath(filePath)
    }

    override suspend fun downscaleImage(
        imageBytes: ByteArray,
        targetSizeBytes: Int
    ): ByteArray = withContext(Dispatchers.Default) {
        val nsData = imageBytes.toNSData()
        val decodedImage = UIImage.imageWithData(nsData)
            ?: throw IllegalArgumentException("Invalid image data")

        val isUpright = decodedImage.imageOrientation == UIImageOrientation.UIImageOrientationUp

        // A rotated image has to be re-encoded even when it is small enough already: the
        // orientation only lives in the metadata, and every later step (upload, server PNG
        // conversion) drops it, leaving the picture sideways. HEIC is re-encoded too: the server
        // only takes JPEG, PNG and GIF.
        if (imageBytes.size <= targetSizeBytes && isUpright && isUploadableImage(imageBytes)) {
            println("iOS: Image already under target (${imageBytes.size} <= $targetSizeBytes), returning original")
            return@withContext imageBytes
        }

        var uiImage = if (isUpright) decodedImage else redrawUpright(decodedImage)

        // Calculate compression ratio needed: target / current
        val compressionRatio = targetSizeBytes.toFloat() / imageBytes.size

        // Estimate starting quality based on compression ratio (0.0-1.0 scale for iOS)
        var quality = when {
            compressionRatio >= 0.85f -> 0.85  // Need minimal compression
            compressionRatio >= 0.7f -> 0.7    // Moderate compression
            compressionRatio >= 0.5f -> 0.5    // Significant compression
            else -> 0.3                         // Heavy compression needed
        }

        // Estimate if we need resizing based on compression ratio
        val estimatedScale = if (compressionRatio < 0.5f) {
            kotlin.math.sqrt(compressionRatio.toDouble())
        } else {
            1.0
        }

        println("iOS: Compression ratio: $compressionRatio, starting quality: $quality, estimated scale: $estimatedScale")

        // If we estimate resizing is needed, do it first
        if (estimatedScale < 0.95) {
            val newWidth = (uiImage.size.useContents { width } * estimatedScale).coerceAtLeast(100.0)
            val newHeight = (uiImage.size.useContents { height } * estimatedScale).coerceAtLeast(100.0)
            val resizedImage = resizeToWholePixels(uiImage, newWidth, newHeight)

            if (resizedImage != null) {
                uiImage = resizedImage
                println("iOS: Pre-scaled to ${newWidth}x${newHeight}")
            }
        }

        var resultData: NSData?
        var attempts = 0
        val maxAttempts = 15

        // Iteratively adjust quality and size
        do {
            resultData = UIImageJPEGRepresentation(uiImage, quality)
            attempts++

            if (resultData == null || resultData.length.toInt() <= targetSizeBytes) {
                // We hit the target!
                break
            }

            // Calculate how much we overshot and adjust
            val overshootRatio = resultData.length.toFloat() / targetSizeBytes

            if (overshootRatio > 1.5 && uiImage.size.useContents { width } > 200.0) {
                // We're way over, need to resize more aggressively
                val scaleReduction = 0.85
                val newWidth = uiImage.size.useContents { width } * scaleReduction
                val newHeight = uiImage.size.useContents { height } * scaleReduction
                val resizedImage = resizeToWholePixels(uiImage, newWidth, newHeight)

                if (resizedImage != null) {
                    uiImage = resizedImage
                    quality = 0.8 // Reset quality after resize
                    println("iOS: Resized to ${newWidth}x${newHeight} (overshoot: ${overshootRatio}x)")
                }
            } else {
                // Fine-tune with quality adjustment
                quality -= 0.05
                if (quality < 0.1) {
                    break
                }
            }

        } while (attempts < maxAttempts)

        val finalData = resultData ?: throw RuntimeException("Failed to downscale image")
        val finalBytes = finalData.toByteArray()

        return@withContext finalBytes
    }

    override suspend fun downloadImage(
        filePath: String,
        fileName: String
    ): GallerySave = saveToGallery(filePath, baseName = fileName.substringBeforeLast('.'))

    override suspend fun encodeJpegKeepingMetadata(imageBytes: ByteArray, maxBytes: Int): ByteArray =
        withContext(Dispatchers.Default) {
            jpegKeepingMetadata(imageBytes.toNSData(), maxBytes)?.toByteArray()
                ?: throw IllegalArgumentException("Image could not be re-encoded into $maxBytes bytes")
        }

    override suspend fun readPickedImage(uri: String): ByteArray? =
        readFile(fileUriToPath(uri))?.toByteArray()

    override suspend fun saveToGallery(filePath: String, baseName: String): GallerySave {
        val data = readFile(filePath) ?: run {
            println("iOS gallery copy: source file not found: $filePath")
            return GallerySave.FILE_MISSING
        }
        val headerLength = minOf(ImageFileFormat.HEADER_SIZE.toULong(), data.length)
        val header = data.subdataWithRange(NSMakeRange(0u, headerLength)).toByteArray()
        val format = ImageFileFormat.detect(header) ?: ImageFileFormat.JPEG
        return addToPhotos(data, "$baseName.${format.extension}")
    }

    /**
     * Adds the file bytes as they are as a new Photos asset, so EXIF / GPS stay (a UIImage would
     * only carry the pixels). Needs the add-only permission (NSPhotoLibraryAddUsageDescription),
     * asked on the first save.
     */
    /**
     * Adds the picture to Photos. With full access it goes into the album [PHOTOS_ALBUM_NAME] too
     * (created on first use); without it (refused, or only some photos allowed) it is saved without
     * album, the add-only permission is enough for that (user, 2026-12-20).
     */
    private suspend fun addToPhotos(data: NSData, fileName: String): GallerySave {
        val album = if (requestFullPhotosAccess()) findOrCreateAlbum() else null
        if (album == null && !requestAddToPhotosAccess()) {
            println("iOS Photos: add permission denied")
            return GallerySave.NO_PERMISSION
        }
        val result = createAsset(data, fileName, album)
        // The album may be gone since it was looked up: the picture still goes into Photos
        return if (result == GallerySave.FAILED && album != null) createAsset(data, fileName, album = null) else result
    }

    private suspend fun createAsset(data: NSData, fileName: String, album: PHAssetCollection?): GallerySave =
        suspendCancellableCoroutine { continuation ->
            PHPhotoLibrary.sharedPhotoLibrary().performChanges(
                changeBlock = {
                    val options = PHAssetResourceCreationOptions().apply { originalFilename = fileName }
                    val request = PHAssetCreationRequest.creationRequestForAsset()
                    request.addResourceWithType(PHAssetResourceTypePhoto, data = data, options = options)
                    val asset = request.placeholderForCreatedAsset
                    if (album != null && asset != null) {
                        PHAssetCollectionChangeRequest.changeRequestForAssetCollection(album)
                            ?.addAssets(NSMutableArray().apply { addObject(asset) })
                    }
                },
                completionHandler = { success, error ->
                    if (!success) println("iOS Photos: save failed: ${error?.localizedDescription}")
                    continuation.resume(if (success) GallerySave.SAVED else GallerySave.FAILED)
                }
            )
        }

    /** The album [PHOTOS_ALBUM_NAME], created when it is missing; null when that does not work. */
    private suspend fun findOrCreateAlbum(): PHAssetCollection? {
        existingAlbum()?.let { return it }
        val createdId = suspendCancellableCoroutine<String?> { continuation ->
            var albumId: String? = null
            PHPhotoLibrary.sharedPhotoLibrary().performChanges(
                changeBlock = {
                    albumId = PHAssetCollectionChangeRequest
                        .creationRequestForAssetCollectionWithTitle(PHOTOS_ALBUM_NAME)
                        .placeholderForCreatedAssetCollection
                        .localIdentifier
                },
                completionHandler = { success, error ->
                    if (!success) println("iOS Photos: album not created: ${error?.localizedDescription}")
                    continuation.resume(if (success) albumId else null)
                }
            )
        } ?: return null
        return PHAssetCollection.fetchAssetCollectionsWithLocalIdentifiers(listOf(createdId), options = null)
            .firstObject as? PHAssetCollection
    }

    private fun existingAlbum(): PHAssetCollection? {
        val options = PHFetchOptions().apply {
            predicate = NSPredicate.predicateWithFormat("title = %@", argumentArray = listOf(PHOTOS_ALBUM_NAME))
        }
        return PHAssetCollection.fetchAssetCollectionsWithType(
            PHAssetCollectionTypeAlbum,
            subtype = PHAssetCollectionSubtypeAlbumRegular,
            options = options,
        ).firstObject as? PHAssetCollection
    }

    /** Full access (needed for the album); asks on the first save. "Some photos only" is not enough. */
    private suspend fun requestFullPhotosAccess(): Boolean = suspendCancellableCoroutine { continuation ->
        PHPhotoLibrary.requestAuthorizationForAccessLevel(PHAccessLevelReadWrite) { status ->
            continuation.resume(status == PHAuthorizationStatusAuthorized)
        }
    }

    /** Off the main thread: callers come from a ViewModel, the file can be several MB. */
    private suspend fun readFile(filePath: String): NSData? =
        withContext(Dispatchers.Default) { NSData.dataWithContentsOfFile(filePath) }

    private suspend fun requestAddToPhotosAccess(): Boolean = suspendCancellableCoroutine { continuation ->
        PHPhotoLibrary.requestAuthorizationForAccessLevel(PHAccessLevelAddOnly) { status ->
            continuation.resume(status == PHAuthorizationStatusAuthorized || status == PHAuthorizationStatusLimited)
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

    override suspend fun encodeImageBitmap(bitmap: ImageBitmap): ByteArray =
        withContext(Dispatchers.Default) {
            Image.makeFromBitmap(bitmap.asSkiaBitmap())
                .encodeToData(EncodedImageFormat.PNG)
                ?.bytes
                ?: throw RuntimeException("Failed to encode ImageBitmap to PNG")
        }

    override fun toImageBitmap(image: CoilImage): ImageBitmap = image.toBitmap().asComposeImageBitmap()
}

/**
 * Draws [image] at [width] x [height] pixels, both rounded to whole pixels: on a fractional size
 * the last column and row are only partly covered and turn into a white edge in the JPEG. Null if
 * iOS can't create the image.
 * Keywords: resize, scale, downscale, image, picture, round, pixels, edge
 */
private fun resizeToWholePixels(image: UIImage, width: Double, height: Double): UIImage? {
    val wholeWidth = round(width)
    val wholeHeight = round(height)

    UIGraphicsBeginImageContextWithOptions(CGSizeMake(wholeWidth, wholeHeight), false, 1.0)
    image.drawInRect(CGRectMake(0.0, 0.0, wholeWidth, wholeHeight))
    val resizedImage = UIGraphicsGetImageFromCurrentImageContext()
    UIGraphicsEndImageContext()

    return resizedImage
}

/**
 * Draws the image into a fresh context so its orientation ends up baked into the pixels
 * instead of only living in the metadata.
 */
private fun redrawUpright(image: UIImage): UIImage {
    val width = image.size.useContents { width }
    val height = image.size.useContents { height }

    UIGraphicsBeginImageContextWithOptions(CGSizeMake(width, height), false, image.scale)
    image.drawInRect(CGRectMake(0.0, 0.0, width, height))
    val uprightImage = UIGraphicsGetImageFromCurrentImageContext()
    UIGraphicsEndImageContext()

    return uprightImage ?: image
}

private const val JPEG_TYPE_IDENTIFIER = "public.jpeg"
private const val PERCENT = 100.0

/**
 * [imageData] (any format ImageIO reads, HEIC too) as a JPEG of at most [maxBytes], written
 * straight from the image source: ImageIO carries all metadata over (EXIF, GPS, TIFF, the
 * orientation tag, pixels not turned). Lower quality first, then a smaller long side. Null if it
 * can't be decoded or never fits.
 */
@OptIn(ExperimentalForeignApi::class)
private fun jpegKeepingMetadata(imageData: NSData, maxBytes: Int): NSData? {
    val cfData: CFDataRef? = CFBridgingRetain(imageData)?.reinterpret()
    val source = CGImageSourceCreateWithData(cfData, null)
    try {
        if (source == null) return null
        var longSide = longSideOf(source) ?: return null
        var maxPixelSize: Double? = null // null: full size
        repeat(FULL_QUALITY_SCALE_STEPS) {
            FULL_QUALITY_JPEG_QUALITIES.forEach { quality ->
                val jpeg = writeJpegFromSource(source, quality / PERCENT, maxPixelSize)
                if (jpeg != null && jpeg.length.toInt() <= maxBytes) return jpeg
            }
            longSide *= FULL_QUALITY_SCALE_FACTOR
            maxPixelSize = longSide
        }
        return null
    } finally {
        source?.let { CFRelease(it) }
        cfData?.let { CFRelease(it) }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun longSideOf(source: CGImageSourceRef): Double? {
    val cfProperties = CGImageSourceCopyPropertiesAtIndex(source, 0u, null) ?: return null
    val properties = CFBridgingRelease(cfProperties) as? Map<*, *> ?: return null
    val width = properties[kCGImagePropertyPixelWidth.asKey()].asDouble() ?: return null
    val height = properties[kCGImagePropertyPixelHeight.asKey()].asDouble() ?: return null
    return maxOf(width, height)
}

@OptIn(ExperimentalForeignApi::class)
private fun writeJpegFromSource(source: CGImageSourceRef, quality: Double, maxPixelSize: Double?): NSData? {
    val options = NSMutableDictionary().apply {
        setValue(quality, forKey = kCGImageDestinationLossyCompressionQuality.asKey())
        maxPixelSize?.let { setValue(it, forKey = kCGImageDestinationImageMaxPixelSize.asKey()) }
    }
    val data = NSMutableData()
    val cfData: CFMutableDataRef? = CFBridgingRetain(data)?.reinterpret()
    val cfType: CFStringRef? = CFBridgingRetain(JPEG_TYPE_IDENTIFIER)?.reinterpret()
    val cfOptions: CFDictionaryRef? = CFBridgingRetain(options)?.reinterpret()
    val destination = CGImageDestinationCreateWithData(cfData, cfType, 1u, null)

    val written = destination != null && run {
        CGImageDestinationAddImageFromSource(destination, source, 0u, cfOptions)
        CGImageDestinationFinalize(destination)
    }

    destination?.let { CFRelease(it) }
    cfOptions?.let { CFRelease(it) }
    cfType?.let { CFRelease(it) }
    cfData?.let { CFRelease(it) }
    return data.takeIf { written }
}

@OptIn(ExperimentalForeignApi::class)
private fun CFStringRef?.asKey(): String = CFBridgingRelease(CFRetain(this)) as String

private fun Any?.asDouble(): Double? = (this as? NSNumber)?.doubleValue ?: (this as? Number)?.toDouble()

/** The Photos album the app's pictures go into on iOS (with full photo access). */
private const val PHOTOS_ALBUM_NAME = "Schneaggchat"
