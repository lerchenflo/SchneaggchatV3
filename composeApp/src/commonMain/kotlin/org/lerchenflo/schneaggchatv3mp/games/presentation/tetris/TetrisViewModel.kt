package org.lerchenflo.schneaggchatv3mp.games.presentation.tetris

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficultyRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSave
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TETRIS_SNAPSHOT_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisGame
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisMove
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisSnapshot
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.toGame
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.toSnapshot
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameScoreSubmitter
import org.lerchenflo.schneaggchatv3mp.games.presentation.awaitResume
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

/** Granularity of the game loop in ms — small enough for the soft drop to react instantly. */
private const val LOOP_RESOLUTION = 25L

class TetrisViewModel(
    gameHighscoreRepository: GameHighscoreRepository,
    gameSaveRepository: GameSaveRepository,
    private val gameDifficultyRepository: GameDifficultyRepository,
) : ViewModel() {

    private val engine = TetrisEngine()

    private val _state = MutableStateFlow(TetrisState())
    val state = _state.asStateFlow()

    private val saveSession = GameSaveSession(
        game = GameId.TETRIS,
        serializer = TetrisSnapshot.serializer(),
        schemaVersion = TETRIS_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )
    /** The screen waits for this before auto-starting a run, so a restored one is never overwritten. */
    val restoreChecked = saveSession.restoreChecked

    private val scoreSubmitter = GameScoreSubmitter(GameId.TETRIS, gameHighscoreRepository, viewModelScope)

    private var gameLoopJob: Job? = null
    private var gameStartTime = 0L

    init {
        saveSession.bind(
            snapshot = ::snapshotOrNull,
            onRestore = ::restore,
            onAppBackgrounded = ::pause,
            difficulty = { _state.value.game.difficulty },
        )
    }

    fun onAction(action: TetrisAction) {
        when (action) {
            is TetrisAction.Common -> onCommonAction(action.action)
            is TetrisAction.Move -> move(action.move)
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
        gameStartTime = now()
        _state.value = TetrisState(
            game = engine.newGame(gameDifficultyRepository.selected.value),
            isStarted = true,
        )
        startGameLoop()
    }

    private fun stopGame() {
        gameLoopJob?.cancel()
        saveSession.clear()
        _state.value = TetrisState()
    }

    private fun togglePause() {
        if (!_state.value.isRunning) return
        _state.update { it.copy(isPaused = !it.isPaused) }
    }

    private fun pause() {
        if (!_state.value.isRunning) return
        _state.update { it.copy(isPaused = true, game = it.game.copy(isSoftDropping = false)) }
    }

    private fun move(move: TetrisMove) {
        val current = _state.value
        if (!current.isRunning || current.isPaused) return
        updateGame(engine.apply(current.game, move))
    }

    private fun updateGame(game: TetrisGame) {
        _state.update { it.copy(game = game) }
        if (engine.isOver(game)) finishRun(game)
    }

    private fun finishRun(game: TetrisGame) {
        gameLoopJob?.cancel()
        saveSession.clear()
        scoreSubmitter.submit(game.difficulty, engine.score(game), now() - gameStartTime)
    }

    /** Null when there is no run worth keeping: not started, already over, or an untouched board. */
    private fun snapshotOrNull(): TetrisSnapshot? {
        val current = _state.value
        if (!current.isRunning) return null
        // Not "score == 0": the score only moves on a line clear, so minutes of stacking can
        // legitimately sit at zero and used to be thrown away on every background
        if (current.game.score == 0 && current.game.isBoardEmpty) return null
        return current.game.toSnapshot()
    }

    /** Brings a saved run back paused; the game loop parks in awaitResume until the user resumes. */
    private fun restore(save: GameSave<TetrisSnapshot>) {
        val game = save.data.toGame(save.difficulty)
        gameStartTime = now() - game.elapsedMillis
        _state.value = TetrisState(game = game, isStarted = true, isPaused = true)
        startGameLoop()
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            while (_state.value.isRunning) {
                gameStartTime += awaitResume { _state.value.isPaused }
                _state.update { it.copy(game = it.game.copy(elapsedMillis = now() - gameStartTime)) }

                // Tick in small slices so starting a soft drop takes effect right
                // away instead of only after the current (slow) tick has elapsed.
                delay(LOOP_RESOLUTION.milliseconds)
                tick()
            }
        }
    }

    private fun tick() {
        val current = _state.value
        val ticked = engine.tick(current.game, LOOP_RESOLUTION)
        if (current.isPaused) {
            // Paused during this slice: the time counts, but the piece stays where it is
            _state.update { it.copy(game = it.game.copy(millisSinceFall = ticked.millisSinceFall)) }
        } else {
            updateGame(ticked)
        }
    }

    private fun now() = Clock.System.now().toEpochMilliseconds()

    override fun onCleared() {
        super.onCleared()
        gameLoopJob?.cancel()
        // viewModelScope is already cancelled here; the write runs on the application scope
        saveSession.persistNow()
    }
}
