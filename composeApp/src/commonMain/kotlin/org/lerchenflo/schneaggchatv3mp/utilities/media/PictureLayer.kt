package org.lerchenflo.schneaggchatv3mp.utilities.media

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

/**
 * Texts and drawings on top of a picture. They are kept inside the image file as XMP metadata
 * ([withPictureLayer]) and only drawn over it, so the picture itself stays clean. A copy for the gallery is saved
 * the way it was shown ([saveAsShown]; user, 2027-01-02). Every place is a fraction (0 to 1) of the upright picture's width or height.
 */
@Immutable
@Serializable
data class PictureLayer(
    val texts: List<PictureText> = emptyList(),
    val lines: List<PictureLine> = emptyList(),
    /** They are in the pixels already, drawing them again would show them twice. */
    val painted: Boolean = false,
    /** The picture was saved while they were hidden. */
    val hidden: Boolean = false,
) {
    val isEmpty: Boolean get() = texts.isEmpty() && lines.isEmpty()

    /** False when only the metadata still knows them, see [painted] and [hidden]. */
    val isDrawnOnTop: Boolean get() = !painted && !hidden

    /** Together these always fit into the 64 KB a JPEG allows for its metadata block. */
    companion object {
        const val MAX_TEXTS = 20
        const val MAX_TEXT_LENGTH = 100
        const val MAX_LINES = 200
        /** Numbers in [PictureLine.points] of all lines together. */
        const val MAX_LINE_NUMBERS = 4000
    }
}

/** A text of a [PictureLayer]. [x] and [y] are its middle, [rotation] is in degrees, clockwise. */
@Immutable
@Serializable
data class PictureText(
    val text: String,
    val x: Double,
    val y: Double,
    val rotation: Double = 0.0,
    /** "#RRGGBB" */
    val color: String,
)

/** One line of a [PictureLayer], drawn without lifting the finger. */
@Immutable
@Serializable
data class PictureLine(
    /** "#RRGGBB" */
    val color: String,
    /** x and y of every point in turn: x0, y0, x1, y1, ... */
    val points: List<Double>,
)

private val layerJson = Json { ignoreUnknownKeys = true }

private const val MARKER_START = 0xFF
private const val MARKER_START_OF_SCAN = 0xDA
private const val MARKER_APP0 = 0xE0
private const val MARKER_APP1 = 0xE1

/** A segment's length field is 2 bytes and counts itself. */
private const val MAX_SEGMENT_CONTENT = 65_533

private val EXIF_HEADER = "Exif\u0000\u0000".encodeToByteArray()
private val XMP_HEADER = "http://ns.adobe.com/xap/1.0/\u0000".encodeToByteArray()
private const val XMP_START = "<?xpacket begin=\"\uFEFF\" id=\"W5M0MpCehiHzreSzNTczkc9d\"?>" +
    "<x:xmpmeta xmlns:x=\"adobe:ns:meta/\"><rdf:RDF xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\">"
private const val RDF_END = "</rdf:RDF>"
private const val XMP_END = "$RDF_END</x:xmpmeta><?xpacket end=\"w\"?>"

private const val LAYER_START =
    "<rdf:Description rdf:about=\"\" xmlns:schneagg=\"https://schneaggchat.lerchenflo.eu/ns/picture/1.0/\"><schneagg:layer>"
private const val LAYER_END = "</schneagg:layer></rdf:Description>"
private const val DESCRIPTION_START =
    "<rdf:Description rdf:about=\"\" xmlns:dc=\"http://purl.org/dc/elements/1.1/\"><dc:description><rdf:Alt><rdf:li xml:lang=\"x-default\">"
private const val DESCRIPTION_END = "</rdf:li></rdf:Alt></dc:description></rdf:Description>"

/** One metadata block of a JPEG: its [marker] byte, [start] at the 0xFF and [end] behind its content. */
private class JpegSegment(val marker: Int, val start: Int, val end: Int) {
    /** Behind marker and length field. */
    val contentStart: Int get() = start + 4
}

/**
 * This JPEG with [layer] in its metadata, the pixels stay as they are. The texts also go into the standard
 * description field, which other apps can search. Other metadata stays; only XMP that leaves no room for
 * the layer is replaced. An empty [layer] changes nothing, in any format.
 * @return null when this is no JPEG and [layer] is not empty
 * Keywords: picture, layer, text, drawing, write, metadata, xmp, jpeg
 */
fun ByteArray.withPictureLayer(layer: PictureLayer): ByteArray? {
    if (layer.isEmpty) return this
    if (ImageFileFormat.detect(this) != ImageFileFormat.JPEG) return null

    val segments = jpegSegments()
    val oldXmp = segments.firstOrNull { isXmp(it) }
    val packet = oldXmp?.let { xmpText(it).withLayer(layer) }
        ?.takeIf { XMP_HEADER.size + it.encodeToByteArray().size <= MAX_SEGMENT_CONTENT }
        ?: (XMP_START + XMP_END).withLayer(layer)!!
    val content = XMP_HEADER + packet.encodeToByteArray()
    if (content.size > MAX_SEGMENT_CONTENT) return null

    // In place of the old XMP, else behind JFIF and EXIF, which have to come first
    val insertAt = oldXmp?.start
        ?: segments.takeWhile { it.marker == MARKER_APP0 || hasContentStart(it, EXIF_HEADER) }.lastOrNull()?.end
        ?: 2
    val length = content.size + 2
    val segmentHeader = byteArrayOf(MARKER_START.toByte(), MARKER_APP1.toByte(), (length shr 8).toByte(), length.toByte())
    return copyOfRange(0, insertAt) + segmentHeader + content + copyOfRange(oldXmp?.end ?: insertAt, size)
}

/**
 * This JPEG without the texts and drawings in its metadata. The whole XMP block goes, so nothing of them stays
 * behind in another field of it; EXIF (place, date, camera) stays. Other formats come back as they are.
 * Keywords: picture, layer, text, drawing, remove, metadata, xmp, jpeg, privacy
 */
fun ByteArray.withoutPictureLayer(): ByteArray {
    if (ImageFileFormat.detect(this) != ImageFileFormat.JPEG) return this
    return jpegSegments().filter { isXmp(it) }.asReversed()
        .fold(this) { bytes, xmp -> bytes.copyOfRange(0, xmp.start) + bytes.copyOfRange(xmp.end, bytes.size) }
}

/**
 * Writes [photo] to [filePath], replacing the file there. False when that does not work.
 * Keywords: picture, write, file, photo, save
 */
suspend fun writePhoto(photo: ByteArray, filePath: String): Boolean =
    withContext(Dispatchers.Default) {
        val path = Path(filePath)
        val folder = path.parent
        folder != null && runCatching { writeWholeFile(folder.toString(), path.name, photo) }.isSuccess
    }

/**
 * This JPEG, made from the pixels of the JPEG [source], with the EXIF and XMP metadata of [source]. The
 * pixels have to be upright: the orientation is set to normal, and the small preview picture is left out, it
 * would show the old pixels.
 * Keywords: metadata, exif, xmp, copy, jpeg, orientation, thumbnail, repaint
 */
internal fun ByteArray.withMetadataOf(source: ByteArray): ByteArray {
    val kept = source.jpegSegments().filter { source.hasContentStart(it, EXIF_HEADER) || source.isXmp(it) }
        .map { segment ->
            source.copyOfRange(segment.start, segment.end).also {
                if (source.hasContentStart(segment, EXIF_HEADER)) it.makeExifUpright(tiffStart = segment.contentStart - segment.start + EXIF_HEADER.size)
            }
        }
    val own = jpegSegments()
    val insertAt = own.takeWhile { it.marker == MARKER_APP0 }.lastOrNull()?.end ?: 2
    return kept.fold(copyOfRange(0, insertAt)) { bytes, segment -> bytes + segment } + copyOfRange(insertAt, size)
}

/**
 * Sets the orientation in this EXIF block to normal and cuts off its preview picture. The TIFF data in it starts
 * at [tiffStart]. Leaves a block it can't read as it is.
 * Keywords: exif, orientation, upright, thumbnail, tiff
 */
private fun ByteArray.makeExifUpright(tiffStart: Int) {
    val littleEndian = getOrNull(tiffStart) == 'I'.code.toByte()
    fun number(at: Int, bytes: Int): Int? {
        if (at < 0 || at > size - bytes) return null
        return (0 until bytes).fold(0) { sum, index ->
            sum or (byteAt(at + index) shl 8 * (if (littleEndian) index else bytes - 1 - index))
        }
    }
    val directory = number(tiffStart + 4, bytes = 4)?.takeIf { it in 0..size }?.let { tiffStart + it } ?: return
    val count = number(directory, bytes = 2) ?: return
    val end = directory + 2 + count * EXIF_ENTRY_SIZE
    if (end > size - 4) return
    for (entry in directory + 2 until end step EXIF_ENTRY_SIZE) {
        if (number(entry, bytes = 2) != EXIF_ORIENTATION_TAG) continue
        this[entry + 8] = if (littleEndian) 1 else 0
        this[entry + 9] = if (littleEndian) 0 else 1
    }
    // Where the second directory starts, the one of the preview picture: 0 = there is none
    fill(0, fromIndex = end, toIndex = end + 4)
}

private const val EXIF_ORIENTATION_TAG = 0x0112
private const val EXIF_ENTRY_SIZE = 12

/**
 * The texts and drawings in this image file's metadata, cut to the allowed limits: the file can come from
 * anybody. Null without any, for other formats than JPEG and when they can't be read.
 * Keywords: picture, layer, text, drawing, read, metadata, xmp, jpeg
 */
fun ByteArray.readPictureLayer(): PictureLayer? {
    if (ImageFileFormat.detect(this) != ImageFileFormat.JPEG) return null
    val xmp = jpegSegments().firstOrNull { isXmp(it) }?.let { xmpText(it) } ?: return null
    if (LAYER_START !in xmp) return null
    val json = xmp.substringAfter(LAYER_START).substringBefore(LAYER_END).fromXml()
    return runCatching { layerJson.decodeFromString(PictureLayer.serializer(), json) }.getOrNull()
        ?.withinLimits()
        ?.takeUnless { it.isEmpty }
}

/**
 * This XMP packet with [layer] in place of an older one. A description of somebody else stays. Null when
 * the packet has no usual end.
 * Keywords: xmp, packet, layer, insert, description
 */
private fun String.withLayer(layer: PictureLayer): String? {
    if (RDF_END !in this) return null
    val limited = layer.withinLimits()
    val withoutOld = if (LAYER_START in this) substringBefore(LAYER_START) + substringAfter(LAYER_START).substringAfter(LAYER_END) else this
    val description = limited.texts.joinToString(" ") { it.text }
        .filter { it >= ' ' } // XML forbids control characters
        .takeIf { it.isNotBlank() && "dc:description" !in withoutOld }
        ?.let { DESCRIPTION_START + it.toXml() + DESCRIPTION_END }
        .orEmpty()
    val block = LAYER_START + layerJson.encodeToString(PictureLayer.serializer(), limited).toXml() + LAYER_END + description
    return withoutOld.substringBeforeLast(RDF_END) + block + RDF_END + withoutOld.substringAfterLast(RDF_END)
}

/**
 * Cut to the limits of [PictureLayer], every place inside the picture and rounded to 4 digits.
 * Keywords: layer, limit, clamp, round, validate
 */
private fun PictureLayer.withinLimits(): PictureLayer {
    var numbersLeft = PictureLayer.MAX_LINE_NUMBERS
    return copy(
        texts = texts.filter { it.text.isNotBlank() }.take(PictureLayer.MAX_TEXTS).map {
            it.copy(
                text = it.text.take(PictureLayer.MAX_TEXT_LENGTH),
                x = it.x.toPlace(),
                y = it.y.toPlace(),
                rotation = if (it.rotation.isFinite()) (it.rotation % 360).roundTo4() else 0.0,
                color = it.color.take(COLOR_LENGTH),
            )
        },
        lines = lines.take(PictureLayer.MAX_LINES).mapNotNull { line ->
            val count = minOf(line.points.size, numbersLeft) / 2 * 2
            numbersLeft -= count
            if (count < 4) null
            else PictureLine(color = line.color.take(COLOR_LENGTH), points = line.points.take(count).map { it.toPlace() })
        },
    )
}

/** Length of "#RRGGBB". */
private const val COLOR_LENGTH = 7

private fun Double.toPlace(): Double = if (isFinite()) coerceIn(0.0, 1.0).roundTo4() else 0.0

private fun Double.roundTo4(): Double = (this * 10_000).roundToInt() / 10_000.0

private fun String.toXml(): String = replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

private fun String.fromXml(): String = replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")

/**
 * The metadata blocks of this JPEG, up to where the picture itself starts. Stops at anything broken.
 * Keywords: jpeg, segment, marker, metadata, parse
 */
private fun ByteArray.jpegSegments(): List<JpegSegment> = buildList {
    var position = 2
    while (position + 4 <= this@jpegSegments.size && byteAt(position) == MARKER_START) {
        val marker = byteAt(position + 1)
        val length = (byteAt(position + 2) shl 8) or byteAt(position + 3)
        val end = position + 2 + length
        if (marker == MARKER_START_OF_SCAN || length < 2 || end > this@jpegSegments.size) break
        add(JpegSegment(marker, start = position, end = end))
        position = end
    }
}

private fun ByteArray.byteAt(index: Int): Int = this[index].toInt() and 0xFF

private fun ByteArray.isXmp(segment: JpegSegment): Boolean = hasContentStart(segment, XMP_HEADER)

/**
 * Whether [segment] is an APP1 block starting with [header]: EXIF and XMP share that marker.
 * Keywords: jpeg, segment, exif, xmp, header, check
 */
private fun ByteArray.hasContentStart(segment: JpegSegment, header: ByteArray): Boolean =
    segment.marker == MARKER_APP1 && segment.end - segment.contentStart >= header.size &&
        header.indices.all { this[segment.contentStart + it] == header[it] }

private fun ByteArray.xmpText(segment: JpegSegment): String =
    decodeToString(segment.contentStart + XMP_HEADER.size, segment.end)
