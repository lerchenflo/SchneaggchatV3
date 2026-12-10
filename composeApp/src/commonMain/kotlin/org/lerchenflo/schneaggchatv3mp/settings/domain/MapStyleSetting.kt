package org.lerchenflo.schneaggchatv3mp.settings.domain

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.ui.graphics.vector.ImageVector
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.map_style_bright
import schneaggchatv3mp.composeapp.generated.resources.map_style_dark
import schneaggchatv3mp.composeapp.generated.resources.map_style_fiord
import schneaggchatv3mp.composeapp.generated.resources.map_style_liberty
import schneaggchatv3mp.composeapp.generated.resources.map_style_night_city
import schneaggchatv3mp.composeapp.generated.resources.map_style_positron

/** How places and events are drawn on top of a map style. */
enum class MapMarkerStyle {
    /** The colored illustrated place icons and the category event pins. */
    ILLUSTRATED,

    /** Plain glyphs with a dark rim and big event letters, made for a dark map. */
    GLYPH,
}

/**
 * The base map the user picked. Stored locally by ordinal and synced to the server by name, so new
 * entries go at the end and names never change.
 */
enum class MapStyleSetting {
    LIBERTY,
    BRIGHT,
    POSITRON,
    DARK,
    FIORD,
    NIGHT_CITY;

    val markerStyle: MapMarkerStyle get() = when (this) {
        NIGHT_CITY -> MapMarkerStyle.GLYPH
        else -> MapMarkerStyle.ILLUSTRATED
    }

    val tileUrl: String get() = when (this) {
        LIBERTY -> "https://tiles.openfreemap.org/styles/liberty"
        BRIGHT -> "https://tiles.openfreemap.org/styles/bright"
        POSITRON -> "https://tiles.openfreemap.org/styles/positron"
        DARK -> "https://tiles.openfreemap.org/styles/dark"
        FIORD -> "https://tiles.openfreemap.org/styles/fiord"
        // TEMP until every map takes the MapStyleSetting itself: the style Night city is built from
        NIGHT_CITY -> "https://tiles.openfreemap.org/styles/dark"
    }

    fun toUiText(): UiText = when (this) {
        LIBERTY -> UiText.StringResourceText(Res.string.map_style_liberty)
        BRIGHT -> UiText.StringResourceText(Res.string.map_style_bright)
        POSITRON -> UiText.StringResourceText(Res.string.map_style_positron)
        DARK -> UiText.StringResourceText(Res.string.map_style_dark)
        FIORD -> UiText.StringResourceText(Res.string.map_style_fiord)
        NIGHT_CITY -> UiText.StringResourceText(Res.string.map_style_night_city)
    }

    fun getIcon(): ImageVector = Icons.Default.Map
}
