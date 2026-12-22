package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.buildJsonObject
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPlayedRound
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector.toMapOutline
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.BaseMap
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.MarkerIcon
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.PlayerMarkerData
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.PlayerMarkerLayer
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.RegionOutlineLayers
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.drawPlaceholderPicture
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.fitCameraTo
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.rememberBaseMapState
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.rememberPlayerMarkers
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.toPosition
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberProfilePicturePlaceholder
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import org.lerchenflo.schneaggchatv3mp.utilities.geo.formatDistance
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
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_round_result

private val WORLD_CAMERA = CameraPosition(center = Position(longitude = 0.0, latitude = 20.0), zoom = 0.5)

private val MARKER_RADIUS = 7.dp

/** The small guess map shows the region big; the shared fit margin would leave it a dot (user, 2026-12-22). */
private val GUESS_MAP_FIT_PADDING = 4.dp

private val FRIEND_LINE_WIDTH = 1.dp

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
        region.outline?.let { outline ->
            baseMapState.mapState.fitCameraTo(outline.flatMap { it.border }, animate = false, padding = GUESS_MAP_FIT_PADDING)
        }
    }

    BaseMap(state = baseMapState, modifier = modifier, onMapClick = onMapClick)
}

/**
 * Played rounds (one after a round, all at the end): each guess, its photo spot and the line between
 * them, plus the [friendPins] of the daily (thinner lines, picture + name pill).
 */
@Composable
fun SchneaggguessResultMap(
    mapStyle: MapStyleSetting,
    rounds: List<SchneaggguessPlayedRound>,
    modifier: Modifier = Modifier,
    friendPins: List<SchneaggguessFriendPin> = emptyList(),
) {
    val spots = remember(rounds) { rounds.map { RoundSpots(guess = it.guess.position, actual = it.photo.position) } }
    val friendMarkers = rememberFriendMarkers(friendPins)
    val baseMapState = rememberBaseMapState(
        mapStyle = mapStyle,
        locationPermissionGranted = false,
        initialCamera = rounds.firstOrNull()
            ?.let { CameraPosition(center = it.photo.position.toPosition(), zoom = 12.0) }
            ?: WORLD_CAMERA,
    ) { _, _, _ ->
        FriendLines(pins = friendPins)
        GuessMarkers(spots = spots)
        FriendMarkerLayers(pins = friendPins, markers = friendMarkers)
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

@Composable
@MaplibreComposable
private fun FriendLines(pins: List<SchneaggguessFriendPin>) {
    LineLayer(
        id = "schneaggguess-friend-lines",
        source = rememberGeoJsonSource(data = lineData(pins.map { RoundSpots(guess = it.guess, actual = it.actual) })),
        color = const(MaterialTheme.colorScheme.secondary),
        width = const(FRIEND_LINE_WIDTH),
        dasharray = const(listOf<Number>(2, 1.5)),
    )
}

/** Friends without a visible picture show the app's avatar placeholder (plan decision 67). */
@Composable
private fun rememberFriendMarkers(pins: List<SchneaggguessFriendPin>): Map<String, MarkerIcon> {
    val density = LocalDensity.current
    val placeholderPainter = rememberProfilePicturePlaceholder()
    val placeholder = remember(placeholderPainter, density) { drawPlaceholderPicture(density, placeholderPainter) }
    val players = pins.associate { pin ->
        pin.markerKey to PlayerMarkerData(
            name = pin.friend.name.text(),
            detail = stringResource(Res.string.schneaggguess_round_result, formatDistance(pin.distanceMeters), pin.points),
            storedPicture = pin.friend.profilePictureUrl,
        )
    }
    return rememberPlayerMarkers(players, placeholder)
}

@Composable
@MaplibreComposable
private fun FriendMarkerLayers(pins: List<SchneaggguessFriendPin>, markers: Map<String, MarkerIcon>) {
    pins.forEach { pin ->
        key(pin.markerKey) {
            markers[pin.markerKey]?.let { marker ->
                PlayerMarkerLayer(layerId = "schneaggguess-friend-${pin.markerKey}", position = pin.guess, marker = marker)
            }
        }
    }
}

private val SchneaggguessFriendPin.markerKey: String get() = "$round-${friend.userId}"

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
