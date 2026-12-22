package org.lerchenflo.schneaggchatv3mp.sharedUi.map

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.lerchenflo.schneaggchatv3mp.utilities.geo.GeoPolygon
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.value.LineJoin
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.layers.FeaturesClickHandler
import org.maplibre.compose.layers.FillLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.util.MaplibreComposable
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Polygon

/** One tappable area on the map, e.g. a region of a game. */
data class MapRegionOutline(
    val id: String,
    val polygons: List<GeoPolygon>,
    val color: Color,
)

/**
 * Filled outlines, one layer pair per colour (the colours come from the caller, e.g. a progress
 * tier). [selected] gets a thick border in the theme's primary colour, also when it is not one of
 * [outlines]. A tap on an area calls [onClick] with its id; without [onClick] taps go through to
 * the map (e.g. to place a point inside the area). [layerIdPrefix] keeps the layer ids unique per
 * screen. [lineWidth] is the border of the areas that are not selected.
 */
@Composable
@MaplibreComposable
fun RegionOutlineLayers(
    outlines: List<MapRegionOutline>,
    selected: MapRegionOutline?,
    layerIdPrefix: String,
    onClick: ((String) -> Unit)? = null,
    lineWidth: Dp = 2.dp,
) {
    val outlinesByColor = remember(outlines) { outlines.groupBy { it.color } }
    outlinesByColor.forEach { (color, group) ->
        safeAdd("$layerIdPrefix-${color.value}") {
            OutlineLayerPair(
                outlines = group,
                color = color,
                onClick = onClick,
                lineWidth = lineWidth,
                layerId = "$layerIdPrefix-${color.value}",
            )
        }
    }
    SelectedOutlineLayer(outline = selected, layerId = "$layerIdPrefix-selected")
}

/**
 * Only thin, half see-through borders that take no taps, e.g. the smaller areas inside the ones of
 * [RegionOutlineLayers]. Call it before those, so their borders are drawn on top.
 */
@Composable
@MaplibreComposable
fun FaintOutlineLayer(outlines: List<MapRegionOutline>, color: Color, layerId: String) {
    LineLayer(
        id = layerId,
        source = rememberGeoJsonSource(data = remember(outlines) { outlinesData(outlines) }),
        color = const(color),
        opacity = const(0.5f),
        width = const(1.dp),
        join = const(LineJoin.Round),
    )
}

@Composable
@MaplibreComposable
private fun OutlineLayerPair(
    outlines: List<MapRegionOutline>,
    color: Color,
    onClick: ((String) -> Unit)?,
    lineWidth: Dp,
    layerId: String,
) {
    val source = rememberGeoJsonSource(data = outlinesData(outlines))
    FillLayer(
        id = "$layerId-fill",
        source = source,
        color = const(color),
        opacity = const(0.2f),
        onClick = onClick?.let(::regionClickHandler),
    )
    LineLayer(
        id = "$layerId-line",
        source = source,
        color = const(color),
        width = const(lineWidth),
        join = const(LineJoin.Round),
    )
}

/** The source always exists (empty without a selection), so it is never removed and added again. */
@Composable
@MaplibreComposable
private fun SelectedOutlineLayer(outline: MapRegionOutline?, layerId: String) {
    LineLayer(
        id = layerId,
        source = rememberGeoJsonSource(data = outlinesData(listOfNotNull(outline))),
        color = const(MaterialTheme.colorScheme.primary),
        width = const(4.dp),
        join = const(LineJoin.Round),
    )
}

private fun regionClickHandler(onClick: (String) -> Unit): FeaturesClickHandler = { clicked ->
    val regionId = clicked.firstOrNull()?.id?.content
    if (regionId != null) {
        onClick(regionId)
        ClickResult.Consume
    } else ClickResult.Pass
}

private fun outlinesData(outlines: List<MapRegionOutline>) = GeoJsonData.Features(
    FeatureCollection(
        features = outlines.flatMap { outline ->
            outline.polygons.map { polygon ->
                Feature(
                    geometry = Polygon(polygon.rings().map { ring -> ring.map { it.toPosition() } }),
                    properties = buildJsonObject {},
                    id = JsonPrimitive(outline.id),
                )
            }
        }
    )
)

private fun GeoPolygon.rings() = listOf(border) + holes
