package org.lerchenflo.schneaggchatv3mp.games.presentation.yatzi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSave
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YATZI_SNAPSHOT_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziMove
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziSnapshot
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.toGame
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.toSnapshot
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoreUploadController

class YatziViewModel(
    gameSaveRepository: GameSaveRepository,
    gameHighscoreRepository: GameHighscoreRepository,
) : ViewModel() {
    private val engine = YatziEngine()

    private val _state = MutableStateFlow(YatziState())
    val state = _state.asStateFlow()

    private val saveSession = GameSaveSession(
        game = GameId.YATZI,
        serializer = YatziSnapshot.serializer(),
        schemaVersion = YATZI_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )

    private val highscoreUpload = HighscoreUploadController(
        game = GameId.YATZI,
        repository = gameHighscoreRepository,
        scope = viewModelScope,
    )

    init {
        saveSession.bind(snapshot = ::snapshotOrNull, onRestore = ::restore, onAppBackgrounded = {})
        viewModelScope.launch {
            highscoreUpload.state.collect { upload -> _state.update { it.copy(highscoreUpload = upload) } }
        }
    }

    fun onAction(action: YatziAction) {
        when (action) {
            YatziAction.OnShowPlayerSelector -> _state.update { it.copy(showPlayerSelector = true) }
            YatziAction.OnHidePlayerSelector -> _state.update { it.copy(showPlayerSelector = false) }
            is YatziAction.OnPlayersSelected -> _state.update { it.copy(players = action.players) }
            YatziAction.OnStartGame -> startGame()
            YatziAction.OnRestartGame -> restartGame()
            YatziAction.OnResetAll -> backToSetup(YatziState())
            YatziAction.OnEndGameToSetup -> backToSetup(YatziState(players = _state.value.players))
            YatziAction.OnRestoredGameOpened -> _state.update { it.copy(openRestoredGame = false) }
            YatziAction.OnLeaveScreen -> saveSession.persistNow()

            YatziAction.OnRollDice -> play(YatziMove.RollDice)
            is YatziAction.OnToggleDie -> play(YatziMove.ToggleDie(action.index))
            is YatziAction.OnSelectCategory -> play(YatziMove.SelectCategory(action.category))

            YatziAction.OnUploadHighscores -> highscoreUpload.upload()
            YatziAction.OnDeclineHighscoreUpload -> highscoreUpload.decline()
        }
    }

    private fun startGame() {
        if (_state.value.players.isEmpty()) return
        highscoreUpload.reset()
        _state.update { it.copy(game = engine.newGame(it.players)) }
        saveSession.persistNow()
    }

    private fun restartGame() {
        highscoreUpload.reset()
        val players = _state.value.players
        _state.value = YatziState(players = players, game = engine.newGame(players))
        saveSession.persistNow()
    }

    private fun backToSetup(setup: YatziState) {
        highscoreUpload.reset()
        _state.value = setup
        saveSession.clear()
    }

    private fun play(move: YatziMove) {
        val game = _state.value.game ?: return
        val updated = engine.apply(game, move)
        _state.update { it.copy(game = updated) }
        if (!engine.isOver(game) && engine.isOver(updated)) {
            // Every player's final score, but only uploaded if the user confirms
            highscoreUpload.offer(difficulty = GameDifficulty.MEDIUM, results = engine.results(updated))
        }
    }

    /** Null when there is no game worth keeping (not started or already decided). */
    private fun snapshotOrNull(): YatziSnapshot? =
        _state.value.game?.takeUnless(engine::isOver)?.toSnapshot()

    /** A restored game opens directly instead of the setup screen. */
    private fun restore(save: GameSave<YatziSnapshot>) {
        val game = save.data.toGame() ?: return
        _state.value = YatziState(players = game.players.map { it.player }, game = game, openRestoredGame = true)
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope is already cancelled here; the write runs on the application scope
        saveSession.persistNow()
    }
}
