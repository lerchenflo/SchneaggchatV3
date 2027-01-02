package org.lerchenflo.schneaggchatv3mp.utilities.media

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path as FilePath
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.readByteArray
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

// Sizes as a part of the picture's width, so the layer looks the same on every screen
private const val TEXT_SIZE = 0.07f
private const val TEXT_MAX_WIDTH = 0.9f
private const val LINE_WIDTH = 0.012f

/** JPEG quality (percent) of a saved picture with its texts and drawings painted in. */
internal const val PAINTED_JPEG_QUALITY = 95

/**
 * Hands [save] a copy of the picture file at [filePath] the way it is shown (user, 2027-01-02): its texts and
 * drawings painted into the pixels, or with [layerShown] false without them. They stay in the metadata both
 * times, marked so the app does not draw them again. A picture without any goes to [save] as it is.
 * The copy is deleted when [save] is done.
 * Keywords: save, gallery, picture, shown, painted, hidden, layer, copy, download
 */
@OptIn(ExperimentalUuidApi::class)
suspend fun PictureManager.saveAsShown(
    filePath: String,
    layerShown: Boolean = true,
    save: suspend (filePath: String) -> GallerySave,
): GallerySave {
    val photo = withContext(Dispatchers.Default) {
        runCatching { SystemFileSystem.source(FilePath(filePath)).buffered().use { it.readByteArray() } }.getOrNull()
    }
    val layer = photo?.readPictureLayer()?.takeIf { it.isDrawnOnTop } ?: return save(filePath)
    val shown = if (layerShown) paintedPicture(photo, layer) else photo.withPictureLayer(layer.copy(hidden = true))

    val copy = FilePath(SystemTemporaryDirectory, "${Uuid.random()}.jpg")
    return try {
        if (shown != null && writePhoto(shown, copy.toString())) save(copy.toString()) else GallerySave.FAILED
    } finally {
        SystemFileSystem.delete(copy, mustExist = false)
    }
}

/**
 * The JPEG [photo] with [layer] painted into its pixels and also kept in its metadata, like the rest of the
 * metadata. [photo] itself when [layer] is empty, null when it can't be painted.
 * Keywords: picture, layer, text, drawing, paint, burn in, pixels, jpeg
 */
suspend fun PictureManager.paintedPicture(photo: ByteArray, layer: PictureLayer): ByteArray? {
    if (layer.isEmpty) return photo
    return try {
        withContext(Dispatchers.Default) {
            repaintJpeg(photo) { picture, fonts -> picture.paintLayer(layer, fonts) }
                .withMetadataOf(photo)
                .withPictureLayer(layer.copy(painted = true))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) { // A huge photo can also run out of memory
        println("Picture layer: could not be painted into the picture: $e")
        null
    }
}

/**
 * Paints [layer] into the pixels of this picture.
 * Keywords: picture, layer, paint, bitmap, pixels, text, drawing
 */
private fun ImageBitmap.paintLayer(layer: PictureLayer, fonts: FontFamily.Resolver) {
    val size = Size(width.toFloat(), height.toFloat())
    val density = Density(1f)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(this), size) {
        drawPictureLayer(layer, Rect(Offset.Zero, size), TextMeasurer(fonts, LocaleList.current, density, LayoutDirection.Ltr))
    }
}

/**
 * Draws [layer] on a picture that lies at [picture], nothing of it outside.
 * Keywords: picture, layer, draw, text, drawing, clip
 */
internal fun DrawScope.drawPictureLayer(layer: PictureLayer, picture: Rect, textMeasurer: TextMeasurer) {
    clipRect(picture.left, picture.top, picture.right, picture.bottom) {
        layer.lines.forEach { drawPictureLine(it, picture) }
        layer.texts.forEach { drawPictureText(it, picture, textMeasurer) }
    }
}

/**
 * Where a picture of [pictureSize] lies inside [bounds] with `ContentScale.Fit`, or with [crop] outside of them
 * with `ContentScale.Crop`. Empty for a picture without a size.
 * Keywords: picture, fit, crop, bounds, rect, scale, position
 */
fun fittedPicture(pictureSize: Size, bounds: Size, crop: Boolean = false): Rect {
    if (pictureSize.isEmpty()) return Rect.Zero
    val scaleX = bounds.width / pictureSize.width
    val scaleY = bounds.height / pictureSize.height
    val scale = if (crop) maxOf(scaleX, scaleY) else minOf(scaleX, scaleY)
    val fitted = Size(pictureSize.width * scale, pictureSize.height * scale)
    return Rect(Offset((bounds.width - fitted.width) / 2, (bounds.height - fitted.height) / 2), fitted)
}

/**
 * Draws one line, [picture] is where the picture lies.
 * Keywords: line, drawing, stroke, path, draw
 */
private fun DrawScope.drawPictureLine(line: PictureLine, picture: Rect) {
    val path = Path()
    line.points.chunked(2).forEachIndexed { index, (x, y) ->
        val point = picture.placeOf(x, y)
        if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
    }
    drawPath(
        path = path,
        color = pictureColor(line.color),
        style = Stroke(width = picture.width * LINE_WIDTH, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

/**
 * Draws one text around its middle. Long texts wrap.
 * Keywords: text, draw, rotate, caption, picture
 */
private fun DrawScope.drawPictureText(text: PictureText, picture: Rect, textMeasurer: TextMeasurer) {
    if (picture.isEmpty) return
    val measured = measurePictureText(text, picture, textMeasurer)
    val middle = picture.placeOf(text.x, text.y)
    rotate(degrees = text.rotation.toFloat(), pivot = middle) {
        drawText(measured, topLeft = middle - Offset(measured.size.width / 2f, measured.size.height / 2f))
    }
}

/**
 * [text] as it is drawn on a picture that lies at [picture], with its size in pixels.
 * Keywords: text, measure, size, style, shadow, picture
 */
internal fun Density.measurePictureText(text: PictureText, picture: Rect, textMeasurer: TextMeasurer): TextLayoutResult {
    val color = pictureColor(text.color)
    val fontSize = picture.width * TEXT_SIZE
    return textMeasurer.measure(
        text = text.text,
        style = TextStyle(
            color = color,
            fontSize = fontSize.toSp(),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            shadow = Shadow(color = if (color.luminance() > 0.5f) Color.Black else Color.White, blurRadius = fontSize / 6),
        ),
        constraints = Constraints(maxWidth = (picture.width * TEXT_MAX_WIDTH).toInt().coerceAtLeast(1)),
    )
}

internal fun Rect.placeOf(x: Double, y: Double): Offset = Offset(left + x.toFloat() * width, top + y.toFloat() * height)

/**
 * The color of a "#RRGGBB" text, white when it can't be read: it comes from a file of somebody else.
 * Keywords: color, hex, parse, picture, layer
 */
internal fun pictureColor(hex: String): Color =
    hex.removePrefix("#").takeIf { it.length == 6 }?.toIntOrNull(16)?.let { Color(0xFF000000.toInt() or it) } ?: Color.White
