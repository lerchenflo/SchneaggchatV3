package org.lerchenflo.schneaggchatv3mp.games.presentation.yatzi

import org.lerchenflo.schneaggchatv3mp.games.domain.GamePlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziCategory
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziGame
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoreUploadState

data class YatziState(
    /** Picked on the setup screen; they also play the next game. */
    val players: List<GamePlayer> = emptyList(),
    /** The running or just finished game, null while setting up. */
    val game: YatziGame? = null,
    val showPlayerSelector: Boolean = false,
    /** True right after a stored game was restored, so the screen opens it instead of the setup. */
    val openRestoredGame: Boolean = false,
    val highscoreUpload: HighscoreUploadState = HighscoreUploadState(),
) {
    val gameStarted: Boolean get() = game != null
}

sealed interface YatziAction {
    data object OnShowPlayerSelector : YatziAction
    data object OnHidePlayerSelector : YatziAction
    data class OnPlayersSelected(val players: List<GamePlayer>) : YatziAction
    data object OnStartGame : YatziAction
    data object OnRestartGame : YatziAction
    data object OnResetAll : YatziAction
    data object OnEndGameToSetup : YatziAction
    data object OnRestoredGameOpened : YatziAction
    /** The screen is left (e.g. opening a chat from a notification): keep the running game. */
    data object OnLeaveScreen : YatziAction

    data object OnRollDice : YatziAction
    data class OnToggleDie(val index: Int) : YatziAction
    data class OnSelectCategory(val category: YatziCategory) : YatziAction

    data object OnUploadHighscores : YatziAction
    data object OnDeclineHighscoreUpload : YatziAction
}
