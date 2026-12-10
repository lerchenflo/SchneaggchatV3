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

/**
 * The base map the user picked, synced to the server by name, so a name never changes. How a style
 * looks (its map and markers) is in sharedUi/map/MapStyleLook.kt; a new style is an entry here, its
 * name string and its look there.
 */
enum class MapStyleSetting {
    LIBERTY,
    BRIGHT,
    POSITRON,
    DARK,
    FIORD,
    NIGHT_CITY;

    // TEMP until every map takes the MapStyleSetting itself, then removed: MapStyleLook has the styles
    val tileUrl: String get() = when (this) {
        LIBERTY -> "https://tiles.openfreemap.org/styles/liberty"
        BRIGHT -> "https://tiles.openfreemap.org/styles/bright"
        POSITRON -> "https://tiles.openfreemap.org/styles/positron"
        DARK -> "https://tiles.openfreemap.org/styles/dark"
        FIORD -> "https://tiles.openfreemap.org/styles/fiord"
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
