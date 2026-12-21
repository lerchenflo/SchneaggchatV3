package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.MarkerIcon
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.UserMarkerStyle
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.mergeProfilePictureWithStatusText
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.rememberUserMarkerStyle
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.safeAdd
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.readStoredBitmap
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import org.lerchenflo.schneaggchatv3mp.utilities.geo.labelPoint
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.image
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.util.MaplibreComposable
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_total_points

private val KING_PICTURE_SIZE = 40.dp

/** What a king's marker shows: name and best score in the pill, the stored picture (blank = crown). */
private data class KingMarkerData(val name: String, val scoreText: String, val storedPicture: String)

/** Crown colours of a king without a picture, a theme pair. */
private data class CrownColors(val crown: Color, val background: Color)

/**
 * The marker of every king by region id (plan decisions 63-65), drawn off the composition (file read
 * and bitmap drawing) and again only when a king's name, score or picture changes.
 */
@Composable
fun rememberKingMarkers(kings: Map<String, SchneaggguessKing>): Map<String, MarkerIcon> {
    val style = rememberUserMarkerStyle()
    val crownColors = CrownColors(
        crown = MaterialTheme.colorScheme.onPrimaryContainer,
        background = MaterialTheme.colorScheme.primaryContainer,
    )
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val pictureManager = koinInject<PictureManager>()
    val markerData = kings.mapValues { (_, king) ->
        KingMarkerData(
            name = king.identity.name.text(),
            scoreText = stringResource(Res.string.schneaggguess_total_points, king.bestScore),
            storedPicture = king.identity.profilePictureUrl,
        )
    }

    var markers by remember { mutableStateOf<Map<String, MarkerIcon>>(emptyMap()) }
    LaunchedEffect(markerData, style, crownColors) {
        markers = withContext(Dispatchers.Default) {
            markerData.mapValues { (_, data) ->
                val picture = pictureManager.readStoredBitmap(data.storedPicture)
                    ?: drawCrownPicture(crownColors, density)
                drawKingMarker(picture, data, style, textMeasurer, density)
            }
        }
    }
    return markers
}

/** A king's marker on the point inside each region of [regions] that has one in [markers]; a tap opens the region. */
@Composable
@MaplibreComposable
fun KingMarkerLayers(
    regions: List<SchneaggguessRegion>,
    markers: Map<String, MarkerIcon>,
    onClick: (regionId: String) -> Unit,
) {
    regions.forEach { region ->
        key(region.id) {
            val position = remember(region.outline) { region.outline?.labelPoint() }
            val marker = markers[region.id]
            if (position != null && marker != null) {
                KingMarkerLayer(
                    regionId = region.id,
                    position = Position(longitude = position.long, latitude = position.lat),
                    marker = marker,
                    onClick = onClick,
                )
            }
        }
    }
}

@Composable
@MaplibreComposable
private fun KingMarkerLayer(
    regionId: String,
    position: Position,
    marker: MarkerIcon,
    onClick: (regionId: String) -> Unit,
) {
    safeAdd(layerId = "schneaggguess-king-$regionId") {
        val source = rememberGeoJsonSource(
            data = GeoJsonData.Features(
                FeatureCollection(
                    features = listOf(
                        Feature(
                            geometry = Point(coordinates = position),
                            properties = buildJsonObject {},
                            id = JsonPrimitive(regionId),
                        )
                    )
                )
            )
        )
        SymbolLayer(
            id = "schneaggguess-king-$regionId",
            source = source,
            onClick = {
                onClick(regionId)
                ClickResult.Consume
            },
            iconImage = image(BitmapPainter(marker.bitmap), size = marker.size),
            iconAllowOverlap = const(true),
        )
    }
}

private fun drawKingMarker(
    picture: ImageBitmap,
    data: KingMarkerData,
    style: UserMarkerStyle,
    textMeasurer: TextMeasurer,
    density: Density,
): MarkerIcon {
    val bitmap = mergeProfilePictureWithStatusText(
        profilePicture = picture,
        username = data.name,
        statusText = data.scoreText,
        locationText = null,
        locationPin = style.locationPin,
        backgroundColor = style.pillColor,
        nameColor = style.offlineColor,
        statusColor = style.onlineColor,
        textMeasurer = textMeasurer,
        density = density,
        pictureSize = KING_PICTURE_SIZE,
        heading = null,
        speed = null,
        headingIndicatorColor = style.headingColor,
    )
    val size = with(density) { DpSize(bitmap.width.toDp(), bitmap.height.toDp()) }
    return MarkerIcon(bitmap = bitmap, size = size)
}

/** Stands in for a hidden or missing picture: a crown on a disc (plan decision 65). */
private fun drawCrownPicture(colors: CrownColors, density: Density): ImageBitmap {
    val sizePx = with(density) { KING_PICTURE_SIZE.roundToPx() }
    val bitmap = ImageBitmap(sizePx, sizePx, ImageBitmapConfig.Argb8888, hasAlpha = true)
    val size = Size(sizePx.toFloat(), sizePx.toFloat())
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bitmap), size) {
        drawCircle(colors.background)
        drawPath(crownPath(size), colors.crown)
        drawRect(colors.crown, topLeft = Offset(size.width * 0.24f, size.height * 0.70f), size = Size(size.width * 0.52f, size.height * 0.07f))
    }
    return bitmap
}

// Three points, the middle one highest, above a band
private fun crownPath(size: Size): Path = Path().apply {
    val w = size.width
    val h = size.height
    moveTo(w * 0.24f, h * 0.66f)
    lineTo(w * 0.20f, h * 0.34f)
    lineTo(w * 0.37f, h * 0.48f)
    lineTo(w * 0.50f, h * 0.26f)
    lineTo(w * 0.63f, h * 0.48f)
    lineTo(w * 0.80f, h * 0.34f)
    lineTo(w * 0.76f, h * 0.66f)
    close()
}
