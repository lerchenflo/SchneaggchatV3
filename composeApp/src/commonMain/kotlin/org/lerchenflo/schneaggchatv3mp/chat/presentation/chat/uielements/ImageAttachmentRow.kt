package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.uielements

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.decodeToImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.StagedImage
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.PictureLayerView
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.picture_layer_hide
import schneaggchatv3mp.composeapp.generated.resources.picture_layer_show
import schneaggchatv3mp.composeapp.generated.resources.remove

/**
 * Horizontally scrollable row of image thumbnails staged for sending, each with a small "remove"
 * button in the top-end corner. An image that came with texts and drawings also has an eye button below it, which
 * decides whether they are sent.
 * Keywords: pictures, thumbnails, attached, staged, remove, layer, eye, toggle
 */
@Composable
fun ImageAttachmentRow(
    images: List<StagedImage>,
    onToggleLayer: (StagedImage) -> Unit,
    onRemoveImage: (StagedImage) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        images.forEach { image ->
            key(image.compressed) {
                val thumbnail = remember(image.compressed) { image.compressed.decodeToImageBitmap() }

                Box(
                    modifier = Modifier
                        .size(80.dp) // fixed thumbnail size
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
                ) {
                    Image(
                        painter = BitmapPainter(thumbnail),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (image.layer != null) {
                        if (image.layerShown) {
                            PictureLayerView(
                                layer = image.layer,
                                pictureSize = Size(thumbnail.width.toFloat(), thumbnail.height.toFloat()),
                                crop = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        // The same icons as in the viewer: what a tap does
                        ThumbnailButton(
                            icon = if (image.layerShown) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = stringResource(
                                if (image.layerShown) Res.string.picture_layer_hide else Res.string.picture_layer_show
                            ),
                            onClick = { onToggleLayer(image) },
                            modifier = Modifier.align(Alignment.BottomEnd)
                        )
                    }
                    ThumbnailButton(
                        icon = Icons.Default.Close,
                        contentDescription = stringResource(Res.string.remove),
                        onClick = { onRemoveImage(image) },
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
            }
        }
    }
}

/**
 * A small round button in a corner of a thumbnail.
 * Keywords: button, icon, small, round, thumbnail, corner
 */
@Composable
private fun ThumbnailButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .padding(2.dp)
            .size(20.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Preview
@Composable
private fun ThumbnailButtonPreview() {
    SchneaggchatTheme {
        ThumbnailButton(icon = Icons.Default.Visibility, contentDescription = "", onClick = {})
    }
}
