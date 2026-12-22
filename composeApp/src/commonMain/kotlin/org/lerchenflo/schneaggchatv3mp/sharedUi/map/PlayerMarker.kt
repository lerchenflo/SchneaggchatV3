package org.lerchenflo.schneaggchatv3mp.sharedUi.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import org.koin.compose.koinInject
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.readStoredBitmap
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.image
import org.maplibre.compose.expressions.value.SymbolAnchor
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.util.MaplibreComposable
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Point

// A player on a game map: the picture with the name and one detail line (score, distance) in the
// pill under it, the look of the Schneaggmap user marker without online state.

private val PLAYER_PICTURE_SIZE = 40.dp

/** What a player's marker shows; a blank [storedPicture] (hidden or missing) shows the placeholder. */
data class PlayerMarkerData(val name: String, val detail: String, val storedPicture: String)

/**
 * The marker of every player in [players], drawn off the composition (file read and bitmap drawing)
 * and again only when a player's data changes.
 */
@Composable
fun <K> rememberPlayerMarkers(
    players: Map<K, PlayerMarkerData>,
    placeholder: ImageBitmap,
    pictureSize: Dp = PLAYER_PICTURE_SIZE,
): Map<K, MarkerIcon> {
    val style = rememberUserMarkerStyle()
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val pictureManager = koinInject<PictureManager>()

    var markers by remember { mutableStateOf<Map<K, MarkerIcon>>(emptyMap()) }
    LaunchedEffect(players, placeholder, style, pictureSize) {
        markers = withContext(Dispatchers.Default) {
            players.mapValues { (_, player) ->
                val picture = pictureManager.readStoredBitmap(player.storedPicture) ?: placeholder
                drawPlayerMarker(picture, player, style, textMeasurer, density, pictureSize)
            }
        }
    }
    return markers
}

/** Only the picture of every player, in [size]: [storedPictures] like [PlayerMarkerData.storedPicture]. */
@Composable
fun <K> rememberPlayerPictures(storedPictures: Map<K, String>, placeholder: ImageBitmap, size: Dp): Map<K, MarkerIcon> {
    val density = LocalDensity.current
    val pictureManager = koinInject<PictureManager>()

    var pictures by remember { mutableStateOf<Map<K, MarkerIcon>>(emptyMap()) }
    LaunchedEffect(storedPictures, placeholder, density, size) {
        pictures = withContext(Dispatchers.Default) {
            storedPictures.mapValues { (_, storedPicture) ->
                val picture = pictureManager.readStoredBitmap(storedPicture) ?: placeholder
                MarkerIcon(bitmap = scaleMarkerIcon(picture, density, size), size = DpSize(size, size))
            }
        }
    }
    return pictures
}

/** A placeholder picture in the marker's picture size, drawn by [drawSymbol]. */
fun drawPlaceholderPicture(density: Density, drawSymbol: DrawScope.() -> Unit): ImageBitmap {
    val sizePx = with(density) { PLAYER_PICTURE_SIZE.roundToPx() }
    val bitmap = ImageBitmap(sizePx, sizePx, ImageBitmapConfig.Argb8888, hasAlpha = true)
    val size = Size(sizePx.toFloat(), sizePx.toFloat())
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bitmap), size, drawSymbol)
    return bitmap
}

/** The app's avatar placeholder ([painter] from `rememberProfilePicturePlaceholder`) as a marker picture. */
fun drawPlaceholderPicture(density: Density, painter: Painter): ImageBitmap =
    drawPlaceholderPicture(density) { with(painter) { draw(size) } }

/**
 * One [marker] at [position] in its own layer [layerId]; [onClick] null lets taps through to the map.
 * [anchor] and [offset] say which spot of the marker is on the position, by default its middle.
 */
@Composable
@MaplibreComposable
fun PlayerMarkerLayer(
    layerId: String,
    position: LatLong,
    marker: MarkerIcon,
    onClick: (() -> Unit)? = null,
    anchor: SymbolAnchor = SymbolAnchor.Center,
    offset: DpOffset = DpOffset.Zero,
) {
    safeAdd(layerId = layerId) {
        val source = rememberGeoJsonSource(
            data = GeoJsonData.Features(
                FeatureCollection(
                    features = listOf(Feature(geometry = Point(position.toPosition()), properties = buildJsonObject {}))
                )
            )
        )
        SymbolLayer(
            id = layerId,
            source = source,
            onClick = onClick?.let { click ->
                {
                    click()
                    ClickResult.Consume
                }
            },
            iconImage = image(BitmapPainter(marker.bitmap), size = marker.size),
            iconAnchor = const(anchor),
            iconOffset = const(offset),
            iconAllowOverlap = const(true),
        )
    }
}

private fun drawPlayerMarker(
    picture: ImageBitmap,
    player: PlayerMarkerData,
    style: UserMarkerStyle,
    textMeasurer: TextMeasurer,
    density: Density,
    pictureSize: Dp,
): MarkerIcon {
    val bitmap = mergeProfilePictureWithStatusText(
        profilePicture = picture,
        username = player.name,
        statusText = player.detail,
        locationText = null,
        locationPin = style.locationPin,
        backgroundColor = style.pillColor,
        nameColor = style.offlineColor,
        statusColor = style.onlineColor,
        textMeasurer = textMeasurer,
        density = density,
        pictureSize = pictureSize,
        heading = null,
        speed = null,
        headingIndicatorColor = style.headingColor,
    )
    val size = with(density) { DpSize(bitmap.width.toDp(), bitmap.height.toDp()) }
    return MarkerIcon(bitmap = bitmap, size = size)
}
