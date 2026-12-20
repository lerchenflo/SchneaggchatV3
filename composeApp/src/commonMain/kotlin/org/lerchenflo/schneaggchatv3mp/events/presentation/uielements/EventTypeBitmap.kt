package org.lerchenflo.schneaggchatv3mp.events.presentation.uielements

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.events.domain.EventCategories

/**
 * Renders the Material icon of the category [categoryId] onto a disc in the category's color, so it can be sent as an
 * event's group profile picture at creation time - there is no dedicated artwork per event type.
 */
@Composable
fun rememberEventTypeIconBitmap(categoryId: String, sizePx: Int = 512): ImageBitmap {
    val painter = rememberVectorPainter(EventCategories.icon(categoryId))
    // The same for everyone in the group, so not from the creator's theme
    val background = EventCategories.tileColor(categoryId)
    val tint = EventCategories.onTileColor

    return remember(categoryId, background, tint, sizePx) {
        val bitmap = ImageBitmap(sizePx, sizePx, ImageBitmapConfig.Argb8888, hasAlpha = true)
        val size = Size(sizePx.toFloat(), sizePx.toFloat())
        val iconSize = size * 0.6f
        val iconOffset = Offset((size.width - iconSize.width) / 2f, (size.height - iconSize.height) / 2f)

        CanvasDrawScope().draw(
            density = Density(1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = Canvas(bitmap),
            size = size,
        ) {
            drawCircle(color = background, radius = size.minDimension / 2f)
            translate(left = iconOffset.x, top = iconOffset.y) {
                with(painter) {
                    draw(size = iconSize, colorFilter = ColorFilter.tint(tint))
                }
            }
        }

        bitmap
    }
}

/** The category's icon on a rounded tile in its color, like the event's pin on the map. */
@Composable
fun EventCategoryTile(categoryId: String, size: Dp, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .background(EventCategories.tileColor(categoryId), RoundedCornerShape(percent = 28))
    ) {
        Icon(
            imageVector = EventCategories.icon(categoryId),
            // Decoration: the category's name or the event's title stands next to it
            contentDescription = null,
            tint = EventCategories.onTileColor,
            modifier = Modifier.size(size * 0.55f)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EventCategoryTilePreview() {
    SchneaggchatTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
            listOf("music", "food", "outdoor", "sport", "games", "media", "trip", "other").forEach { categoryId ->
                EventCategoryTile(categoryId = categoryId, size = 48.dp)
            }
        }
    }
}
