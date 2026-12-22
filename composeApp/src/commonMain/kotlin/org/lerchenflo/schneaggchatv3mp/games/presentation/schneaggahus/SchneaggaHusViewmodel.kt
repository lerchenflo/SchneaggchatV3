package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggahus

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
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggahus.Position
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggahus.SCHNEAGGAHUS_SNAPSHOT_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggahus.SchneaggaHusEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggahus.SchneaggaHusGame
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggahus.SchneaggaHusMove
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggahus.SchneaggaHusSnapshot
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggahus.toGame
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggahus.toSnapshot
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameScoreSubmitter
import org.lerchenflo.schneaggchatv3mp.games.presentation.PausableGameTimer

class SchneaggaHusViewmodel(
    gameHighscoreRepository: GameHighscoreRepository,
    gameSaveRepository: GameSaveRepository,
    private val gameDifficultyRepository: GameDifficultyRepository,
) : ViewModel() {

    private val engine = SchneaggaHusEngine()

    private val _state = MutableStateFlow(idleState())
    val state = _state.asStateFlow()

    private val saveSession = GameSaveSession(
        game = GameId.SCHNEAGGAHUS,
        serializer = SchneaggaHusSnapshot.serializer(),
        schemaVersion = SCHNEAGGAHUS_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )
    /** The screen waits for this before auto-starting a run, so a restored one is never overwritten. */
    val restoreChecked = saveSession.restoreChecked

    private val scoreSubmitter = GameScoreSubmitter(GameId.SCHNEAGGAHUS, gameHighscoreRepository, viewModelScope)

    private val timer = PausableGameTimer(
        scope = viewModelScope,
        tickMillis = 16L, // ~60 FPS
        isPaused = { _state.value.isPaused },
        onTick = ::onTick,
    )

    init {
        saveSession.bind(
            snapshot = { _state.value.takeIf { it.isStarted }?.game?.toSnapshot() },
            onRestore = ::restore,
            onAppBackgrounded = ::pause,
            difficulty = { _state.value.game.difficulty },
        )
    }

    fun onAction(action: SchneaggaHusAction) {
        when (action) {
            is SchneaggaHusAction.Common -> onCommonAction(action.action)
            is SchneaggaHusAction.OnSwitchClick -> toggleSwitch(action.position)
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

    private fun idleState() = SchneaggaHusState(game = engine.idleGame(gameDifficultyRepository.selected.value))

    private fun startGame() {
        timer.stop()
        _state.value = SchneaggaHusState(
            game = engine.newGame(gameDifficultyRepository.selected.value),
            isStarted = true,
        )
        timer.start()
    }

    /** Ends the current run without submitting a score and returns to the start screen. */
    private fun stopGame() {
        timer.stop()
        saveSession.clear()
        _state.value = idleState()
    }

    private fun pause() = setPaused(true)

    private fun setPaused(isPaused: Boolean) {
        if (_state.value.isRunning) _state.update { it.copy(isPaused = isPaused) }
    }

    /** Brings a saved run back paused; the clock waits until the user resumes. */
    private fun restore(save: GameSave<SchneaggaHusSnapshot>) {
        _state.value = SchneaggaHusState(
            game = save.data.toGame(save.difficulty),
            isStarted = true,
            isPaused = true,
        )
        timer.start(fromElapsedMillis = save.data.elapsedMillis)
    }

    private fun onTick(elapsedMillis: Long) {
        val before = _state.value.game
        val game = engine.tick(before, elapsedMillis - before.elapsedMillis)
        _state.update { it.copy(game = game) }
        if (engine.isOver(game)) finishRun(game)
    }

    private fun finishRun(game: SchneaggaHusGame) {
        timer.stop()
        saveSession.clear()
        scoreSubmitter.submit(game.difficulty, engine.score(game), game.elapsedMillis)
    }

    private fun toggleSwitch(position: Position) {
        if (_state.value.isPaused) return
        _state.update { it.copy(game = engine.apply(it.game, SchneaggaHusMove.ToggleSwitch(position))) }
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope is already cancelled here; the write runs on the application scope
        saveSession.persistNow()
    }
}
