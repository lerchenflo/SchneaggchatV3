package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.RegionLevel
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText

data class SchneaggguessSelectorState(
    val isLoading: Boolean = true,
    /** Set when the region list could not be loaded; the screen offers a retry. */
    val loadError: UiText? = null,
    /** From the widest level to the smallest, only levels that have regions. */
    val regionsByLevel: Map<RegionLevel, List<SchneaggguessRegion>> = emptyMap(),
)

sealed interface SchneaggguessSelectorAction {
    data object OnRetryClick : SchneaggguessSelectorAction
}
