package org.lerchenflo.schneaggchatv3mp.sharedUi.picture

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.io.Buffer
import kotlinx.io.files.Path as FilePath
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import org.koin.compose.koinInject
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureLayer
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureLine
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureText
import org.lerchenflo.schneaggchatv3mp.utilities.media.readPictureLayer

// Sizes as a part of the picture's width, so the layer looks the same on every screen
private const val TEXT_SIZE = 0.07f
private const val TEXT_MAX_WIDTH = 0.9f
private const val LINE_WIDTH = 0.012f

/** The layer sits in front of the pixels, behind at most two metadata blocks of 64 KB. */
private const val LAYER_READ_BYTES = 256L * 1024

/**
 * The texts and drawings in the file of [storedPicture] (as kept in the database), null without any and
 * while it is being read.
 * Keywords: picture, layer, text, drawing, read, stored, remember
 */
@Composable
fun rememberStoredPictureLayer(storedPicture: String?): PictureLayer? {
    if (storedPicture.isNullOrBlank() || LocalInspectionMode.current) return null
    val pictureManager = koinInject<PictureManager>()
    val layer by produceState<PictureLayer?>(initialValue = null, storedPicture) {
        value = withContext(Dispatchers.Default) { pictureManager.readStoredLayer(storedPicture) }
    }
    return layer
}

/**
 * Reads only the start of the file, where the metadata is. Null when it can't be read.
 * Keywords: picture, layer, file, read, metadata
 */
private fun PictureManager.readStoredLayer(storedPicture: String): PictureLayer? = runCatching {
    SystemFileSystem.source(FilePath(path(storedPicture))).use { file ->
        val start = Buffer()
        while (start.size < LAYER_READ_BYTES) {
            if (file.readAtMostTo(start, LAYER_READ_BYTES - start.size) == -1L) break
        }
        start.readByteArray().readPictureLayer()
    }
}.getOrNull()

/**
 * Draws [layer] over a picture that is shown with `ContentScale.Fit` in the same bounds as this view. Nothing of
 * it shows outside the picture: the layer can come from somebody else.
 * [pictureSize]: the picture's own size, only its proportions count.
 * Keywords: picture, layer, text, drawing, overlay, draw
 */
@Composable
fun PictureLayerView(
    layer: PictureLayer,
    pictureSize: Size,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    Canvas(modifier = modifier) {
        val picture = fittedPicture(pictureSize, size)
        clipRect(picture.left, picture.top, picture.right, picture.bottom) {
            layer.lines.forEach { drawPictureLine(it, picture) }
            layer.texts.forEach { drawPictureText(it, picture, textMeasurer) }
        }
    }
}

/**
 * Where a picture of [pictureSize] lies inside [bounds] with `ContentScale.Fit`. Empty for a picture
 * without a size.
 * Keywords: picture, fit, bounds, rect, scale, position
 */
fun fittedPicture(pictureSize: Size, bounds: Size): Rect {
    if (pictureSize.isEmpty()) return Rect.Zero
    val scale = minOf(bounds.width / pictureSize.width, bounds.height / pictureSize.height)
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

@Preview
@Composable
private fun PictureLayerViewPreview() {
    SchneaggchatTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
            PictureLayerView(
                layer = PictureLayer(
                    texts = listOf(
                        PictureText("Servus!", x = 0.5, y = 0.2, color = "#FFFFFF"),
                        PictureText("Look here", x = 0.5, y = 0.7, rotation = -20.0, color = "#FFD60A"),
                    ),
                    lines = listOf(PictureLine("#FF3B30", listOf(0.2, 0.4, 0.5, 0.5, 0.8, 0.4))),
                ),
                pictureSize = Size(3f, 4f),
                modifier = Modifier.size(300.dp, 400.dp),
            )
        }
    }
}
