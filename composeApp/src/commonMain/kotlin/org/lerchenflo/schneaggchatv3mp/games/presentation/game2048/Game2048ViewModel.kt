package org.lerchenflo.schneaggchatv3mp.games.presentation.game2048

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficultyRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSave
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.game2048.GAME_2048_SNAPSHOT_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.game2048.Game2048Engine
import org.lerchenflo.schneaggchatv3mp.games.domain.game2048.Game2048Game
import org.lerchenflo.schneaggchatv3mp.games.domain.game2048.Game2048Snapshot
import org.lerchenflo.schneaggchatv3mp.games.domain.game2048.MoveDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.game2048.toGame
import org.lerchenflo.schneaggchatv3mp.games.domain.game2048.toSnapshot
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameScoreSubmitter
import org.lerchenflo.schneaggchatv3mp.games.presentation.PausableGameTimer

class Game2048ViewModel(
    gameHighscoreRepository: GameHighscoreRepository,
    gameSaveRepository: GameSaveRepository,
    private val gameDifficultyRepository: GameDifficultyRepository,
) : ViewModel() {

    private val engine = Game2048Engine()

    private val _state = MutableStateFlow(Game2048State())
    val state = _state.asStateFlow()

    private val saveSession = GameSaveSession(
        game = GameId.GAME_2048,
        serializer = Game2048Snapshot.serializer(),
        schemaVersion = GAME_2048_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )
    /** The screen waits for this before auto-starting a run, so a restored one is never overwritten. */
    val restoreChecked = saveSession.restoreChecked

    private val scoreSubmitter = GameScoreSubmitter(GameId.GAME_2048, gameHighscoreRepository, viewModelScope)

    private val timer = PausableGameTimer(
        scope = viewModelScope,
        isPaused = { _state.value.isPaused },
        onTick = { elapsed -> _state.update { it.copy(elapsedMillis = elapsed) } },
    )

    init {
        saveSession.bind(
            snapshot = ::snapshotOrNull,
            onRestore = ::restore,
            onAppBackgrounded = ::pause,
            difficulty = { _state.value.game.difficulty },
        )
    }

    fun onAction(action: Game2048Action) {
        when (action) {
            is Game2048Action.Common -> onCommonAction(action.action)
            is Game2048Action.Move -> move(action.direction)
        }
    }

    private fun onCommonAction(action: CommonGameAction) {
        when (action) {
            CommonGameAction.Start, CommonGameAction.Restart -> startGame()
            CommonGameAction.Stop -> stopGame()
            CommonGameAction.TogglePause -> togglePause()
            CommonGameAction.Leave -> {
                pause()
                saveSession.persistNow()
            }
        }
    }

    private fun startGame() {
        _state.value = Game2048State(
            game = engine.newGame(gameDifficultyRepository.selected.value),
            isStarted = true,
        )
        timer.start()
    }

    private fun stopGame() {
        timer.stop()
        saveSession.clear()
        _state.value = Game2048State()
    }

    private fun togglePause() {
        if (!_state.value.isRunning) return
        _state.update { it.copy(isPaused = !it.isPaused) }
    }

    private fun pause() {
        if (!_state.value.isRunning) return
        _state.update { it.copy(isPaused = true) }
    }

    private fun move(direction: MoveDirection) {
        val current = _state.value
        if (!current.acceptsMoves) return
        val game = engine.apply(current.game, direction)
        _state.update { it.copy(game = game) }
        if (engine.isOver(game)) finishRun(game)
    }

    private fun finishRun(game: Game2048Game) {
        timer.stop()
        saveSession.clear()
        scoreSubmitter.submit(game.difficulty, engine.score(game), timer.elapsedNow())
    }

    /** Null when there is no run worth keeping (not started, already over, or score is 0). */
    private fun snapshotOrNull(): Game2048Snapshot? {
        val current = _state.value
        if (!current.isRunning || current.game.score == 0) return null
        return current.game.toSnapshot(current.elapsedMillis)
    }

    /** Brings a saved run back paused; the timer waits until the user resumes. */
    private fun restore(save: GameSave<Game2048Snapshot>) {
        _state.value = Game2048State(
            game = save.data.toGame(save.difficulty),
            isStarted = true,
            isPaused = true,
            elapsedMillis = save.data.elapsedMillis,
        )
        timer.start(fromElapsedMillis = save.data.elapsedMillis)
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope is already cancelled here; the write runs on the application scope
        saveSession.persistNow()
    }
}
