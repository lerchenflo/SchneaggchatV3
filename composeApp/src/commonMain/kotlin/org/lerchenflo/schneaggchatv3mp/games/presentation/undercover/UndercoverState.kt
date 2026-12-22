package org.lerchenflo.schneaggchatv3mp.games.presentation.undercover

import org.lerchenflo.schneaggchatv3mp.games.domain.GamePlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverGame
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverSetup
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoreUploadState

/** Steps of re-checking one's own word mid-game; never persisted, so a restored game never shows a word. */
enum class SniffStep {
    CLOSED,
    SELECT_PLAYER,
    CONFIRM_IDENTITY,
    REVEAL
}

data class UndercoverState(
    val setup: UndercoverSetup = UndercoverSetup(),
    /** False until the word list for the current language was loaded; no game can start before that. */
    val wordListReady: Boolean = false,

    val autoHideEnabled: Boolean = false,
    val autoHideSeconds: Int = 5,
    val mrWhiteTipEnabled: Boolean = false,

    val game: UndercoverGame = UndercoverGame(),

    /** The word the player in front of the screen is allowed to see, null for Mr. White. */
    val revealWord: String? = null,
    val revealMrWhiteTip: String? = null,

    val mrWhiteGuessInput: String = "",

    val showRulesDialog: Boolean = false,
    val showPlayerSelector: Boolean = false,

    val sniffStep: SniffStep = SniffStep.CLOSED,
    val sniffPlayerId: String? = null,
    /** Word and tip of the sniffing player, only filled once they confirmed their identity. */
    val sniffWord: String? = null,
    val sniffMrWhiteTip: String? = null,

    val highscoreUpload: HighscoreUploadState = HighscoreUploadState(),
) {
    val sniffPlayer: UndercoverPlayer? get() = game.players.firstOrNull { it.id == sniffPlayerId }

    val canStartGame: Boolean get() = wordListReady && setup.isPlayable

    fun withoutSniff(): UndercoverState =
        copy(sniffStep = SniffStep.CLOSED, sniffPlayerId = null, sniffWord = null, sniffMrWhiteTip = null)
}

sealed interface UndercoverAction {
    // Setup
    data object OnShowPlayerSelector : UndercoverAction
    data object OnHidePlayerSelector : UndercoverAction
    data class OnPlayersSelected(val players: List<GamePlayer>) : UndercoverAction
    data class OnRemoveSetupPlayer(val name: String) : UndercoverAction
    data object OnIncrementMrWhiteCount : UndercoverAction
    data object OnDecrementMrWhiteCount : UndercoverAction
    data object OnIncrementUndercoverCount : UndercoverAction
    data object OnDecrementUndercoverCount : UndercoverAction
    data class OnToggleAutoHide(val enabled: Boolean) : UndercoverAction
    data object OnIncrementAutoHideSeconds : UndercoverAction
    data object OnDecrementAutoHideSeconds : UndercoverAction
    data class OnToggleMrWhiteTip(val enabled: Boolean) : UndercoverAction
    data object OnShowRules : UndercoverAction
    data object OnHideRules : UndercoverAction
    data object OnStartGame : UndercoverAction

    // Round
    data object OnConfirmPlayerIdentity : UndercoverAction
    data object OnHideAndPassPhone : UndercoverAction
    data object OnPickRandomStarter : UndercoverAction
    data object OnConfirmStarter : UndercoverAction
    data object OnStartVoting : UndercoverAction
    data class OnSelectVote(val playerId: String) : UndercoverAction
    data object OnConfirmVote : UndercoverAction
    data object OnContinueAfterVotingResult : UndercoverAction
    data class OnMrWhiteGuessChange(val guess: String) : UndercoverAction
    data object OnSubmitMrWhiteGuess : UndercoverAction
    data object OnRestartWithSamePlayers : UndercoverAction
    data object OnResetGame : UndercoverAction

    // Sniff
    data object OnOpenSniff : UndercoverAction
    data class OnSelectSniffPlayer(val playerId: String) : UndercoverAction
    data object OnConfirmSniffIdentity : UndercoverAction
    data object OnCloseSniff : UndercoverAction

    // Leaderboard
    data object OnUploadHighscores : UndercoverAction
    data object OnDeclineHighscoreUpload : UndercoverAction

    /** The screen is left (e.g. a chat opened from a notification): keep the running game. */
    data object OnLeave : UndercoverAction
}
