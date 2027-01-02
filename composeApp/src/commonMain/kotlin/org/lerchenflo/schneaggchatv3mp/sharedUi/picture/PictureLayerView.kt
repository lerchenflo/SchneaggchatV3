package org.lerchenflo.schneaggchatv3mp.sharedUi.picture

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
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
import org.lerchenflo.schneaggchatv3mp.utilities.media.drawPictureLayer
import org.lerchenflo.schneaggchatv3mp.utilities.media.fittedPicture
import org.lerchenflo.schneaggchatv3mp.utilities.media.readPictureLayer

/** The layer sits in front of the pixels, behind at most two metadata blocks of 64 KB. */
private const val LAYER_READ_BYTES = 256L * 1024

/**
 * The texts and drawings to draw over the file of [storedPicture] (as kept in the database). Null without any,
 * while it is being read, and when they are painted into the picture already or were hidden when it was saved.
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
        start.readByteArray().readPictureLayer()?.takeIf { it.isDrawnOnTop }
    }
}.getOrNull()

/**
 * Draws [layer] over a picture that is shown with `ContentScale.Fit` in the same bounds as this view. Nothing of
 * it shows outside the picture: the layer can come from somebody else.
 * [pictureSize]: the picture's own size, only its proportions count. [crop]: the picture is shown with
 * `ContentScale.Crop` instead.
 * Keywords: picture, layer, text, drawing, overlay, draw
 */
@Composable
fun PictureLayerView(
    layer: PictureLayer,
    pictureSize: Size,
    modifier: Modifier = Modifier,
    crop: Boolean = false,
) {
    val textMeasurer = rememberTextMeasurer()
    Canvas(modifier = modifier) {
        drawPictureLayer(layer, fittedPicture(pictureSize, size, crop), textMeasurer)
    }
}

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
