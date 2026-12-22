package org.lerchenflo.schneaggchatv3mp.games.presentation.oddoneout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficultyRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSave
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.ODDONEOUT_MISS_SHOWN_MILLIS
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.ODDONEOUT_SNAPSHOT_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.OddOneOutEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.OddOneOutGame
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.OddOneOutMove
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.OddOneOutSnapshot
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.toGame
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.toSnapshot
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameScoreSubmitter
import org.lerchenflo.schneaggchatv3mp.games.presentation.PausableGameTimer
import kotlin.time.Duration.Companion.milliseconds

class OddOneOutViewmodel(
    gameHighscoreRepository: GameHighscoreRepository,
    gameSaveRepository: GameSaveRepository,
    private val gameDifficultyRepository: GameDifficultyRepository,
) : ViewModel() {

    private val engine = OddOneOutEngine()

    private val _state = MutableStateFlow(OddOneOutState())
    val state = _state.asStateFlow()

    private val saveSession = GameSaveSession(
        game = GameId.ODDONEOUT,
        serializer = OddOneOutSnapshot.serializer(),
        schemaVersion = ODDONEOUT_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )
    /** The screen waits for this before auto-starting a run, so a restored one is never overwritten. */
    val restoreChecked = saveSession.restoreChecked

    private val scoreSubmitter = GameScoreSubmitter(GameId.ODDONEOUT, gameHighscoreRepository, viewModelScope)

    private val timer = PausableGameTimer(
        scope = viewModelScope,
        tickMillis = 100L,
        isPaused = { _state.value.isPaused },
        onTick = ::onTick,
    )
    private var nextRoundJob: Job? = null

    init {
        saveSession.bind(
            snapshot = { _state.value.game?.toSnapshot() },
            onRestore = ::restore,
            onAppBackgrounded = ::pause,
            difficulty = { _state.value.game?.difficulty ?: GameDifficulty.MEDIUM },
        )
    }

    fun onAction(action: OddOneOutAction) {
        when (action) {
            is OddOneOutAction.Common -> onCommonAction(action.action)
            is OddOneOutAction.OnTileTapped -> onTileTapped(action.index)
        }
    }

    private fun onCommonAction(action: CommonGameAction) {
        when (action) {
            CommonGameAction.Start, CommonGameAction.Restart -> startGame()
            CommonGameAction.Stop -> stopGame()
            CommonGameAction.TogglePause -> setPaused(!_state.value.isPaused)
            CommonGameAction.Leave -> {
                pause()
                saveSession.persistNow()
            }
        }
    }

    private fun startGame() {
        stopClocks()
        _state.value = OddOneOutState(game = engine.newGame(gameDifficultyRepository.selected.value))
        timer.start()
    }

    /** Ends the current run without submitting a score and returns to the start screen. */
    private fun stopGame() {
        stopClocks()
        saveSession.clear()
        _state.value = OddOneOutState()
    }

    private fun stopClocks() {
        timer.stop()
        nextRoundJob?.cancel()
    }

    private fun pause() = setPaused(true)

    private fun setPaused(isPaused: Boolean) {
        val game = _state.value.game ?: return
        if (!engine.isOver(game)) _state.update { it.copy(isPaused = isPaused) }
    }

    /** Brings a saved run back paused; the clock waits until the user resumes. */
    private fun restore(save: GameSave<OddOneOutSnapshot>) {
        val game = save.data.toGame(save.difficulty)
        _state.value = OddOneOutState(
            // A run saved while a miss was shown goes straight on with the next round
            game = engine.apply(game, OddOneOutMove.NextRound(game.elapsedMillis)),
            isPaused = true,
        )
        timer.start(fromElapsedMillis = game.elapsedMillis)
    }

    private fun onTick(elapsedMillis: Long) {
        val game = _state.value.game ?: return
        showResult(before = game, after = engine.tick(game, elapsedMillis - game.elapsedMillis))
    }

    private fun onTileTapped(index: Int) {
        val current = _state.value
        val game = current.game ?: return
        if (current.isPaused) return
        showResult(before = game, after = engine.apply(game, OddOneOutMove.TapTile(index, timer.elapsedNow())))
    }

    private fun showResult(before: OddOneOutGame, after: OddOneOutGame) {
        _state.update { it.copy(game = after) }
        if (after.lives == before.lives) return
        if (engine.isOver(after)) finishRun(after) else startNextRoundAfterMiss()
    }

    private fun startNextRoundAfterMiss() {
        nextRoundJob = viewModelScope.launch {
            delay(ODDONEOUT_MISS_SHOWN_MILLIS.milliseconds)
            _state.update { state ->
                state.copy(game = state.game?.let { engine.apply(it, OddOneOutMove.NextRound(timer.elapsedNow())) })
            }
        }
    }

    private fun finishRun(game: OddOneOutGame) {
        stopClocks()
        saveSession.clear()
        scoreSubmitter.submit(game.difficulty, engine.score(game), game.elapsedMillis)
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope is already cancelled here; the write runs on the application scope
        saveSession.persistNow()
    }
}
