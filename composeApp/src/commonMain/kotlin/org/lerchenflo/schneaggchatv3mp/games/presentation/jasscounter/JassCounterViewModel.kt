package org.lerchenflo.schneaggchatv3mp.games.presentation.jasscounter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GamePlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSave
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JASS_MIN_DECKS
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JASS_MIN_TEAMS
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassGame
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassInputMode
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoreUploadController

class JassCounterViewModel(
    gameSaveRepository: GameSaveRepository,
    gameHighscoreRepository: GameHighscoreRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(JassCounterState())

    private val highscoreUpload = HighscoreUploadController(
        game = GameId.JASS_COUNTER,
        repository = gameHighscoreRepository,
        scope = viewModelScope,
    )

    /** The leaderboard offer lives in its own holder, so it is folded into the screen state here. */
    val state = combine(_state, highscoreUpload.state) { state, upload ->
        state.copy(highscoreUpload = upload)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = JassCounterState(),
    )

    private val saveSession = GameSaveSession(
        game = GameId.JASS_COUNTER,
        serializer = JassCounterSnapshot.serializer(),
        schemaVersion = JASS_COUNTER_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )

    init {
        saveSession.start(onRestore = ::restore, onAppBackgrounded = ::persist)
    }

    fun onAction(action: JassCounterAction) {
        when (action) {
            JassCounterAction.OnAddTeam -> updateSetup { it.copy(teams = it.teams + JassTeamSetup(id = it.nextTeamId)) }
            is JassCounterAction.OnRemoveTeam -> removeTeam(action.teamId)
            is JassCounterAction.OnTeamNameChange -> updateTeam(action.teamId) { it.copy(name = action.name) }
            is JassCounterAction.OnPickPlayers -> _state.update { it.copy(playerSelectorTeamId = action.teamId) }
            JassCounterAction.OnPlayerSelectorDismiss -> _state.update { it.copy(playerSelectorTeamId = null) }
            is JassCounterAction.OnPlayersSelected -> onPlayersSelected(action.players)
            is JassCounterAction.OnDecksChange ->
                updateSetup { it.copy(decks = action.decks.coerceAtLeast(JASS_MIN_DECKS)) }
            is JassCounterAction.OnTargetChange -> updateSetup { it.copy(target = action.target.coerceAtLeast(0)) }
            is JassCounterAction.OnInputModeChange -> updateSetup { it.copy(inputMode = action.mode) }
            JassCounterAction.OnStartGame -> startGame()

            JassCounterAction.OnAddRoundClick -> openNewRound()
            is JassCounterAction.OnRoundClick -> openRound(action.index)
            JassCounterAction.OnRoundDismiss -> _state.update { it.copy(roundDraft = null) }
            is JassCounterAction.OnTrickPointsChange ->
                updateDraftEntry(action.team) { it.copy(trickText = action.text.toPointsText()) }
            is JassCounterAction.OnWeisChange ->
                updateDraftEntry(action.team) { it.copy(weisText = action.text.toPointsText()) }
            is JassCounterAction.OnWeisPresetClick ->
                updateDraftEntry(action.team) { it.copy(weisText = (it.weisPoints + action.points).toString()) }
            is JassCounterAction.OnStoeckToggle -> updateDraftEntry(action.team) { it.copy(hasStoeck = !it.hasStoeck) }
            is JassCounterAction.OnMatchToggle -> toggleMatch(action.team)
            JassCounterAction.OnSaveRound -> saveRound()
            JassCounterAction.OnDeleteRound -> deleteRound()

            JassCounterAction.OnPlayAgain -> playAgain()
            JassCounterAction.OnResetGame -> resetGame()

            JassCounterAction.OnWeisInfoClick -> _state.update { it.copy(showWeisInfo = true) }
            JassCounterAction.OnStoeckInfoClick -> _state.update { it.copy(showStoeckInfo = true) }
            JassCounterAction.OnInfoDismiss -> _state.update { it.copy(showWeisInfo = false, showStoeckInfo = false) }
            JassCounterAction.OnHighscoresClick -> _state.update { it.copy(showHighscores = true) }
            JassCounterAction.OnHighscoresDismiss -> _state.update { it.copy(showHighscores = false) }
            JassCounterAction.OnUploadHighscores -> highscoreUpload.upload()
            JassCounterAction.OnDeclineHighscoreUpload -> highscoreUpload.decline()
        }
    }

    // ─── Setup ────────────────────────────────────────────────────────────────

    private fun updateSetup(change: (JassSetup) -> JassSetup) = _state.update { it.copy(setup = change(it.setup)) }

    private fun updateTeam(teamId: Int, change: (JassTeamSetup) -> JassTeamSetup) = updateSetup { setup ->
        setup.copy(teams = setup.teams.map { if (it.id == teamId) change(it) else it })
    }

    private fun removeTeam(teamId: Int) = updateSetup { setup ->
        if (setup.teams.size <= JASS_MIN_TEAMS) setup else setup.copy(teams = setup.teams.filterNot { it.id == teamId })
    }

    /** A player plays in one team only, so picking them for this team takes them out of every other one. */
    private fun onPlayersSelected(players: List<GamePlayer>) {
        val teamId = _state.value.playerSelectorTeamId ?: return
        updateSetup { setup ->
            setup.copy(
                teams = setup.teams.map { team ->
                    if (team.id == teamId) team.copy(players = players)
                    else team.copy(players = team.players.filterNot { it in players })
                }
            )
        }
        _state.update { it.copy(playerSelectorTeamId = null) }
    }

    private fun startGame() {
        val setup = _state.value.setup
        if (!setup.canStart) return
        highscoreUpload.reset()
        setGame(JassGame(config = setup.toConfig(), teams = setup.teams.map { it.toTeam() }))
    }

    /** A new game with the same teams and rules. */
    private fun playAgain() {
        val running = _state.value.game ?: return
        highscoreUpload.reset()
        setGame(running.copy(rounds = emptyList()))
    }

    /** Back to the setup; the teams stay so they can be changed. */
    private fun resetGame() {
        highscoreUpload.reset()
        _state.update { it.copy(game = null, roundDraft = null) }
        saveSession.clear()
    }

    // ─── Rounds ───────────────────────────────────────────────────────────────

    private fun openNewRound() {
        val running = _state.value.game ?: return
        if (running.isOver) return
        _state.update { it.copy(roundDraft = JassRoundDraft.empty(running.teams.size)) }
    }

    private fun openRound(index: Int) {
        val current = _state.value
        val round = current.game?.rounds?.getOrNull(index) ?: return
        if (current.roundsLocked) return
        _state.update { it.copy(roundDraft = JassRoundDraft.of(round, index)) }
    }

    private fun updateDraftEntry(team: Int, change: (JassTeamDraft) -> JassTeamDraft) =
        _state.update { it.copy(roundDraft = it.roundDraft?.updateEntry(team, change)) }

    /** Only one team can take every trick, so marking one unmarks the others. */
    private fun toggleMatch(team: Int) = _state.update { state ->
        val draft = state.roundDraft ?: return@update state
        val turnOn = draft.entries.getOrNull(team)?.isMatch == false
        state.copy(
            roundDraft = draft.copy(
                entries = draft.entries.mapIndexed { index, entry -> entry.copy(isMatch = turnOn && index == team) }
            )
        )
    }

    private fun saveRound() {
        val current = _state.value
        val running = current.game ?: return
        val draft = current.roundDraft ?: return
        val round = draft.toRound(running.config) ?: return
        val editIndex = draft.editIndex
        setGame(if (editIndex == null) running.withRound(round) else running.withRoundReplaced(editIndex, round))
    }

    private fun deleteRound() {
        val current = _state.value
        val running = current.game ?: return
        val editIndex = current.roundDraft?.editIndex ?: return
        setGame(running.withRoundRemoved(editIndex))
    }

    /**
     * Every change of the game goes through here: closes the round sheet, saves the game and
     * offers the leaderboard when the winner changed (a new winner, or none after an edit).
     */
    private fun setGame(game: JassGame) {
        val previousWinner = _state.value.game?.winnerIndex
        _state.update { it.copy(game = game, roundDraft = null) }
        persist()
        val winner = game.winnerIndex
        if (winner == previousWinner) return
        highscoreUpload.reset()
        if (winner != null) offerHighscoreUpload(game, winner)
    }

    /** Every member of the winning team gets one win. */
    private fun offerHighscoreUpload(game: JassGame, winner: Int) {
        val results = game.teams[winner].players.map { it to 1L }
        highscoreUpload.offer(GameDifficulty.MEDIUM, results)
    }

    // ─── Save ─────────────────────────────────────────────────────────────────

    /** Leaving the screen or backgrounding the app keeps the running game for the next visit. */
    fun persist() = saveSession.persist(snapshotOrNull())

    /** Null without a running game; a finished one is not kept, its result was already offered. */
    private fun snapshotOrNull(): JassCounterSnapshot? {
        val running = _state.value.game ?: return null
        if (running.isOver) return null
        return running.toSnapshot()
    }

    private fun restore(save: GameSave<JassCounterSnapshot>) {
        val restored = save.data.toGameOrNull() ?: return
        if (restored.isOver) return
        _state.update {
            it.copy(
                game = restored,
                setup = JassSetup(
                    teams = restored.teams.mapIndexed { index, team ->
                        JassTeamSetup(id = index, name = team.name, players = team.players)
                    },
                    decks = restored.config.decks,
                    target = restored.config.target,
                    inputMode = restored.config.inputMode,
                ),
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope is already cancelled here; the write runs on the application scope
        persist()
    }
}
