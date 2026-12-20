package org.lerchenflo.schneaggchatv3mp.sharedUi.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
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

/** Whose an event is, which picks its letter's color on a [MapMarkerLook.Glyph] map. */
enum class EventLetterKind { OWN, JOINED, OTHER }

/**
 * The big letter of an event: the first letter or digit of its creator's name, of its [title] when
 * the creator is unknown ([creatorName] null), "?" when neither has one.
 */
fun eventLetter(creatorName: String?, title: String): String =
    (creatorName?.firstLetterOrDigit() ?: title.firstLetterOrDigit())?.uppercaseChar()?.toString() ?: "?"

private fun String.firstLetterOrDigit(): Char? = firstOrNull { it.isLetterOrDigit() }

/**
 * The event pin of a [MapMarkerLook.Glyph] map: a big bold [letter] with a rim and no background,
 * colored by [kind] from [look]; own and joined events are drawn bigger,
 * an [isDismissed] one is nearly invisible. Same layer and feature id `event-<eventId>` as [EventMarkerLayer].
 */
@Composable
@MaplibreComposable
fun EventLetterMarkerLayer(
    eventId: String,
    position: Position,
    letter: String,
    kind: EventLetterKind,
    look: MapMarkerLook.Glyph,
    isDismissed: Boolean = false,
    onClick: FeaturesClickHandler? = null,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val color = when (kind) {
        EventLetterKind.OWN -> look.ownEventColor
        EventLetterKind.JOINED -> look.joinedEventColor
        EventLetterKind.OTHER -> look.otherEventColor
    }
    val fontSize = if (kind == EventLetterKind.OTHER) 22.sp else 28.sp
    val letterIcon = remember(letter, color, look.outlineColor, fontSize, density) {
        outlinedLetterIcon(letter, textMeasurer, color, look.outlineColor, density, fontSize)
    }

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
            iconImage = image(letterIcon),
            iconOpacity = const(if (isDismissed) DISMISSED_EVENT_OPACITY else 1f),
            iconAllowOverlap = const(true),
        )
    }
}

/** [letter] in bold [color] with an [outlineColor] rim of [outlineWidth], on a transparent bitmap. */
private fun outlinedLetterIcon(
    letter: String,
    textMeasurer: TextMeasurer,
    color: Color,
    outlineColor: Color,
    density: Density,
    fontSize: TextUnit,
    outlineWidth: Dp = 2.dp,
): ImageBitmap {
    val layout = textMeasurer.measure(
        text = AnnotatedString(letter),
        style = TextStyle(fontSize = fontSize, fontWeight = FontWeight.Black),
        density = density,
    )
    val outlinePx = with(density) { outlineWidth.toPx() }
    val widthPx = ceil(layout.size.width + 2 * outlinePx).toInt().coerceAtLeast(1)
    val heightPx = ceil(layout.size.height + 2 * outlinePx).toInt().coerceAtLeast(1)

    val result = ImageBitmap(width = widthPx, height = heightPx, config = ImageBitmapConfig.Argb8888, hasAlpha = true)
    CanvasDrawScope().draw(
        density = density,
        layoutDirection = LayoutDirection.Ltr,
        canvas = Canvas(result),
        size = Size(widthPx.toFloat(), heightPx.toFloat()),
    ) {
        val topLeft = Offset(outlinePx, outlinePx)
        // Rim first (a stroke twice the rim width, half of it hidden under the fill), then the letter.
        // Fill must be passed: without a drawStyle the text paint keeps the previous Stroke (Android),
        // so the letter would come out hollow.
        drawText(layout, color = outlineColor, topLeft = topLeft, drawStyle = Stroke(width = outlinePx * 2, join = StrokeJoin.Round))
        drawText(layout, color = color, topLeft = topLeft, drawStyle = Fill)
    }
    return result
}
