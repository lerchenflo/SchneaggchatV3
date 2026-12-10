package org.lerchenflo.schneaggchatv3mp.sharedUi.map

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LocationGroup
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LocationType
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import org.maplibre.compose.style.BaseStyle
import schneaggchatv3mp.composeapp.generated.resources.Res

/** How one map style looks: its base map and how places and events are drawn on it. */
@Immutable
data class MapStyleLook(
    val baseStyle: BaseStyle,
    val markers: MapMarkerLook,
)

/** How places and events are drawn on top of a map style. */
@Immutable
sealed interface MapMarkerLook {

    /** The colored illustrated place icons and the category event pins. */
    data object Illustrated : MapMarkerLook

    /**
     * Plain [LocationType.glyph] symbols with an [outlineColor] rim and big event letters, made for
     * a dark map. Places of [activityGroups] get [activityColor], all others [placeColor]; an event
     * letter's color says whose the event is.
     */
    data class Glyph(
        val placeColor: Color,
        val activityColor: Color,
        val activityGroups: Set<LocationGroup>,
        val outlineColor: Color,
        val ownEventColor: Color,
        val joinedEventColor: Color,
        val otherEventColor: Color,
    ) : MapMarkerLook {
        fun colorOf(type: LocationType): Color =
            if (activityGroups.any { type in it.types }) activityColor else placeColor
    }
}

private const val OPEN_FREE_MAP_STYLES = "https://tiles.openfreemap.org/styles/"

/** A style hosted by OpenFreeMap, e.g. "liberty". */
private fun openFreeMapStyle(name: String): BaseStyle = BaseStyle.Uri(OPEN_FREE_MAP_STYLES + name)

/**
 * A style file bundled with the app in composeResources/files/map_styles, e.g. "night_city.json".
 * It still loads its tiles, fonts and sprites from OpenFreeMap, like the hosted styles.
 */
private fun bundledStyle(fileName: String): BaseStyle = BaseStyle.Uri(Res.getUri("files/map_styles/$fileName"))

// Fixed (non-theme) colors of Night city (user, 2026-12-10), so it looks the same in every app
// theme: white places, blue things to do, events blue (own) / green (joined) / orange (others).
private val NightCityMarkers = MapMarkerLook.Glyph(
    placeColor = Color(0xFFFFFFFF),
    activityColor = Color(0xFF5DB4F0),
    activityGroups = setOf(LocationGroup.SPORT, LocationGroup.NATURE_SIGHTS, LocationGroup.GOING_OUT),
    outlineColor = Color(0xFF0E1114),
    ownEventColor = Color(0xFF5DB4F0),
    joinedEventColor = Color(0xFF72CC72),
    otherEventColor = Color(0xFFF0A04B),
)

/**
 * The look of this style. A new style: its entry in [MapStyleSetting], its name string
 * (map_style_*) and a branch here; a self-made style also its file in files/map_styles.
 */
fun MapStyleSetting.look(): MapStyleLook = when (this) {
    MapStyleSetting.LIBERTY -> MapStyleLook(openFreeMapStyle("liberty"), MapMarkerLook.Illustrated)
    MapStyleSetting.BRIGHT -> MapStyleLook(openFreeMapStyle("bright"), MapMarkerLook.Illustrated)
    MapStyleSetting.POSITRON -> MapStyleLook(openFreeMapStyle("positron"), MapMarkerLook.Illustrated)
    MapStyleSetting.DARK -> MapStyleLook(openFreeMapStyle("dark"), MapMarkerLook.Illustrated)
    MapStyleSetting.FIORD -> MapStyleLook(openFreeMapStyle("fiord"), MapMarkerLook.Illustrated)
    MapStyleSetting.NIGHT_CITY -> MapStyleLook(bundledStyle("night_city.json"), NightCityMarkers)
}
