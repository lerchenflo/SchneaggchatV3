package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.leaderboard
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.ConquestTier
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.RegionLevel
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGame
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegionOverview
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoresState
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText

/** The two ways to pick a region. */
enum class SchneaggguessSelectorView { MAP, LIST }

data class SchneaggguessSelectorState(
    val isLoading: Boolean = true,
    /** Set when the region list could not be loaded; the screen offers a retry. */
    val loadError: UiText? = null,
    /** From the widest level to the smallest, only levels that have regions. */
    val regionsByLevel: Map<RegionLevel, List<SchneaggguessRegion>> = emptyMap(),
    /** Regions missing here were never played (or the overview could not be loaded). */
    val regionOverviews: Map<String, SchneaggguessRegionOverview> = emptyMap(),
    val conquestTiers: Map<String, ConquestTier> = emptyMap(),
    /** Null until the setting is read; the map waits for it. */
    val mapStyle: MapStyleSetting? = null,
    /** The region sheet is open while a region is selected. */
    val selectedRegionId: String? = null,
    /** All-time board of the selected region. */
    val regionLeaderboard: HighscoresState = schneaggguessBoardState(),
    val view: SchneaggguessSelectorView = SchneaggguessSelectorView.MAP,
    /** The game explain screen, shown each time the screen opens (plan decision 72). */
    val isExplanationShown: Boolean = true,
    val regionSearchQuery: String = "",
    /** Area the camera should move to once (a region picked in the list), cleared after. */
    val cameraFit: List<LatLong>? = null,
    /** The unfinished region game, offered as 'Continue' on top. */
    val savedGame: SchneaggguessGame? = null,
    /** Region the player wants to start while another region's game is saved; the screen asks first. */
    val regionToConfirm: String? = null,
    /** Today's daily; null until loaded or when the server has none. */
    val daily: SchneaggguessDailyCard? = null,
    /** Everyone who finished today's daily. */
    val dailyRanking: HighscoresState = schneaggguessBoardState(isLoading = true),
    /** The whole ranking in a sheet, where the screen only has room for the best few. */
    val isDailyRankingOpen: Boolean = false,
    /** What to do on the map; goes away with the first tap (plan decision 97). */
    val isMapHintShown: Boolean = true,
    /** Zoom level the map shows; kings are loaded for its regions only. */
    val visibleLevel: RegionLevel? = null,
    /** The all-time #1 of each region on [visibleLevel], keyed by region id (plan decision 16). */
    val kings: Map<String, SchneaggguessKing> = emptyMap(),
) {
    val selectedRegion: SchneaggguessRegion? get() = regionById(selectedRegionId)

    val savedGameRegion: SchneaggguessRegion? get() = regionById(savedGame?.regionId)

    /** Region id to the user id of its king, for the regions of [visibleLevel]. */
    val kingUserIdsByRegion: Map<String, String>
        get() = regionsByLevel.regionsWithKing(visibleLevel)
            .mapNotNull { region -> regionOverviews[region.id]?.kingUserId?.let { region.id to it } }
            .toMap()

    private fun regionById(id: String?): SchneaggguessRegion? =
        id?.let { regionsByLevel.values.flatten().firstOrNull { region -> region.id == it } }
}

/** The areas the map draws at this level: under the few towns all municipalities stay, or most places would be gone. */
val RegionLevel.areaLevel: RegionLevel
    get() = if (this == RegionLevel.TOWN) RegionLevel.MUNICIPALITY else this

/** The regions on the map at [level], without a municipality whose town is shown too: their kings would overlap. */
fun Map<RegionLevel, List<SchneaggguessRegion>>.regionsWithKing(level: RegionLevel?): List<SchneaggguessRegion> {
    if (level == null) return emptyList()
    val regions = setOf(level.areaLevel, level).flatMap { this[it].orEmpty() }
    val parentIds = regions.mapNotNullTo(mutableSetOf()) { it.parentId }
    return regions.filterNot { it.id in parentIds }
}

/** Today's daily: still running, or [isOver]. */
data class SchneaggguessDailyCard(
    val game: SchneaggguessGame,
    val isOver: Boolean,
)

/** A region's all-time #1: name and picture like everywhere else in the app, and the score that made them king. */
data class SchneaggguessKing(
    val identity: UserIdentity,
    val bestScore: Long,
)

fun schneaggguessBoardState(isLoading: Boolean = false): HighscoresState = HighscoresState(
    game = GameId.SCHNEAGGGUESS,
    spec = GameId.SCHNEAGGGUESS.leaderboard,
    isLoading = isLoading,
)

sealed interface SchneaggguessSelectorAction {
    data object OnRetryClick : SchneaggguessSelectorAction
    /** A tap on the map outside every region, or on the hint itself. */
    data object OnMapClick : SchneaggguessSelectorAction
    data class OnMapRegionClick(val regionId: String) : SchneaggguessSelectorAction
    data class OnListRegionClick(val regionId: String) : SchneaggguessSelectorAction
    data object OnRegionSheetDismiss : SchneaggguessSelectorAction
    data class OnPlayClick(val regionId: String) : SchneaggguessSelectorAction
    data object OnLeaderboardRetryClick : SchneaggguessSelectorAction
    data class OnViewChange(val view: SchneaggguessSelectorView) : SchneaggguessSelectorAction
    data class OnRegionSearchChange(val query: String) : SchneaggguessSelectorAction
    data object OnCameraFitHandled : SchneaggguessSelectorAction
    data object OnExplanationDismiss : SchneaggguessSelectorAction
    data object OnContinueClick : SchneaggguessSelectorAction
    data object OnNewGameConfirm : SchneaggguessSelectorAction
    data object OnNewGameDismiss : SchneaggguessSelectorAction
    data object OnOpenDailyClick : SchneaggguessSelectorAction
    data object OnDailyCornerClick : SchneaggguessSelectorAction
    data object OnDailyRankingDismiss : SchneaggguessSelectorAction
    data object OnDailyRankingRetryClick : SchneaggguessSelectorAction
    data object OnScreenResumed : SchneaggguessSelectorAction
    data class OnVisibleLevelChange(val level: RegionLevel) : SchneaggguessSelectorAction
}
