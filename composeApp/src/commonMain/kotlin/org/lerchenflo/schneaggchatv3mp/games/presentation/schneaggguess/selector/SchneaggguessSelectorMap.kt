package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.ConquestTier
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.RegionLevel
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.BaseMap
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.BaseMapState
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.FaintOutlineLayer
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.MapRegionOutline
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.RegionOutlineLayers
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.fitCameraTo
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.rememberBaseMapState
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.spatialk.geojson.Position

// Vorarlberg fills most of a phone screen
private val SELECTOR_START_CAMERA = CameraPosition(center = Position(longitude = 9.85, latitude = 47.25), zoom = 7.5)

// Upper zoom bound per level: a region splits into the next level once it about fills a phone screen
private const val CONTINENT_MAX_ZOOM = 3.0
private const val COUNTRY_MAX_ZOOM = 6.0
private const val STATE_MAX_ZOOM = 8.5
private const val DISTRICT_MAX_ZOOM = 10.0
private const val MUNICIPALITY_MAX_ZOOM = 11.5

private val TAPPABLE_LINE_WIDTH = 3.dp

private val BRONZE = Color(0xFFCD7F32)
private val SILVER = Color(0xFFA8A9AD)
private val GOLD = Color(0xFFE6B422)

/**
 * The region picker: shows the outlines of the level that fits the zoom (zooming in goes down to
 * districts, municipalities and towns), coloured by the player's place there. The next smaller
 * level shows as faint lines, only the strong outlines can be tapped. The own position is never shown, it would give photo spots away.
 */
@Composable
fun SchneaggguessSelectorMap(
    mapStyle: MapStyleSetting,
    regionsByLevel: Map<RegionLevel, List<SchneaggguessRegion>>,
    conquestTiers: Map<String, ConquestTier>,
    kings: Map<String, SchneaggguessKing>,
    selectedRegion: SchneaggguessRegion?,
    cameraFit: List<LatLong>?,
    onAction: (SchneaggguessSelectorAction) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val noTierColor = MaterialTheme.colorScheme.outline
    val tierColors = conquestTierColors()
    val kingMarkers = rememberKingMarkers(kings)
    val baseMapState = rememberBaseMapState(
        mapStyle = mapStyle,
        locationPermissionGranted = false,
        initialCamera = SELECTOR_START_CAMERA,
    ) { mapState, _, _ ->
        val level by remember { derivedStateOf { regionLevelForZoom(mapState.cameraPosition.zoom) } }
        LaunchedEffect(level) { onAction(SchneaggguessSelectorAction.OnVisibleLevelChange(level)) }
        val areas = rememberOutlines(regionsByLevel[level.areaLevel], conquestTiers, tierColors)
        val towns = rememberOutlines(regionsByLevel[RegionLevel.TOWN].takeIf { level == RegionLevel.TOWN }, conquestTiers, tierColors)
        val smallerRegions = rememberOutlines(regionsByLevel[level.nextSmaller], conquestTiers, tierColors)
        FaintOutlineLayer(outlines = smallerRegions, color = noTierColor, layerId = "schneaggguess-smaller-region")
        RegionOutlineLayers(
            outlines = areas,
            selected = null,
            onClick = { onAction(SchneaggguessSelectorAction.OnMapRegionClick(it)) },
            layerIdPrefix = "schneaggguess-region",
            lineWidth = TAPPABLE_LINE_WIDTH,
        )
        // Above the municipalities, so a tap on a town picks the town
        RegionOutlineLayers(
            outlines = towns,
            selected = selectedRegion?.toMapOutline(noTierColor),
            onClick = { onAction(SchneaggguessSelectorAction.OnMapRegionClick(it)) },
            layerIdPrefix = "schneaggguess-town",
            lineWidth = TAPPABLE_LINE_WIDTH,
        )
        KingMarkerLayers(
            regions = regionsByLevel.regionsWithKing(level),
            markers = kingMarkers,
            onClick = { onAction(SchneaggguessSelectorAction.OnMapRegionClick(it)) },
        )
    }

    CameraFitEffect(
        fit = cameraFit,
        baseMapState = baseMapState,
        onHandled = { onAction(SchneaggguessSelectorAction.OnCameraFitHandled) },
    )

    BaseMap(
        state = baseMapState,
        modifier = modifier,
        onMapClick = { onAction(SchneaggguessSelectorAction.OnMapClick) },
        content = content,
    )
}

@Composable
private fun rememberOutlines(
    regions: List<SchneaggguessRegion>?,
    conquestTiers: Map<String, ConquestTier>,
    tierColors: Map<ConquestTier, Color>,
): List<MapRegionOutline> = remember(regions, conquestTiers, tierColors) {
    regions.orEmpty().mapNotNull { region ->
        region.toMapOutline(tierColors.getValue(conquestTiers[region.id] ?: ConquestTier.NOT_PLAYED))
    }
}

/** Null for the World: it has no outline to draw. */
fun SchneaggguessRegion.toMapOutline(color: Color): MapRegionOutline? =
    outline?.let { MapRegionOutline(id = id, polygons = it, color = color) }

@Composable
fun conquestTierColors(): Map<ConquestTier, Color> {
    val colors = MaterialTheme.colorScheme
    return remember(colors) {
        ConquestTier.entries.associateWith { tier ->
            when (tier) {
                ConquestTier.GOLD -> GOLD
                ConquestTier.SILVER -> SILVER
                ConquestTier.BRONZE -> BRONZE
                ConquestTier.PLAYED -> colors.primary
                ConquestTier.LAST -> colors.error
                ConquestTier.NOT_PLAYED -> colors.outline
            }
        }
    }
}

/** Null for the smallest level. */
private val RegionLevel.nextSmaller: RegionLevel?
    get() = RegionLevel.entries.getOrNull(ordinal + 1)

private fun regionLevelForZoom(zoom: Double): RegionLevel = when {
    zoom < CONTINENT_MAX_ZOOM -> RegionLevel.CONTINENT
    zoom < COUNTRY_MAX_ZOOM -> RegionLevel.COUNTRY
    zoom < STATE_MAX_ZOOM -> RegionLevel.STATE
    zoom < DISTRICT_MAX_ZOOM -> RegionLevel.DISTRICT
    zoom < MUNICIPALITY_MAX_ZOOM -> RegionLevel.MUNICIPALITY
    else -> RegionLevel.TOWN
}

@Composable
private fun CameraFitEffect(fit: List<LatLong>?, baseMapState: BaseMapState, onHandled: () -> Unit) {
    LaunchedEffect(fit) {
        if (fit == null) return@LaunchedEffect
        baseMapState.mapState.fitCameraTo(fit, animate = true)
        onHandled()
    }
}
