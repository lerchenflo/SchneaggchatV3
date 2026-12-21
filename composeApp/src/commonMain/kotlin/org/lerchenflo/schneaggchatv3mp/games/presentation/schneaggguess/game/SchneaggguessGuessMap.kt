package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.buildJsonObject
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPlayedRound
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector.toMapOutline
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.BaseMap
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.RegionOutlineLayers
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.fitCameraTo
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.rememberBaseMapState
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.toPosition
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.util.MaplibreComposable
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.LineString
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position

private val WORLD_CAMERA = CameraPosition(center = Position(longitude = 0.0, latitude = 20.0), zoom = 0.5)

private val MARKER_RADIUS = 7.dp

/**
 * The map a guess is placed on: the played region's outline (the World has none) and the
 * [pendingGuess]. The own position is never shown, it would give the photo spot away.
 */
@Composable
fun SchneaggguessGuessMap(
    mapStyle: MapStyleSetting,
    region: SchneaggguessRegion,
    pendingGuess: LatLong?,
    onMapClick: (LatLong) -> Unit,
    modifier: Modifier = Modifier,
) {
    val outlineColor = MaterialTheme.colorScheme.primary
    val baseMapState = rememberBaseMapState(
        mapStyle = mapStyle,
        locationPermissionGranted = false,
        initialCamera = WORLD_CAMERA,
    ) { _, _, _ ->
        RegionOutlineLayers(
            outlines = listOfNotNull(region.toMapOutline(outlineColor)),
            selected = null,
            layerIdPrefix = "schneaggguess-guess-area",
        )
        GuessMarkers(spots = listOf(RoundSpots(guess = pendingGuess, actual = null)))
    }

    LaunchedEffect(region.id) {
        region.outline?.let { outline -> baseMapState.mapState.fitCameraTo(outline.flatMap { it.border }, animate = false) }
    }

    BaseMap(state = baseMapState, modifier = modifier, onMapClick = onMapClick)
}

/** Played rounds (one after a round, all at the end): each guess, its photo spot and the line between them. */
@Composable
fun SchneaggguessResultMap(
    mapStyle: MapStyleSetting,
    rounds: List<SchneaggguessPlayedRound>,
    modifier: Modifier = Modifier,
) {
    val spots = remember(rounds) { rounds.map { RoundSpots(guess = it.guess.position, actual = it.photo.position) } }
    val baseMapState = rememberBaseMapState(
        mapStyle = mapStyle,
        locationPermissionGranted = false,
        initialCamera = rounds.firstOrNull()
            ?.let { CameraPosition(center = it.photo.position.toPosition(), zoom = 12.0) }
            ?: WORLD_CAMERA,
    ) { _, _, _ ->
        GuessMarkers(spots = spots)
    }

    LaunchedEffect(spots) {
        baseMapState.mapState.fitCameraTo(spots.flatMap { listOfNotNull(it.guess, it.actual) }, animate = false)
    }

    BaseMap(state = baseMapState, modifier = modifier)
}

private data class RoundSpots(val guess: LatLong?, val actual: LatLong?)

/** Every source always exists (empty when there is nothing to draw), so none is removed and added again. */
@Composable
@MaplibreComposable
private fun GuessMarkers(spots: List<RoundSpots>) {
    val scheme = MaterialTheme.colorScheme
    LineLayer(
        id = "schneaggguess-distance-line",
        source = rememberGeoJsonSource(data = lineData(spots)),
        color = const(scheme.onSurface),
        width = const(2.dp),
        dasharray = const(listOf<Number>(2, 1.5)),
    )
    CircleLayer(
        id = "schneaggguess-actual-spot",
        source = rememberGeoJsonSource(data = pointData(spots.mapNotNull { it.actual })),
        color = const(scheme.tertiary),
        radius = const(MARKER_RADIUS),
        strokeColor = const(scheme.onTertiary),
        strokeWidth = const(2.dp),
    )
    CircleLayer(
        id = "schneaggguess-guess",
        source = rememberGeoJsonSource(data = pointData(spots.mapNotNull { it.guess })),
        color = const(scheme.primary),
        radius = const(MARKER_RADIUS),
        strokeColor = const(scheme.onPrimary),
        strokeWidth = const(2.dp),
    )
}

private fun pointData(points: List<LatLong>) = GeoJsonData.Features(
    FeatureCollection(
        features = points.map {
            Feature(geometry = Point(it.toPosition()), properties = buildJsonObject {})
        }
    )
)

private fun lineData(spots: List<RoundSpots>) = GeoJsonData.Features(
    FeatureCollection(
        features = spots.mapNotNull { (guess, actual) ->
            if (guess == null || actual == null) return@mapNotNull null
            Feature(geometry = LineString(listOf(guess.toPosition(), actual.toPosition())), properties = buildJsonObject {})
        }
    )
)
