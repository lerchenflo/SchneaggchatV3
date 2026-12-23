package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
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
    /** Says that this is the daily, before its first round; the round time waits for it. */
    val isDailyIntroShown: Boolean = false,
    /** Today's ranking under the daily's result; null for region games. */
    val dailyRanking: HighscoresState? = null,
    /** How a finished region game did on the region's all-time board; null until known, or outside its top 20. */
    val regionStanding: SchneaggguessStanding? = null,
    /** The other players' guesses in the daily by round (plan decision 91); empty for region games. */
    val playerPins: Map<Int, List<SchneaggguessPlayerPin>> = emptyMap(),
    val pinFilter: SchneaggguessPinFilter = SchneaggguessPinFilter.ALL,
) {
    val currentPhoto: SchneaggguessPhoto? get() = game?.currentPhoto

    /** The next round's photo, once the current one is there: both at once would slow this round down. */
    val photoToPreload: SchneaggguessPhoto?
        get() {
            if (game == null || !isPhotoLoaded) return null
            // The guess of the round whose result is shown is already in the game
            val nextIndex = if (resultRound != null) game.guesses.size else game.guesses.size + 1
            return game.photos.getOrNull(nextIndex)
        }

    val canGuess: Boolean get() = pendingGuess != null && isPhotoLoaded && resultRound == null
}

/** The player's place with their best game; [isNewRecord] when that is the game just played. */
data class SchneaggguessStanding(val rank: Int, val bestScore: Long, val isNewRecord: Boolean)

/** Another player's guess of one daily round, shown with a line to the photo spot. */
data class SchneaggguessPlayerPin(
    val round: Int,
    val player: UserIdentity,
    val isFriend: Boolean,
    val guess: LatLong,
    val actual: LatLong,
    val points: Int,
    val distanceMeters: Double,
)

/** Another player's pin while the round still runs, only seen by who watches. [isConfirmed]: it can't move any more. */
data class SchneaggguessLivePin(val player: UserIdentity, val position: LatLong, val isConfirmed: Boolean)

/** Whose guesses the result maps of the daily show. */
enum class SchneaggguessPinFilter {
    ALL,
    FRIENDS;

    fun shows(pin: SchneaggguessPlayerPin): Boolean = this == ALL || pin.isFriend
}

sealed interface SchneaggguessGameAction {
    data object OnStartRetryClick : SchneaggguessGameAction
    data object OnDailyIntroDismiss : SchneaggguessGameAction
    data object OnPhotoLoaded : SchneaggguessGameAction
    data object OnPhotoLoadFailed : SchneaggguessGameAction
    data object OnPhotoRetryClick : SchneaggguessGameAction
    data class OnMapClick(val position: LatLong) : SchneaggguessGameAction
    data object OnGuessClick : SchneaggguessGameAction
    data object OnNextRoundClick : SchneaggguessGameAction
    data object OnDailyRankingRetryClick : SchneaggguessGameAction
    data object OnRestartClick : SchneaggguessGameAction
    data class OnPinFilterChange(val filter: SchneaggguessPinFilter) : SchneaggguessGameAction
}
