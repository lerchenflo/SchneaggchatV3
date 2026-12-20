package org.lerchenflo.schneaggchatv3mp.sharedUi.map

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.app.theme.warningColors
import org.lerchenflo.schneaggchatv3mp.events.domain.EventCategories
import org.lerchenflo.schneaggchatv3mp.events.domain.EventParticipationStatus
import org.lerchenflo.schneaggchatv3mp.events.domain.icon
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.timeUntilText
import org.lerchenflo.schneaggchatv3mp.utilities.format.getCurrentTimeMillisLong
import org.lerchenflo.schneaggchatv3mp.utilities.format.rememberNowMillis
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.image
import org.maplibre.compose.layers.FeaturesClickHandler
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.util.MaplibreComposable
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position
import kotlin.math.ceil
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds

private val TILE_SIZE = 44.dp
private val TILE_CORNER = 14.dp
private val TILE_ICON_SIZE = 25.dp

/** Separates the tile and its badge from the map. */
private val RIM_WIDTH = 2.dp
private val BADGE_SIZE = 18.dp

/** How far the badge sticks out of the tile's top end corner. */
private val BADGE_OVERHANG = 5.dp

/** How far the time tag covers the tile's bottom edge. */
private val TAG_OVERLAP = 7.dp
private val TAG_PADDING = 6.dp
private val TAG_STYLE = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold)

/** How visible an event is that the own user marked as not interested. */
internal const val DISMISSED_EVENT_OPACITY = 0.25f

/**
 * The event pin of every map (see [rememberEventPinIcon]), with layer and feature id
 * `event-<eventId>`. An event the own user is not interested in is nearly invisible. [startDate] null
 * leaves out how soon it is, for a preview next to the event's dates. [onClick] gets the clicked
 * feature, whose id is [eventId].
 */
@Composable
@MaplibreComposable
fun EventMarkerLayer(
    eventId: String,
    position: Position,
    categoryId: String,
    ownStatus: EventParticipationStatus?,
    startDate: Long? = null,
    onClick: FeaturesClickHandler? = null,
) {
    val pinIcon = rememberEventPinIcon(categoryId, ownStatus, startDate)

    safeAdd(layerId = "event-$eventId") {
        val source = rememberGeoJsonSource(
            data = GeoJsonData.Features(
                FeatureCollection(
                    features = listOf(
                        Feature(
                            geometry = Point(coordinates = position),
                            properties = buildJsonObject { put("type", JsonPrimitive("event")) },
                            id = JsonPrimitive(eventId),
                        )
                    )
                )
            )
        )

        SymbolLayer(
            id = "event-$eventId",
            source = source,
            onClick = onClick,
            iconImage = image(pinIcon),
            iconOpacity = const(if (ownStatus == EventParticipationStatus.DISMISSED) DISMISSED_EVENT_OPACITY else 1f),
            iconAllowOverlap = const(true),
        )
    }
}

/**
 * The event pin's picture: the category's icon on a rounded tile in the category's color, centered, so
 * the tile's middle is the event's position. [ownStatus] shows the own answer:
 * - going: a tick badge
 * - maybe: the tile turned inside out (white, with the category's color as icon and dashed edge) and a
 *   "?" badge, so it looks like it is not settled yet
 * - anything else: just the tile
 *
 * With a [startDate] a tag under the tile says how soon the event is, see [tagColors].
 */
@Composable
private fun rememberEventPinIcon(
    categoryId: String,
    ownStatus: EventParticipationStatus?,
    startDate: Long?,
): ImageBitmap {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val icon = rememberVectorPainter(EventCategories.icon(categoryId))
    val tick = rememberVectorPainter(EventParticipationStatus.ACCEPTED.icon())
    val questionMark = rememberVectorPainter(EventParticipationStatus.MAYBE.icon())
    val rimColor = MaterialTheme.colorScheme.surface
    val tickColor = MaterialTheme.colorScheme.primary
    val nowMillis = rememberNowMillis()
    val tagText = startDate?.let { timeUntilText(startMillis = it, nowMillis = nowMillis) }
    val tagColors = startDate?.let { tagColors(untilStart = (it - nowMillis).milliseconds) }

    return remember(categoryId, ownStatus, tagText, tagColors, rimColor, tickColor, density) {
        val tileColor = EventCategories.tileColor(categoryId)
        val onTileColor = EventCategories.onTileColor
        val isMaybe = ownStatus == EventParticipationStatus.MAYBE

        val tagLayout = tagText?.let { textMeasurer.measure(AnnotatedString(it), style = TAG_STYLE, density = density) }

        drawPinBitmap(density, tagLayout) {
            drawTile(
                icon = icon,
                tileColor = if (isMaybe) onTileColor else tileColor,
                iconColor = if (isMaybe) tileColor else onTileColor,
                rimColor = rimColor,
                dashedEdge = isMaybe,
            )
            when (ownStatus) {
                // The tick is cut out of its circle, so the disc behind it shows through
                EventParticipationStatus.ACCEPTED -> drawBadge(tick, discColor = rimColor, iconColor = tickColor, iconSize = BADGE_SIZE, rimColor = rimColor)
                EventParticipationStatus.MAYBE -> drawBadge(questionMark, discColor = tileColor, iconColor = onTileColor, iconSize = 13.dp, rimColor = rimColor)
                else -> Unit
            }
            if (tagLayout != null && tagColors != null) drawTag(tagLayout, tagColors, rimColor)
        }
    }
}

private data class TagColors(val background: Color, val text: Color)

/** Amber in the last 24 hours before the start, the primary color while the event is running. */
@Composable
private fun tagColors(untilStart: Duration): TagColors = when {
    untilStart <= Duration.ZERO -> TagColors(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
    untilStart <= 24.hours -> TagColors(MaterialTheme.warningColors.warning, MaterialTheme.warningColors.onWarning)
    else -> TagColors(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface)
}

/**
 * A transparent bitmap with the same room on opposite sides of the tile, so its middle is the tile's
 * middle: for the rim and the badge, and for the time tag [tagLayout] under the tile.
 */
private fun drawPinBitmap(density: Density, tagLayout: TextLayoutResult?, draw: DrawScope.() -> Unit): ImageBitmap {
    val size = with(density) {
        val tileWithBadge = (TILE_SIZE + (BADGE_OVERHANG + RIM_WIDTH) * 2).toPx()
        val tagWidth = tagLayout?.let { it.size.width + ((TAG_PADDING + RIM_WIDTH) * 2).toPx() } ?: 0f
        val tileWithTag = tagLayout?.let { TILE_SIZE.toPx() + (it.size.height + (RIM_WIDTH - TAG_OVERLAP).toPx()) * 2 } ?: 0f
        Size(width = ceil(maxOf(tileWithBadge, tagWidth)), height = ceil(maxOf(tileWithBadge, tileWithTag)))
    }
    val result = ImageBitmap(width = size.width.toInt(), height = size.height.toInt(), config = ImageBitmapConfig.Argb8888, hasAlpha = true)
    CanvasDrawScope().draw(
        density = density,
        layoutDirection = LayoutDirection.Ltr,
        canvas = Canvas(result),
        size = size,
        block = draw,
    )
    return result
}

private fun DrawScope.drawTile(icon: Painter, tileColor: Color, iconColor: Color, rimColor: Color, dashedEdge: Boolean) {
    drawCenteredRoundRect(rimColor, size = TILE_SIZE + RIM_WIDTH * 2, corner = TILE_CORNER + RIM_WIDTH)
    drawCenteredRoundRect(tileColor, size = TILE_SIZE, corner = TILE_CORNER)
    if (dashedEdge) {
        val edgeWidth = 2.5.dp
        drawCenteredRoundRect(
            color = iconColor,
            size = TILE_SIZE - edgeWidth,
            corner = TILE_CORNER - edgeWidth / 2,
            stroke = Stroke(
                width = edgeWidth.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
            ),
        )
    }
    drawIcon(icon, iconColor, center = center, iconSize = TILE_ICON_SIZE)
}

/** A round badge in the tile's top end corner, so the time tag under the tile stays free. */
private fun DrawScope.drawBadge(icon: Painter, discColor: Color, iconColor: Color, iconSize: Dp, rimColor: Color) {
    val offsetFromCenter = (TILE_SIZE / 2 + BADGE_OVERHANG - BADGE_SIZE / 2).toPx()
    val badgeCenter = center + Offset(offsetFromCenter, -offsetFromCenter)
    drawCircle(rimColor, radius = (BADGE_SIZE / 2 + RIM_WIDTH).toPx(), center = badgeCenter)
    drawCircle(discColor, radius = (BADGE_SIZE / 2).toPx(), center = badgeCenter)
    drawIcon(icon, iconColor, center = badgeCenter, iconSize = iconSize)
}

/** A pill with the text of [layout], centered on the tile's bottom edge. */
private fun DrawScope.drawTag(layout: TextLayoutResult, colors: TagColors, rimColor: Color) {
    val rim = RIM_WIDTH.toPx()
    val pill = Size(layout.size.width + (TAG_PADDING * 2).toPx(), layout.size.height.toFloat())
    val topLeft = Offset(center.x - pill.width / 2f, center.y + (TILE_SIZE / 2 - TAG_OVERLAP).toPx())
    drawRoundRect(
        color = rimColor,
        topLeft = topLeft - Offset(rim, rim),
        size = Size(pill.width + rim * 2, pill.height + rim * 2),
        cornerRadius = CornerRadius(pill.height / 2f + rim),
    )
    drawRoundRect(colors.background, topLeft = topLeft, size = pill, cornerRadius = CornerRadius(pill.height / 2f))
    drawText(layout, color = colors.text, topLeft = topLeft + Offset(TAG_PADDING.toPx(), 0f))
}

private fun DrawScope.drawCenteredRoundRect(color: Color, size: Dp, corner: Dp, stroke: Stroke? = null) {
    val sizePx = size.toPx()
    val topLeft = Offset(center.x - sizePx / 2f, center.y - sizePx / 2f)
    val cornerRadius = CornerRadius(corner.toPx())
    if (stroke == null) {
        drawRoundRect(color, topLeft = topLeft, size = Size(sizePx, sizePx), cornerRadius = cornerRadius)
    } else {
        drawRoundRect(color, topLeft = topLeft, size = Size(sizePx, sizePx), cornerRadius = cornerRadius, style = stroke)
    }
}

private fun DrawScope.drawIcon(icon: Painter, color: Color, center: Offset, iconSize: Dp) {
    val sizePx = iconSize.toPx()
    translate(left = center.x - sizePx / 2f, top = center.y - sizePx / 2f) {
        with(icon) { draw(Size(sizePx, sizePx), colorFilter = ColorFilter.tint(color)) }
    }
}

@Preview
@Composable
private fun EventPinIconPreview() {
    SchneaggchatTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp)
        ) {
            // One row per answer: none, going, maybe
            val now = getCurrentTimeMillisLong()
            val startDates = listOf(9.days, 24.hours, 3.hours, Duration.ZERO, null).map { it?.let { now + it.inWholeMilliseconds } }
            listOf(null, EventParticipationStatus.ACCEPTED, EventParticipationStatus.MAYBE).forEach { ownStatus ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf("music", "food", "outdoor", "games", "media").forEachIndexed { index, categoryId ->
                        Image(bitmap = rememberEventPinIcon(categoryId, ownStatus, startDates[index]), contentDescription = null)
                    }
                }
            }
        }
    }
}
