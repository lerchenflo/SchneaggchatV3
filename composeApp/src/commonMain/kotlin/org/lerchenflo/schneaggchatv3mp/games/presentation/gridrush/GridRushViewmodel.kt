package org.lerchenflo.schneaggchatv3mp.games.presentation.gridrush

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.app.AppLifecycleManager
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficultyRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSave
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.gridrush.Cell
import org.lerchenflo.schneaggchatv3mp.games.domain.gridrush.GRIDRUSH_SNAPSHOT_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.gridrush.GridRushEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.gridrush.GridRushMove
import org.lerchenflo.schneaggchatv3mp.games.domain.gridrush.GridRushSnapshot
import org.lerchenflo.schneaggchatv3mp.games.domain.gridrush.toGame
import org.lerchenflo.schneaggchatv3mp.games.domain.gridrush.toSnapshot
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameScoreSubmitter
import org.lerchenflo.schneaggchatv3mp.games.presentation.PausableGameTimer
import org.lerchenflo.schneaggchatv3mp.utilities.format.today
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_daily_reset

class GridRushViewmodel(
    gameHighscoreRepository: GameHighscoreRepository,
    gameSaveRepository: GameSaveRepository,
    private val gameDifficultyRepository: GameDifficultyRepository,
) : ViewModel() {

    private val engine = GridRushEngine()

    /** Local day the current board was generated for (declared before the state, which sets it). */
    private var boardEpochDay = 0L

    private val _state = MutableStateFlow(freshState())
    val state = _state.asStateFlow()

    private val saveSession = GameSaveSession(
        game = GameId.GRIDRUSH,
        serializer = GridRushSnapshot.serializer(),
        schemaVersion = GRIDRUSH_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )
    /** The screen waits for this before auto-starting a run, so a restored one is never overwritten. */
    val restoreChecked = saveSession.restoreChecked

    private val scoreSubmitter = GameScoreSubmitter(GameId.GRIDRUSH, gameHighscoreRepository, viewModelScope)

    private val timer = PausableGameTimer(
        scope = viewModelScope,
        tickMillis = 100L,
        isPaused = { _state.value.isPaused },
        onTick = { elapsed -> _state.update { it.copy(elapsedMillis = elapsed) } },
    )

    /** Today's finished run while it is played again; it stays saved until the new run has a score. */
    private var finishedRun: GridRushState? = null

    init {
        saveSession.bind(
            snapshot = ::snapshotOrNull,
            onRestore = ::restore,
            onAppBackgrounded = ::pause,
            difficulty = { runToSave()?.difficulty ?: _state.value.difficulty },
        )
        viewModelScope.launch {
            // Coming back from the background may be on a new day
            AppLifecycleManager.appResumedEvent.collect { checkDayChanged() }
        }
    }

    fun onAction(action: GridRushAction) {
        when (action) {
            is GridRushAction.Common -> onCommonAction(action.action)
            GridRushAction.CheckDayChanged -> checkDayChanged()
            is GridRushAction.OnDragStart -> onDragStart(action.cell)
            is GridRushAction.OnDragMove -> onDragMove(action.cell)
            GridRushAction.OnDragEnd -> onDragEnd()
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

    /** Today's local daily board, not started yet. */
    private fun freshState(): GridRushState {
        boardEpochDay = today().toEpochDays()
        val difficulty = gameDifficultyRepository.selected.value
        return GridRushState(game = engine.newGame(boardEpochDay, difficulty), difficulty = difficulty)
    }

    /** The clock only starts on the first tile press, planning is free. */
    private fun startGame() {
        if (_state.value.game.isOver) finishedRun = _state.value
        timer.stop()
        _state.value = freshState().copy(isStarted = true)
    }

    /** Drops a running game. A board finished today stays, however the screen is left. */
    private fun stopGame() {
        if (_state.value.game.isOver) return
        timer.stop()
        _state.value = freshState()
        saveSession.persistNow()
    }

    private fun togglePause() {
        if (_state.value.isRunning) setPaused(!_state.value.isPaused)
    }

    private fun pause() {
        val current = _state.value
        // Only a running clock needs pausing; the free planning phase has nothing to freeze
        if (current.isRunning && current.clockStarted) setPaused(true)
    }

    /** Also drops a drag in progress, so resuming never leaves a half-committed chain. */
    private fun setPaused(isPaused: Boolean) {
        _state.update { it.copy(isPaused = isPaused, game = engine.apply(it.game, GridRushMove.DropChain)) }
    }

    private fun snapshotOrNull(): GridRushSnapshot? =
        runToSave()?.let { it.game.toSnapshot(it.elapsedMillis, it.clockStarted) }

    private fun runToSave(): GridRushState? =
        _state.value.takeIf { it.isStarted && it.game.score > 0 } ?: finishedRun

    /** Brings today's saved run (or result) back; a running clock comes back paused. */
    private fun restore(save: GameSave<GridRushSnapshot>) {
        val data = save.data
        boardEpochDay = save.epochDay
        val resumeClock = !data.isGameOver && data.timerStarted
        _state.value = GridRushState(
            game = data.toGame(),
            difficulty = save.difficulty,
            isStarted = true,
            clockStarted = data.timerStarted,
            isPaused = resumeClock,
            elapsedMillis = data.elapsedMillis,
        )
        if (resumeClock) timer.start(fromElapsedMillis = data.elapsedMillis)
    }

    /** The daily board changed underneath a run that is still on screen: swap in today's board. */
    private fun checkDayChanged() {
        if (boardEpochDay == today().toEpochDays()) return
        val wasStarted = _state.value.isStarted
        timer.stop()
        finishedRun = null
        saveSession.clear()
        // Straight into a fresh planning phase: the screen's start overlay is already dismissed
        _state.value = freshState().copy(isStarted = wasStarted)
        if (wasStarted) {
            viewModelScope.launch { SnackbarManager.showMessage(getString(Res.string.games_daily_reset)) }
        }
    }

    private fun onDragStart(cell: Cell) {
        val current = _state.value
        if (!current.isRunning || current.isPaused) return
        val game = engine.apply(current.game, GridRushMove.StartChain(cell))
        if (game == current.game) return
        _state.update { it.copy(game = game, clockStarted = true) }
        if (!current.clockStarted) timer.start()
    }

    private fun onDragMove(cell: Cell) {
        if (_state.value.isPaused) return
        _state.update { it.copy(game = engine.apply(it.game, GridRushMove.ExtendChain(cell))) }
    }

    private fun onDragEnd() {
        val current = _state.value
        val game = engine.apply(current.game, GridRushMove.ClearChain)
        val chainCleared = game.movesUsed > current.game.movesUsed
        _state.update {
            it.copy(game = game, elapsedMillis = if (chainCleared) timer.elapsedNow() else it.elapsedMillis)
        }
        if (chainCleared && engine.isOver(game)) finishRun()
    }

    private fun finishRun() {
        timer.stop()
        val current = _state.value
        // Only completed full clears count for the leaderboard; dead ends submit nothing
        if (current.game.won) {
            scoreSubmitter.submit(current.difficulty, engine.score(current.game), current.elapsedMillis)
        }
        // Daily game: keep today's result so coming back shows it instead of a fresh board
        saveSession.persistNow()
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope is already cancelled here; the write runs on the application scope
        saveSession.persistNow()
    }
}
