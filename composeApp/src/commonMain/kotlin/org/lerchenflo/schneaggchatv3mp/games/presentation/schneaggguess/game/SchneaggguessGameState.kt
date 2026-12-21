package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGame
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPhoto
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoresState
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText

data class SchneaggguessGameState(
    val isStarting: Boolean = true,
    /** The game could not be started (offline, server or Mapillary down); the screen offers a retry. */
    val startError: UiText? = null,
    val region: SchneaggguessRegion? = null,
    val game: SchneaggguessGame? = null,
    /** Null until the setting is read; the maps wait for it. */
    val mapStyle: MapStyleSetting? = null,
    /** Placed on the map but not confirmed with Guess yet. */
    val pendingGuess: LatLong? = null,
    val isPhotoLoaded: Boolean = false,
    val photoLoadFailed: Boolean = false,
    /** Bumped by Retry so the photo is requested again. */
    val photoLoadAttempt: Int = 0,
    /** Round whose result is shown; null while the player is guessing. */
    val resultRound: Int? = null,
    val isGameOver: Boolean = false,
    /** Today's ranking under the daily's result; null for region games. */
    val dailyRanking: HighscoresState? = null,
) {
    val currentPhoto: SchneaggguessPhoto? get() = game?.currentPhoto

    val canGuess: Boolean get() = pendingGuess != null && isPhotoLoaded && resultRound == null
}

sealed interface SchneaggguessGameAction {
    data object OnStartRetryClick : SchneaggguessGameAction
    data object OnPhotoLoaded : SchneaggguessGameAction
    data object OnPhotoLoadFailed : SchneaggguessGameAction
    data object OnPhotoRetryClick : SchneaggguessGameAction
    data class OnMapClick(val position: LatLong) : SchneaggguessGameAction
    data object OnGuessClick : SchneaggguessGameAction
    data object OnNextRoundClick : SchneaggguessGameAction
    data object OnDailyRankingRetryClick : SchneaggguessGameAction
}
