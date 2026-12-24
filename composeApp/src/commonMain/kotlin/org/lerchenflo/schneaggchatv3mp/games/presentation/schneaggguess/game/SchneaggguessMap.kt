package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPlayedRound
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector.toMapOutline
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.BaseMap
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.BaseMapState
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.MarkerIcon
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.PlayerMarkerData
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.PlayerMarkerLayer
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.RegionOutlineLayers
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.drawPlaceholderPicture
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.fitCameraTo
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.inlineMapUiOptions
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.rememberBaseMapState
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.rememberPlayerMarkers
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.rememberPlayerPictures
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.toPosition
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberProfilePicturePlaceholder
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import org.lerchenflo.schneaggchatv3mp.utilities.geo.formatDistance
import org.maplibre.compose.camera.CameraAnimation
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.image
import org.maplibre.compose.expressions.value.LineCap
import org.maplibre.compose.expressions.value.SymbolAnchor
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.map.CameraConstraints
import org.maplibre.compose.map.MapEvent
import org.maplibre.compose.map.MapState
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.util.DpPadding
import org.maplibre.compose.util.MaplibreComposable
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.LineString
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_pin_choosing
import schneaggchatv3mp.composeapp.generated.resources.live_pin_guessed
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_total_points

private val WORLD_CAMERA = CameraPosition(center = Position(longitude = 0.0, latitude = 20.0), zoom = 0.5)

/** The small guess map shows the region big; the shared fit margin would leave it a dot (user, 2026-12-22). */
private val GUESS_FIT_PADDING = DpPadding(4.dp, 4.dp, 4.dp, 4.dp)

/** Space on each side of a result as part of the map, so the line takes up half of it (user, 2026-12-22). */
private const val RESULT_PADDING_FRACTION = 0.25f
private val RESULT_ZOOM_DURATION = 1200.milliseconds

/** Closer than other maps, or the line of a guess only a few metres off would stay short. */
private val GUESS_MAP_CONSTRAINTS = CameraConstraints { maxZoom = 22.0 }

/** The map shows after this even without a word from the library. */
private val FIRST_FRAME_TIMEOUT = 1500.milliseconds

/** Zoom levels and degrees. */
private const val SAME_VIEW_TOLERANCE = 0.001

private val OWN_LINE_WIDTH = 4.dp

private val PLAYER_LINE_WIDTH = 1.dp

/** Up to 50 players per round, so only a small picture; a tap shows name and points (plan decision 100). */
private val PLAYER_PIN_SIZE = 28.dp

/** How far the edge of the own line and the players' lines reaches out on each side. */
private val LINE_EDGE_WIDTH = 1.5.dp
private val PLAYER_LINE_EDGE_WIDTH = 1.dp

/** Dash and gap, in line widths. */
private val DASHES = listOf<Number>(2, 1.5)

/**
 * What the map of a round shows: the [region] to guess in (its outline, the World has none) with the
 * [pendingGuess], or, once [rounds] were played, each guess, its photo spot and the line between
 * them plus the [playerPins] of the daily. A live round shows its [actualSpot] and everyone's pins
 * also to who has no guess of their own.
 */
data class SchneaggguessMapContent(
    val mapStyle: MapStyleSetting,
    val region: SchneaggguessRegion? = null,
    val pendingGuess: LatLong? = null,
    val rounds: List<SchneaggguessPlayedRound> = emptyList(),
    val playerPins: List<SchneaggguessPlayerPin> = emptyList(),
    /** Everyone's pin during a live round. */
    val livePins: List<SchneaggguessLivePin> = emptyList(),
    val actualSpot: LatLong? = null,
    val isGameOver: Boolean = false,
    /** The small map in the corner, which only opens the big one. */
    val isMini: Boolean = false,
) {
    val isResult: Boolean get() = rounds.isNotEmpty() || actualSpot != null
}

/** A place in the layout that shows the map, see [rememberSchneaggguessMap]. */
typealias SchneaggguessMapSlot = @Composable (content: SchneaggguessMapContent, modifier: Modifier) -> Unit

/**
 * The map for every step of a game: the same map keeps running from step to step, because starting
 * a new one takes long and the result came late (user, 2026-12-22). So it can be shown in one place
 * at a time only. Each place gets its own view of it: a view that moved between two places
 * (movableContentOf) stayed empty from the second round on (2026-12-24).
 */
@Composable
fun rememberSchneaggguessMap(onMapClick: (LatLong) -> Unit): SchneaggguessMapSlot {
    val currentOnMapClick by rememberUpdatedState(onMapClick)
    var shownContent by remember { mutableStateOf<SchneaggguessMapContent?>(null) }
    // Null until a place shows the map for the first time
    val runningMap by rememberUpdatedState(shownContent?.let { rememberRunningGuessMap(it) })
    return remember {
        { content, modifier ->
            SideEffect { shownContent = content }
            runningMap?.let { SchneaggguessMap(content = content, runningMap = it, onMapClick = { currentOnMapClick(it) }, modifier = modifier) }
        }
    }
}

/** What stays the same map in every place that shows it. */
private class RunningGuessMap(val baseMapState: BaseMapState, val closeOpenPin: () -> Unit)

/** The own position is never shown, it would give the photo spot away. */
@Composable
private fun rememberRunningGuessMap(content: SchneaggguessMapContent): RunningGuessMap {
    val outlineColor = MaterialTheme.colorScheme.primary
    val spots = remember(content.rounds, content.pendingGuess, content.actualSpot) { content.spots() }
    val icons = rememberGuessMarkerIcons()
    val distanceLabels = rememberDistanceLabels(spots.map { spot -> spot.distanceMeters?.let(::formatDistance).orEmpty() })
    var openPinKey by remember(content.rounds, content.actualSpot) { mutableStateOf<String?>(null) }
    val currentCloseOpenPin by rememberUpdatedState { openPinKey = null }
    val openPin = content.playerPins.find { it.markerKey == openPinKey }
    val livePinMarkers = rememberLivePinMarkers(content.livePins)
    val playerPinIcons = rememberPlayerPinIcons(pins = content.playerPins, openPin = openPin)
    val baseMapState = rememberBaseMapState(
        mapStyle = content.mapStyle,
        locationPermissionGranted = false,
        initialCamera = WORLD_CAMERA,
    ) { _, _, _ ->
        RegionOutlineLayers(
            outlines = listOfNotNull(content.region?.toMapOutline(outlineColor)),
            selected = null,
            layerIdPrefix = "schneaggguess-guess-area",
        )
        PlayerLines(pins = content.playerPins)
        GuessMarkers(spots = spots, icons = icons)
        DistanceLabelLayers(spots = spots, labels = distanceLabels)
        PlayerPinLayers(
            pins = content.playerPins,
            openPin = openPin,
            icons = playerPinIcons,
            onPinClick = { openPinKey = it.takeUnless { key -> key == openPinKey } },
        )
        LivePinLayers(pins = content.livePins, markers = livePinMarkers)
    }
    return remember(baseMapState) { RunningGuessMap(baseMapState = baseMapState, closeOpenPin = { currentCloseOpenPin() }) }
}

@Composable
private fun SchneaggguessMap(
    content: SchneaggguessMapContent,
    runningMap: RunningGuessMap,
    onMapClick: (LatLong) -> Unit,
    modifier: Modifier = Modifier,
) {
    val baseMapState = runningMap.baseMapState

    FitCameraEffect(content = content, mapState = baseMapState.mapState)

    // Two steps can share a place; a new view for each, one that was kept looked stretched on Android (2026-12-22)
    key(content.isResult, content.isGameOver) {
        BaseMap(
            state = baseMapState,
            modifier = modifier,
            cameraConstraints = GUESS_MAP_CONSTRAINTS,
            showZoomControls = !content.isMini,
            uiOptions = inlineMapUiOptions,
            onMapClick = { if (content.isResult) runningMap.closeOpenPin() else onMapClick(it) },
        ) {
            FirstFrameCover(mapState = baseMapState.mapState)
        }
    }
}

/** A new view is black on Android until the map has drawn into it. */
@Composable
private fun BoxScope.FirstFrameCover(mapState: MapState) {
    var hasDrawn by remember { mutableStateOf(false) }
    LaunchedEffect(mapState) {
        withTimeoutOrNull(FIRST_FRAME_TIMEOUT) { mapState.events.first { it is MapEvent.FrameRendered } }
        hasDrawn = true
    }
    if (!hasDrawn) {
        Box(modifier = Modifier.matchParentSize().background(MaterialTheme.colorScheme.surfaceVariant))
    }
}

/**
 * Shows the whole region while guessing, and zooms from there to the spots of the result. Does it
 * again whenever the map gets another size (it moves between the guess panel and the big result),
 * unless the player has moved it since.
 */
@Composable
private fun FitCameraEffect(content: SchneaggguessMapContent, mapState: MapState) {
    LaunchedEffect(content.region, content.rounds, content.actualSpot) {
        val positions = content.positionsInView()
        if (positions.isEmpty()) {
            mapState.setCameraPosition(WORLD_CAMERA)
            return@LaunchedEffect
        }
        var fittedCamera: CameraPosition? = null
        snapshotFlow { mapState.viewport?.size }.filterNotNull().collectLatest { mapSize ->
            if (fittedCamera?.isSameViewAs(mapState.cameraPosition) == false) return@collectLatest
            // Stays null when another size interrupts the move, so that one fits the map again
            fittedCamera = null
            if (content.isResult) {
                mapState.zoomToResult(positions, mapSize)
            } else {
                mapState.fitCameraTo(positions, animate = false, padding = GUESS_FIT_PADDING)
            }
            fittedCamera = mapState.cameraPosition
        }
    }
}

/** With some tolerance: a new map size can change the last digits. */
private fun CameraPosition.isSameViewAs(other: CameraPosition): Boolean =
    abs(zoom - other.zoom) < SAME_VIEW_TOLERANCE &&
        abs(center.latitude - other.center.latitude) < SAME_VIEW_TOLERANCE &&
        abs(center.longitude - other.center.longitude) < SAME_VIEW_TOLERANCE

private suspend fun MapState.zoomToResult(spots: List<LatLong>, mapSize: DpSize) {
    val horizontal = mapSize.width * RESULT_PADDING_FRACTION
    val vertical = mapSize.height * RESULT_PADDING_FRACTION
    fitCameraTo(
        positions = spots,
        animate = true,
        padding = DpPadding(left = horizontal, top = vertical, right = horizontal, bottom = vertical),
        animation = CameraAnimation.Ease { duration = RESULT_ZOOM_DURATION },
    )
}

private fun SchneaggguessMapContent.positionsInView(): List<LatLong> = when {
    // Without any guess the region shows where the spot lies
    actualSpot != null -> (rounds.map { it.guess.position } + playerPins.map { it.guess }).ifEmpty { regionBorder() } + actualSpot
    isResult -> rounds.flatMap { listOf(it.guess.position, it.photo.position) }
    else -> regionBorder()
}

private fun SchneaggguessMapContent.regionBorder(): List<LatLong> = region?.outline?.flatMap { it.border }.orEmpty()

private fun SchneaggguessMapContent.spots(): List<RoundSpots> = when {
    rounds.isNotEmpty() -> rounds.map {
        RoundSpots(guess = it.guess.position, actual = it.photo.position, distanceMeters = it.distanceMeters)
    }
    else -> listOf(RoundSpots(guess = pendingGuess, actual = actualSpot))
}

private data class RoundSpots(val guess: LatLong?, val actual: LatLong?, val distanceMeters: Double? = null)

/** Every source always exists (empty when there is nothing to draw), so none is removed and added again. */
@Composable
@MaplibreComposable
private fun GuessMarkers(spots: List<RoundSpots>, icons: GuessMarkerIcons) {
    val actualPainter = remember(icons.actual) { BitmapPainter(icons.actual.bitmap) }
    val guessPainter = remember(icons.guess) { BitmapPainter(icons.guess.bitmap) }
    DashedLines(
        layerId = "schneaggguess-distance-line",
        spots = spots,
        color = MaterialTheme.colorScheme.error,
        edgeColor = MaterialTheme.colorScheme.onError,
        width = OWN_LINE_WIDTH,
        edgeWidth = LINE_EDGE_WIDTH,
    )
    SymbolLayer(
        id = "schneaggguess-actual-spot",
        source = rememberGeoJsonSource(data = pointData(spots.mapNotNull { it.actual })),
        iconImage = image(actualPainter, size = icons.actual.size),
        iconAllowOverlap = const(true),
    )
    SymbolLayer(
        id = "schneaggguess-guess",
        source = rememberGeoJsonSource(data = pointData(spots.mapNotNull { it.guess })),
        iconImage = image(guessPainter, size = icons.guess.size),
        iconAnchor = const(SymbolAnchor.Bottom),
        iconAllowOverlap = const(true),
    )
}

/** The distance in the middle of each guess line. */
@Composable
@MaplibreComposable
private fun DistanceLabelLayers(spots: List<RoundSpots>, labels: List<MarkerIcon>) {
    spots.forEachIndexed { index, spot ->
        val guess = spot.guess ?: return@forEachIndexed
        val actual = spot.actual ?: return@forEachIndexed
        val label = labels.getOrNull(index) ?: return@forEachIndexed
        key(index) {
            PlayerMarkerLayer(
                layerId = "schneaggguess-distance-$index",
                position = LatLong(lat = (guess.lat + actual.lat) / 2, long = (guess.long + actual.long) / 2),
                marker = label,
            )
        }
    }
}

@Composable
@MaplibreComposable
private fun PlayerLines(pins: List<SchneaggguessPlayerPin>) {
    DashedLines(
        layerId = "schneaggguess-player-lines",
        spots = pins.map { RoundSpots(guess = it.guess, actual = it.actual) },
        color = MaterialTheme.colorScheme.secondary,
        edgeColor = MaterialTheme.colorScheme.onSecondary,
        width = PLAYER_LINE_WIDTH,
        edgeWidth = PLAYER_LINE_EDGE_WIDTH,
    )
}

/** Dashes on a line in [edgeColor] that also fills the gaps, so they show on light and dark maps. */
@Composable
@MaplibreComposable
private fun DashedLines(
    layerId: String,
    spots: List<RoundSpots>,
    color: Color,
    edgeColor: Color,
    width: Dp,
    edgeWidth: Dp,
) {
    val source = rememberGeoJsonSource(data = lineData(spots))
    LineLayer(
        id = "$layerId-edge",
        source = source,
        color = const(edgeColor),
        width = const(width + edgeWidth * 2),
        cap = const(LineCap.Round),
    )
    LineLayer(
        id = layerId,
        source = source,
        color = const(color),
        width = const(width),
        dasharray = const(DASHES),
    )
}

@Composable
private fun rememberPlaceholderPicture(): ImageBitmap {
    val density = LocalDensity.current
    val painter = rememberProfilePicturePlaceholder()
    return remember(painter, density) { drawPlaceholderPicture(density, painter) }
}

/** By user id, the picture with name and whether the guess is confirmed. */
@Composable
private fun rememberLivePinMarkers(pins: List<SchneaggguessLivePin>): Map<String, MarkerIcon> {
    val choosing = stringResource(Res.string.live_pin_choosing)
    val guessed = stringResource(Res.string.live_pin_guessed)
    return rememberPlayerMarkers(
        players = pins.associate { pin ->
            pin.player.userId to PlayerMarkerData(
                name = pin.player.name.text(),
                detail = if (pin.isConfirmed) guessed else choosing,
                storedPicture = pin.player.profilePictureUrl,
            )
        },
        placeholder = rememberPlaceholderPicture(),
        pictureSize = PLAYER_PIN_SIZE,
    )
}

@Composable
@MaplibreComposable
private fun LivePinLayers(pins: List<SchneaggguessLivePin>, markers: Map<String, MarkerIcon>) {
    pins.forEach { pin ->
        key(pin.player.userId) {
            markers[pin.player.userId]?.let { PlayerPinMarkerLayer(layerId = "schneaggguess-live-${pin.player.userId}", position = pin.position, marker = it) }
        }
    }
}

/** The middle of the picture is on [position], name and detail are below it. */
@Composable
@MaplibreComposable
private fun PlayerPinMarkerLayer(layerId: String, position: LatLong, marker: MarkerIcon, onClick: (() -> Unit)? = null) {
    PlayerMarkerLayer(
        layerId = layerId,
        position = position,
        marker = marker,
        onClick = onClick,
        anchor = SymbolAnchor.Top,
        offset = DpOffset(0.dp, -PLAYER_PIN_SIZE / 2),
    )
}

/** Players without a visible picture show the app's avatar placeholder (plan decision 67). */
@Composable
private fun rememberPlayerPinIcons(pins: List<SchneaggguessPlayerPin>, openPin: SchneaggguessPlayerPin?): PlayerPinIcons {
    val placeholder = rememberPlaceholderPicture()
    val pictures = rememberPlayerPictures(
        storedPictures = pins.associate { it.player.userId to it.player.profilePictureUrl },
        placeholder = placeholder,
        size = PLAYER_PIN_SIZE,
    )
    val details = openPin?.let { pin ->
        PlayerMarkerData(
            name = pin.player.name.text(),
            detail = stringResource(Res.string.schneaggguess_total_points, pin.points),
            storedPicture = pin.player.profilePictureUrl,
        )
    }
    val openMarkers = rememberPlayerMarkers(
        players = if (openPin != null && details != null) mapOf(openPin.markerKey to details) else emptyMap(),
        placeholder = placeholder,
        pictureSize = PLAYER_PIN_SIZE,
    )
    return PlayerPinIcons(pictures = pictures, openMarker = openPin?.let { openMarkers[it.markerKey] })
}

/** The small [pictures] by user id, and the picture with name and points of the open pin. */
private class PlayerPinIcons(val pictures: Map<String, MarkerIcon>, val openMarker: MarkerIcon?)

/** One layer per player for the pins of all rounds, and the [openPin] with its name and points above them. */
@Composable
@MaplibreComposable
private fun PlayerPinLayers(
    pins: List<SchneaggguessPlayerPin>,
    openPin: SchneaggguessPlayerPin?,
    icons: PlayerPinIcons,
    onPinClick: (markerKey: String) -> Unit,
) {
    pins.groupBy { it.player.userId }.forEach { (userId, playerPins) ->
        key(userId) {
            icons.pictures[userId]?.let { picture ->
                PlayerPictureLayer(
                    layerId = "schneaggguess-player-$userId",
                    pins = playerPins,
                    picture = picture,
                    onPinClick = onPinClick,
                )
            }
        }
    }
    if (openPin != null && icons.openMarker != null) {
        PlayerPinMarkerLayer(
            layerId = "schneaggguess-open-player",
            position = openPin.guess,
            marker = icons.openMarker,
            onClick = { onPinClick(openPin.markerKey) },
        )
    }
}

@Composable
@MaplibreComposable
private fun PlayerPictureLayer(
    layerId: String,
    pins: List<SchneaggguessPlayerPin>,
    picture: MarkerIcon,
    onPinClick: (markerKey: String) -> Unit,
) {
    val painter = remember(picture) { BitmapPainter(picture.bitmap) }
    SymbolLayer(
        id = layerId,
        source = rememberGeoJsonSource(data = remember(pins) { pinData(pins) }),
        onClick = { clicked ->
            val markerKey = clicked.firstOrNull()?.id?.content
            if (markerKey != null) {
                onPinClick(markerKey)
                ClickResult.Consume
            } else ClickResult.Pass
        },
        iconImage = image(painter, size = picture.size),
        iconAllowOverlap = const(true),
    )
}

private val SchneaggguessPlayerPin.markerKey: String get() = "$round-${player.userId}"

private fun pinData(pins: List<SchneaggguessPlayerPin>) = GeoJsonData.Features(
    FeatureCollection(
        features = pins.map { pin ->
            Feature(
                geometry = Point(pin.guess.toPosition()),
                properties = buildJsonObject {},
                id = JsonPrimitive(pin.markerKey),
            )
        }
    )
)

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
