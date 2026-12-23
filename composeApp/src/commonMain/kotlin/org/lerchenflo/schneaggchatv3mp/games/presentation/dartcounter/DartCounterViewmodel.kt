package org.lerchenflo.schneaggchatv3mp.games.presentation.dartcounter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSave
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.dartCounterDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.dartcounter.DART_COUNTER_SNAPSHOT_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.dartcounter.DartCounterSnapshot
import org.lerchenflo.schneaggchatv3mp.games.domain.dartcounter.DartEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.dartcounter.DartGame
import org.lerchenflo.schneaggchatv3mp.games.domain.dartcounter.DartMove
import org.lerchenflo.schneaggchatv3mp.games.domain.dartcounter.DartSegment
import org.lerchenflo.schneaggchatv3mp.games.domain.dartcounter.findCheckouts
import org.lerchenflo.schneaggchatv3mp.games.domain.dartcounter.toGame
import org.lerchenflo.schneaggchatv3mp.games.domain.dartcounter.toSnapshot
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoreUploadController
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoreUploadStatus

class DartCounterViewModel(
    gameSaveRepository: GameSaveRepository,
    gameHighscoreRepository: GameHighscoreRepository,
) : ViewModel() {

    private val engine = DartEngine()

    private val _state = MutableStateFlow(DartCounterState())
    val state = _state.asStateFlow()

    /** The running leg; the UI reads its projection in [state]. */
    private var game: DartGame? = null

    private val highscoreUpload = HighscoreUploadController(
        game = GameId.DART_COUNTER,
        repository = gameHighscoreRepository,
        scope = viewModelScope,
    )

    private val saveSession = GameSaveSession(
        game = GameId.DART_COUNTER,
        serializer = DartCounterSnapshot.serializer(),
        schemaVersion = DART_COUNTER_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )

    init {
        saveSession.bind(snapshot = ::snapshotOrNull, onRestore = ::restore, onAppBackgrounded = {})
        viewModelScope.launch {
            highscoreUpload.state.collect { upload -> _state.update { it.copy(highscoreUpload = upload) } }
        }
    }

    fun onAction(action: DartCounterAction) {
        when (action) {
            DartCounterAction.OnAddPlayersClick -> _state.update { it.copy(showPlayerSetup = true) }
            DartCounterAction.OnPlayerSetupDismiss -> _state.update { it.copy(showPlayerSetup = false) }
            is DartCounterAction.OnPlayersSelected ->
                _state.update { it.copy(selectedPlayers = action.players, showPlayerSetup = false) }

            DartCounterAction.OnConfigureGameClick -> _state.update { it.copy(showGameConfig = true) }
            DartCounterAction.OnGameConfigDismiss -> _state.update { it.copy(showGameConfig = false) }
            DartCounterAction.OnConfirmStartGame -> startGame()
            is DartCounterAction.OnCountdownSelect -> _state.update { it.copy(selectedCountdown = action.countdown) }
            is DartCounterAction.OnInModeSelect -> _state.update { it.copy(selectedInMode = action.mode) }
            is DartCounterAction.OnOutModeSelect -> _state.update { it.copy(selectedOutMode = action.mode) }

            DartCounterAction.OnStopGameClick -> _state.update { it.copy(showStopGameDialog = true) }
            DartCounterAction.OnStopGameDismiss -> _state.update { it.copy(showStopGameDialog = false) }
            DartCounterAction.OnConfirmStopGame -> stopGame()
            DartCounterAction.OnPlayAgainClick -> playAgain()
            DartCounterAction.OnLeaveScreen -> saveSession.persistNow()

            DartCounterAction.OnHighscoresClick -> _state.update { it.copy(showHighscores = true) }
            DartCounterAction.OnHighscoresDismiss -> _state.update { it.copy(showHighscores = false) }

            is DartCounterAction.OnMultiplierSelect ->
                _state.update { it.copy(selectedMultiplier = action.multiplier) }
            is DartCounterAction.OnDartThrow -> throwDart(action.segment)
            DartCounterAction.OnUndoThrow -> undoLastThrow()

            DartCounterAction.OnUploadHighscores -> highscoreUpload.upload()
            DartCounterAction.OnDeclineHighscoreUpload -> highscoreUpload.decline()
        }
    }

    private fun startGame() {
        val setup = _state.value
        if (!setup.canStartGame) return
        highscoreUpload.reset()
        _state.update {
            it.copy(
                gameStarted = true,
                showPlayerSetup = false,
                showGameConfig = false,
                selectedMultiplier = DartMultiplier.SINGLE,
            )
        }
        showGame(
            engine.newGame(
                players = setup.selectedPlayers,
                countdown = setup.selectedCountdown,
                inMode = setup.selectedInMode,
                outMode = setup.selectedOutMode,
            )
        )
    }

    /**
     * A new leg with the same players and rules after a finished one. The first thrower moves one
     * place on, like alternating legs in darts.
     */
    private fun playAgain() {
        if (game?.gameOver != true) return
        _state.update { it.copy(selectedPlayers = it.selectedPlayers.drop(1) + it.selectedPlayers.take(1)) }
        startGame()
    }

    private fun stopGame() {
        saveSession.clear()
        highscoreUpload.reset()
        game = null
        _state.update {
            it.copy(
                gameStarted = false,
                gameOver = false,
                players = emptyList(),
                finisherNames = emptyList(),
                selectedPlayers = emptyList(),
                turnDarts = emptyList(),
                checkout = emptyList(),
                alternativeCheckout = emptyList(),
                canUndo = false,
                showStopGameDialog = false,
                selectedMultiplier = DartMultiplier.SINGLE,
            )
        }
    }

    private fun throwDart(segment: DartSegment) {
        val current = game ?: return
        val updated = engine.apply(current, DartMove.Throw(segment))
        // Every pad press falls back to single, so a double/triple is always a deliberate choice
        _state.update { it.copy(selectedMultiplier = DartMultiplier.SINGLE) }
        showGame(updated)
        // On the board of the leg's countdown, but only uploaded if the user confirms
        if (!engine.isOver(current) && engine.isOver(updated)) {
            highscoreUpload.offer(dartCounterDifficulty(updated.countdown), engine.results(updated))
        }
    }

    private fun undoLastThrow() {
        val current = game ?: return
        // The leg is already on the leaderboard - re-throwing the winning dart would upload it twice
        if (highscoreUpload.state.value.status == HighscoreUploadStatus.UPLOADED) return
        if (!current.canUndo) return
        showGame(engine.apply(current, DartMove.UndoThrow))
        // The finish was taken back, so there is no final result to upload anymore
        highscoreUpload.reset()
    }

    /** Makes [updated] the running leg and copies everything the UI needs from it into the state. */
    private fun showGame(updated: DartGame) {
        game = updated
        val current = updated.currentPlayer
        val dartsLeft = updated.dartsLeft
        val checkouts =
            if (!updated.gameOver && dartsLeft > 0) findCheckouts(current.score, dartsLeft, updated.doubleOut)
            else emptyList()

        _state.update { state ->
            state.copy(
                gameOver = updated.gameOver,
                players = updated.players.mapIndexed { index, player ->
                    player.toDartPlayerUi(
                        countdown = updated.countdown,
                        isCurrent = index == updated.currentPlayerIndex && !updated.gameOver,
                    )
                },
                finisherNames = updated.finishers.map { it.player.name },
                currentPlayerName = current.player.name,
                currentPlayerScore = current.score,
                currentPlayerIndex = updated.currentPlayerIndex,
                dartsLeft = dartsLeft,
                turnDarts = updated.dartsThisTurn,
                turnTotal = updated.turnTotal,
                needsDoubleIn = !current.hasOpened && !updated.gameOver,
                checkout = checkouts.firstOrNull().orEmpty(),
                alternativeCheckout = checkouts.getOrNull(1).orEmpty(),
                canUndo = updated.canUndo,
            )
        }
    }

    // ─── Persistence ──────────────────────────────────────────────────────────

    /** Null when there is no leg worth keeping (not started or already over). */
    private fun snapshotOrNull(): DartCounterSnapshot? = game?.takeUnless(engine::isOver)?.toSnapshot()

    private fun restore(save: GameSave<DartCounterSnapshot>) {
        val restored = save.data.toGame()?.let(engine::resume) ?: return
        if (engine.isOver(restored)) return

        _state.update {
            it.copy(
                gameStarted = true,
                selectedPlayers = restored.players.map { player -> player.player },
                selectedCountdown = restored.countdown,
                selectedInMode = restored.inMode,
                selectedOutMode = restored.outMode,
            )
        }
        showGame(restored)
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope is already cancelled here; the write runs on the application scope
        saveSession.persistNow()
    }
}
