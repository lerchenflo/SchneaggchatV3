package org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack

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
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.PlacePlatform
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.TOWERSTACK_SNAPSHOT_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.TowerstackEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.TowerstackGame
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.TowerstackSnapshot
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.toGame
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.toSnapshot
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameScoreSubmitter
import org.lerchenflo.schneaggchatv3mp.games.presentation.PausableGameTimer

/** ~60 FPS; the bar moves one step per frame. */
private const val FRAME_MILLIS = 16L

class TowerstackViewModel(
    gameHighscoreRepository: GameHighscoreRepository,
    gameSaveRepository: GameSaveRepository,
    private val gameDifficultyRepository: GameDifficultyRepository,
) : ViewModel() {

    private val engine = TowerstackEngine()

    private val _state = MutableStateFlow(TowerstackState())
    val state = _state.asStateFlow()

    private val saveSession = GameSaveSession(
        game = GameId.TOWERSTACK,
        serializer = TowerstackSnapshot.serializer(),
        schemaVersion = TOWERSTACK_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )
    /** The screen waits for this before auto-starting a run, so a restored one is never overwritten. */
    val restoreChecked = saveSession.restoreChecked

    private val scoreSubmitter = GameScoreSubmitter(GameId.TOWERSTACK, gameHighscoreRepository, viewModelScope)

    private val timer = PausableGameTimer(
        scope = viewModelScope,
        tickMillis = FRAME_MILLIS,
        isPaused = { _state.value.isPaused },
        onTick = ::onFrame,
    )

    init {
        saveSession.bind(
            snapshot = ::snapshotOrNull,
            onRestore = ::restore,
            onAppBackgrounded = ::pause,
            difficulty = { _state.value.game.difficulty },
        )
    }

    fun onAction(action: TowerstackAction) {
        when (action) {
            is TowerstackAction.Common -> onCommonAction(action.action)
            TowerstackAction.PlacePlatform -> placePlatform()
        }
    }

    private fun onCommonAction(action: CommonGameAction) {
        when (action) {
            CommonGameAction.Start -> if (!_state.value.isStarted) startGame()
            CommonGameAction.Restart -> startGame()
            CommonGameAction.Stop -> stopGame()
            CommonGameAction.TogglePause -> togglePause()
            CommonGameAction.Leave -> {
                pause()
                saveSession.persistNow()
            }
        }
    }

    private fun startGame() {
        _state.value = TowerstackState(
            game = engine.newGame(gameDifficultyRepository.selected.value),
            isStarted = true,
        )
        timer.start()
    }

    private fun stopGame() {
        timer.stop()
        saveSession.clear()
        _state.value = TowerstackState()
    }

    private fun togglePause() {
        if (!_state.value.isRunning) return
        _state.update { it.copy(isPaused = !it.isPaused) }
    }

    private fun pause() {
        if (!_state.value.isRunning) return
        _state.update { it.copy(isPaused = true) }
    }

    private fun onFrame(elapsedMillis: Long) {
        _state.update { it.copy(game = engine.tick(it.game, elapsedMillis - it.game.elapsedMillis)) }
    }

    private fun placePlatform() {
        val current = _state.value
        if (!current.isRunning || current.isPaused) return
        val game = engine.apply(current.game, PlacePlatform)
        _state.update { it.copy(game = game) }
        if (engine.isOver(game)) finishRun(game)
    }

    private fun finishRun(game: TowerstackGame) {
        timer.stop()
        saveSession.clear()
        scoreSubmitter.submit(game.difficulty, engine.score(game), timer.elapsedNow())
    }

    /** Null when there is no run worth keeping (not started, already over, or score is 0). */
    private fun snapshotOrNull(): TowerstackSnapshot? {
        val current = _state.value
        if (!current.isRunning || current.game.score == 0) return null
        return current.game.toSnapshot()
    }

    /** Brings a saved run back paused; the timer waits until the user resumes. */
    private fun restore(save: GameSave<TowerstackSnapshot>) {
        _state.value = TowerstackState(
            game = save.data.toGame(save.difficulty),
            isStarted = true,
            isPaused = true,
        )
        timer.start(fromElapsedMillis = save.data.elapsedMillis)
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope is already cancelled here; the write runs on the application scope
        saveSession.persistNow()
    }
}
