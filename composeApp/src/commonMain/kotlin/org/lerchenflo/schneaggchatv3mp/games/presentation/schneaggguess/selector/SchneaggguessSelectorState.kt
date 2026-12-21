package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.ConquestTier
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.RegionLevel
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText

data class SchneaggguessSelectorState(
    val isLoading: Boolean = true,
    /** Set when the region list could not be loaded; the screen offers a retry. */
    val loadError: UiText? = null,
    /** From the widest level to the smallest, only levels that have regions. */
    val regionsByLevel: Map<RegionLevel, List<SchneaggguessRegion>> = emptyMap(),
    /** Regions missing here were never played (or the overview could not be loaded). */
    val conquestTiers: Map<String, ConquestTier> = emptyMap(),
    /** Null until the setting is read; the map waits for it. */
    val mapStyle: MapStyleSetting? = null,
    val selectedRegionId: String? = null,
    val isRegionListOpen: Boolean = false,
    /** Area the camera should move to once (a region picked in the list), cleared after. */
    val cameraFit: List<LatLong>? = null,
) {
    val selectedRegion: SchneaggguessRegion?
        get() = selectedRegionId?.let { id -> regionsByLevel.values.flatten().firstOrNull { it.id == id } }
}

sealed interface SchneaggguessSelectorAction {
    data object OnRetryClick : SchneaggguessSelectorAction
    data class OnMapRegionClick(val regionId: String) : SchneaggguessSelectorAction
    data class OnListRegionClick(val regionId: String) : SchneaggguessSelectorAction
    data object OnRegionListClick : SchneaggguessSelectorAction
    data object OnRegionListDismiss : SchneaggguessSelectorAction
    data object OnCameraFitHandled : SchneaggguessSelectorAction
}
