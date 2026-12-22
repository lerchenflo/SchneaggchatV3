package org.lerchenflo.schneaggchatv3mp.games.presentation.jasscounter

import org.lerchenflo.schneaggchatv3mp.games.domain.GamePlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JASS_DEFAULT_TARGET
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JASS_MIN_DECKS
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JASS_MIN_TEAMS
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassConfig
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassGame
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassInputMode
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassTeam
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoreUploadState
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoreUploadStatus

/** One team card in the setup; [id] stays stable while teams are added and removed. */
data class JassTeamSetup(
    val id: Int,
    val name: String = "",
    val players: List<GamePlayer> = emptyList(),
) {
    fun toTeam() = JassTeam(name = displayName, players = players)

    /** A typed name wins; without one the team is called after its players. */
    val displayName: String get() = name.trim().ifEmpty { players.joinToString(" & ") { it.name } }
}

data class JassSetup(
    val teams: List<JassTeamSetup> = List(JASS_MIN_TEAMS) { JassTeamSetup(id = it) },
    val decks: Int = JASS_MIN_DECKS,
    val target: Int = JASS_DEFAULT_TARGET,
    val inputMode: JassInputMode = JassInputMode.AUTO,
) {
    val canStart: Boolean
        get() = teams.size >= JASS_MIN_TEAMS && teams.all { it.players.isNotEmpty() } && target > 0

    fun toConfig() = JassConfig(decks = decks, target = target, inputMode = inputMode)

    /** Id for the next team card, never reused while the setup lives. */
    val nextTeamId: Int get() = (teams.maxOfOrNull { it.id } ?: -1) + 1
}

/** One team as the scoreboard shows it. */
data class JassTeamUi(
    val name: String,
    val playerNames: String,
    val total: Int,
    val missing: Int,
    val isLeading: Boolean,
    val isWinner: Boolean,
)

/** One line of the round history: every team's points of that round. */
data class JassRoundUi(
    val number: Int,
    val teamPoints: List<Int>,
)

data class JassCounterState(
    val setup: JassSetup = JassSetup(),
    /** Null while setting up. */
    val game: JassGame? = null,
    val roundDraft: JassRoundDraft? = null,

    // Dialogs
    /** Id of the team whose players are being picked. */
    val playerSelectorTeamId: Int? = null,
    val showWeisInfo: Boolean = false,
    val showStoeckInfo: Boolean = false,
    val showHighscores: Boolean = false,
    val highscoreUpload: HighscoreUploadState = HighscoreUploadState(),
) {
    val teamsUi: List<JassTeamUi>
        get() {
            val running = game ?: return emptyList()
            val totals = running.teamTotals
            val best = totals.maxOrNull()
            val winner = running.winnerIndex
            return running.teams.mapIndexed { index, team ->
                JassTeamUi(
                    name = team.name,
                    playerNames = team.players.joinToString(", ") { it.name },
                    total = totals[index],
                    missing = (running.config.target - totals[index]).coerceAtLeast(0),
                    isLeading = totals[index] == best && totals[index] > 0,
                    isWinner = index == winner,
                )
            }
        }

    /** Newest round first, so the last entry is right below the scoreboard. */
    val roundsUi: List<JassRoundUi>
        get() = game?.rounds.orEmpty()
            .mapIndexed { index, round -> JassRoundUi(number = index + 1, teamPoints = round.entries.map { it.total }) }
            .asReversed()

    val winnerName: String? get() = game?.let { running -> running.winnerIndex?.let { running.teams[it].name } }

    /** Once the result is on the leaderboard the rounds stay as they are, so it can't be uploaded twice. */
    val roundsLocked: Boolean get() = highscoreUpload.status == HighscoreUploadStatus.UPLOADED
}

sealed interface JassCounterAction {
    // Setup
    data object OnAddTeam : JassCounterAction
    data class OnRemoveTeam(val teamId: Int) : JassCounterAction
    data class OnTeamNameChange(val teamId: Int, val name: String) : JassCounterAction
    data class OnPickPlayers(val teamId: Int) : JassCounterAction
    data object OnPlayerSelectorDismiss : JassCounterAction
    data class OnPlayersSelected(val players: List<GamePlayer>) : JassCounterAction
    data class OnDecksChange(val decks: Int) : JassCounterAction
    data class OnTargetChange(val target: Int) : JassCounterAction
    data class OnInputModeChange(val mode: JassInputMode) : JassCounterAction
    data object OnStartGame : JassCounterAction

    // Rounds
    data object OnAddRoundClick : JassCounterAction
    data class OnRoundClick(val index: Int) : JassCounterAction
    data object OnRoundDismiss : JassCounterAction
    data class OnTrickPointsChange(val team: Int, val text: String) : JassCounterAction
    data class OnWeisChange(val team: Int, val text: String) : JassCounterAction
    data class OnWeisPresetClick(val team: Int, val points: Int) : JassCounterAction
    data class OnStoeckToggle(val team: Int) : JassCounterAction
    data class OnMatchToggle(val team: Int) : JassCounterAction
    data object OnSaveRound : JassCounterAction
    data object OnDeleteRound : JassCounterAction

    // Game
    data object OnPlayAgain : JassCounterAction
    data object OnResetGame : JassCounterAction
    /** The screen is left; the running game is kept for the next visit. */
    data object OnLeave : JassCounterAction

    // Info and leaderboard
    data object OnWeisInfoClick : JassCounterAction
    data object OnStoeckInfoClick : JassCounterAction
    data object OnInfoDismiss : JassCounterAction
    data object OnHighscoresClick : JassCounterAction
    data object OnHighscoresDismiss : JassCounterAction
    data object OnUploadHighscores : JassCounterAction
    data object OnDeclineHighscoreUpload : JassCounterAction
}
