package org.lerchenflo.schneaggchatv3mp.settings.presentation.notificationareas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.buildJsonObject
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.BaseMap
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.BaseMapState
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.fitCameraTo
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.rememberBaseMapState
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.toPosition
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.value.LineJoin
import org.maplibre.compose.layers.FillLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.map.MapState
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.util.MaplibreComposable
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Polygon
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.notification_area_editor_point

private val HANDLE_TOUCH_SIZE = 40.dp
private val HANDLE_DOT_SIZE = 16.dp
private val SELECTED_HANDLE_DOT_SIZE = 24.dp
private val STROKE_WIDTH = 4.dp

/**
 * The editor's map: the shared [BaseMap] with the area on it. While [NotificationAreaEditorState.isDrawing]
 * one finger stroke draws the outline (the map stands still); otherwise every point is a handle to
 * drag or tap. [bottomContent] (the panel) goes above the attribution strip; drawing and handles
 * stay above it, so a dragged point never covers the panel and its buttons stay tappable.
 */
@Composable
fun NotificationAreaEditorMap(
    state: NotificationAreaEditorState,
    onAction: (NotificationAreaEditorAction) -> Unit,
    modifier: Modifier = Modifier,
    bottomContent: @Composable ColumnScope.() -> Unit = {},
) {
    val styleUrl = state.mapStyleUrl
    if (styleUrl == null || state.isLoading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val baseMapState = rememberBaseMapState(
        styleUrl = styleUrl,
        locationPermissionGranted = state.locationPermissionGranted,
    ) { _, _, _ ->
        AreaLayers(outline = state.outline)
    }
    CameraFitEffect(fit = state.cameraFit, baseMapState = baseMapState, onHandled = { onAction(NotificationAreaEditorAction.OnCameraFitHandled) })

    // Where the map and the panel start on screen: the editing layer ends at the panel's top
    var mapTopPx by remember { mutableFloatStateOf(0f) }
    var panelTopPx by remember { mutableStateOf<Float?>(null) }

    BaseMap(
        state = baseMapState,
        modifier = modifier,
        // A new area starts where the user is
        centerOnOwnLocationOnce = state.isNew,
        bottomContent = {
            Column(modifier = Modifier.onGloballyPositioned { panelTopPx = it.positionInRoot().y }) { bottomContent() }
        },
    ) {
        val density = LocalDensity.current
        val freeHeight = panelTopPx?.let { with(density) { (it - mapTopPx).coerceAtLeast(0f).toDp() } }
        Box(modifier = Modifier.fillMaxSize().onGloballyPositioned { mapTopPx = it.positionInRoot().y }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (freeHeight != null) Modifier.height(freeHeight) else Modifier.fillMaxHeight())
                    .clipToBounds()
            ) {
                if (state.isDrawing) {
                    DrawOverlay(mapState = baseMapState.mapState, onDrawn = { onAction(NotificationAreaEditorAction.OnOutlineDrawn(it)) })
                } else {
                    PointHandles(
                        outline = state.outline,
                        selectedIndex = state.selectedPointIndex,
                        mapState = baseMapState.mapState,
                        onAction = onAction,
                    )
                }
            }
        }
    }
}

/** The area: a light fill and its outline. The source always exists, empty without an outline. */
@Composable
@MaplibreComposable
private fun AreaLayers(outline: List<LatLong>) {
    val scheme = MaterialTheme.colorScheme
    val source = rememberGeoJsonSource(data = areaData(outline))
    FillLayer(
        id = "notification-area-fill",
        source = source,
        color = const(scheme.primary),
        opacity = const(0.2f),
    )
    LineLayer(
        id = "notification-area-line",
        source = source,
        color = const(scheme.primary),
        width = const(3.dp),
        join = const(LineJoin.Round),
    )
}

private fun areaData(outline: List<LatLong>) = GeoJsonData.Features(
    FeatureCollection(
        features = if (outline.size < 3) emptyList() else listOf(
            Feature(
                // A GeoJSON ring repeats its first point at the end
                geometry = Polygon(listOf((outline + outline.first()).map { it.toPosition() })),
                properties = buildJsonObject {},
            )
        )
    )
)

@Composable
private fun CameraFitEffect(fit: List<LatLong>?, baseMapState: BaseMapState, onHandled: () -> Unit) {
    LaunchedEffect(fit) {
        if (fit == null) return@LaunchedEffect
        baseMapState.skipAutoCenter()
        baseMapState.mapState.fitCameraTo(fit, animate = false)
        onHandled()
    }
}

/**
 * Takes one finger stroke over the whole map and shows it while drawn; on release the stroke goes
 * out as map positions.
 */
@Composable
private fun DrawOverlay(mapState: MapState, onDrawn: (List<LatLong>) -> Unit) {
    val density = LocalDensity.current
    val stroke = remember { mutableStateListOf<Offset>() }
    val currentOnDrawn by rememberUpdatedState(onDrawn)
    val color = MaterialTheme.colorScheme.primary

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        stroke.clear()
                        stroke.add(start)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        stroke.add(change.position)
                    },
                    onDragEnd = {
                        val viewport = mapState.viewport
                        val positions = stroke.mapNotNull { offset ->
                            viewport?.positionFromScreenLocation(with(density) { DpOffset(offset.x.toDp(), offset.y.toDp()) })
                                ?.let { LatLong(lat = it.latitude, long = it.longitude) }
                        }
                        stroke.clear()
                        currentOnDrawn(positions)
                    },
                    onDragCancel = { stroke.clear() },
                )
            }
    ) {
        if (stroke.size < 2) return@Canvas
        val path = Path().apply {
            moveTo(stroke.first().x, stroke.first().y)
            stroke.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(path, color = color, style = Stroke(width = STROKE_WIDTH.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** One handle per point, where the map shows it: drag moves the point, a tap selects it. */
@Composable
private fun PointHandles(
    outline: List<LatLong>,
    selectedIndex: Int?,
    mapState: MapState,
    onAction: (NotificationAreaEditorAction) -> Unit,
) {
    // Read on every camera move, so the handles follow the map
    mapState.cameraPosition
    val viewport = mapState.viewport ?: return
    val density = LocalDensity.current
    Box(modifier = Modifier.fillMaxSize()) {
        outline.forEachIndexed { index, point ->
            val screen = viewport.screenLocationFromPosition(point.toPosition()) ?: return@forEachIndexed
            key(index) {
                PointHandle(
                    number = index + 1,
                    isSelected = index == selectedIndex,
                    offset = with(density) {
                        IntOffset(
                            (screen.x - HANDLE_TOUCH_SIZE / 2).roundToPx(),
                            (screen.y - HANDLE_TOUCH_SIZE / 2).roundToPx(),
                        )
                    },
                    onTap = { onAction(NotificationAreaEditorAction.OnPointSelect(index)) },
                    onDrag = { handleCenterPx ->
                        val dp = with(density) { DpOffset(handleCenterPx.x.toDp(), handleCenterPx.y.toDp()) }
                        mapState.viewport?.positionFromScreenLocation(dp)?.let {
                            onAction(NotificationAreaEditorAction.OnPointMove(index, LatLong(lat = it.latitude, long = it.longitude)))
                        }
                    },
                )
            }
        }
    }
}

/** A dot with a bigger touch area; [onDrag] gets the new center in px from the map's top left. */
@Composable
private fun PointHandle(
    number: Int,
    isSelected: Boolean,
    offset: IntOffset,
    onTap: () -> Unit,
    onDrag: (Offset) -> Unit,
) {
    val currentOffset by rememberUpdatedState(offset)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val description = stringResource(Res.string.notification_area_editor_point, number)
    val scheme = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset { offset }
            .size(HANDLE_TOUCH_SIZE)
            .semantics { contentDescription = description }
            .pointerInput(Unit) { detectTapGestures { currentOnTap() } }
            .pointerInput(Unit) {
                var center = Offset.Zero
                detectDragGestures(
                    onDragStart = {
                        val half = HANDLE_TOUCH_SIZE.toPx() / 2
                        center = Offset(currentOffset.x + half, currentOffset.y + half)
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        center += amount
                        currentOnDrag(center)
                    },
                )
            }
    ) {
        Box(
            modifier = Modifier
                .size(if (isSelected) SELECTED_HANDLE_DOT_SIZE else HANDLE_DOT_SIZE)
                .background(if (isSelected) scheme.primary else scheme.surface, CircleShape)
                .border(3.dp, scheme.primary, CircleShape)
        )
    }
}
