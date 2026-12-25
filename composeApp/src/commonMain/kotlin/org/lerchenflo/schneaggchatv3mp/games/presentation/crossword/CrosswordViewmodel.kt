package org.lerchenflo.schneaggchatv3mp.games.presentation.crossword

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.lerchenflo.schneaggchatv3mp.app.AppLifecycleManager
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSave
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CROSSWORD_SNAPSHOT_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordGame
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordLanguage
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordMove
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordSnapshot
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.leaderboardDifficulty
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameScoreSubmitter
import org.lerchenflo.schneaggchatv3mp.games.presentation.PausableGameTimer

class CrosswordViewmodel(
    gameHighscoreRepository: GameHighscoreRepository,
    gameSaveRepository: GameSaveRepository,
) : ViewModel() {

    private val engine = CrosswordEngine()

    private val _state = MutableStateFlow(CrosswordState())
    val state = _state.asStateFlow()

    private val scoreSubmitter = GameScoreSubmitter(GameId.CROSSWORD, gameHighscoreRepository, viewModelScope)

    private val saveSession = GameSaveSession(
        game = GameId.CROSSWORD,
        serializer = CrosswordSnapshot.serializer(),
        schemaVersion = CROSSWORD_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )
    /** The screen shows the loading state until this is true, so a restored puzzle is not preceded by the language chooser. */
    val restoreChecked = saveSession.restoreChecked

    /** Stopped, not paused, while nobody looks at the game; it counts whole seconds like the display. */
    private val timer = PausableGameTimer(
        scope = viewModelScope,
        tickMillis = 1000L,
        isPaused = { false },
        onTick = { elapsed -> _state.update { it.copy(elapsedMillis = elapsed / 1000 * 1000) } },
    )

    /**
     * Whether the game screen is on top. Only the screen knows - the app-wide resume event would
     * otherwise restart the clock for a game nobody can see.
     */
    private var screenVisible = false

    init {
        saveSession.bind(
            snapshot = ::snapshotOrNull,
            onRestore = ::restore,
            onAppBackgrounded = timer::stop,
            difficulty = { _state.value.game?.language?.leaderboardDifficulty ?: GameDifficulty.HIGH },
        )
        viewModelScope.launch {
            AppLifecycleManager.appResumedEvent.collect { if (screenVisible) resumeTimerIfNeeded() }
        }
    }

    fun onAction(action: CrosswordAction) {
        when (action) {
            is CrosswordAction.NewPuzzle -> createPuzzle(action.language)
            CrosswordAction.EnterGame -> {
                screenVisible = true
                resumeTimerIfNeeded()
            }
            // Leaving has to stop the clock: the elapsed time is this board's leaderboard tiebreaker
            CrosswordAction.LeaveGame -> {
                screenVisible = false
                timer.stop()
                saveSession.persistNow()
            }
            CrosswordAction.RestartGame -> _state.value.game?.let { startGame(engine.restart(it)) }
            is CrosswordAction.Open -> _state.update { it.copy(overlay = action.overlay) }
            CrosswordAction.CloseOverlay -> _state.update { it.copy(overlay = null) }
            is CrosswordAction.ClueTapped -> {
                _state.update { it.copy(overlay = null) }
                play(CrosswordMove.SelectClue(action.clue))
            }
            is CrosswordAction.CellTapped -> play(CrosswordMove.SelectCell(action.index))
            is CrosswordAction.KeyPressed -> play(CrosswordMove.TypeLetter(action.letter))
            CrosswordAction.Backspace -> play(CrosswordMove.Backspace)
            CrosswordAction.NextClue -> play(CrosswordMove.NextClue)
            CrosswordAction.PreviousClue -> play(CrosswordMove.PreviousClue)
            CrosswordAction.CheckPuzzle -> play(CrosswordMove.MarkMistakes)
        }
    }

    private fun createPuzzle(language: CrosswordLanguage) {
        if (_state.value.isCreatingPuzzle) return
        timer.stop()
        _state.update { it.copy(isCreatingPuzzle = true, overlay = null) }
        viewModelScope.launch {
            startGame(withContext(Dispatchers.Default) { engine.newGame(language) })
        }
    }

    private fun startGame(game: CrosswordGame) {
        saveSession.clear()
        _state.value = CrosswordState(game = game)
        timer.stop()
        if (screenVisible) resumeTimerIfNeeded()
    }

    private fun resumeTimerIfNeeded() {
        val current = _state.value
        val game = current.game ?: return
        if (current.isCreatingPuzzle) return
        if (!engine.isOver(game) && !timer.isRunning) timer.start(current.elapsedMillis)
    }

    private fun play(move: CrosswordMove) {
        val game = _state.value.game ?: return
        val updated = engine.apply(game, move)
        _state.update { it.copy(game = updated) }
        if (!engine.isOver(game) && engine.isOver(updated)) finishGame(updated)
    }

    private fun finishGame(game: CrosswordGame) {
        timer.stop()
        scoreSubmitter.submit(
            difficulty = game.language.leaderboardDifficulty,
            score = engine.score(game),
            timeMillis = _state.value.elapsedMillis,
        )
        // Keep the solved puzzle so coming back shows the result until a new one is started
        saveSession.persistNow()
    }

    /**
     * Null until a puzzle is loaded or while no letter was entered (only the clock ran), so an untouched
     * puzzle is dropped and the next visit starts at the language chooser. Solved puzzles are kept so the
     * result survives leaving the screen.
     */
    private fun snapshotOrNull(): CrosswordSnapshot? {
        val current = _state.value
        val game = current.game ?: return null
        if (game.entries.all { it == null }) return null
        return CrosswordSnapshot(
            language = game.language,
            puzzle = game.puzzle,
            entries = game.entries,
            selectedCell = game.selectedCell,
            direction = game.direction,
            isSolved = game.isSolved,
            elapsedMillis = current.elapsedMillis,
        )
    }

    /** Brings the saved progress back; an unsolved puzzle starts counting again right away. */
    private fun restore(save: GameSave<CrosswordSnapshot>) {
        val data = save.data
        val game = CrosswordGame(
            language = data.language,
            puzzle = data.puzzle,
            entries = data.entries,
            selectedCell = data.selectedCell,
            direction = data.direction,
            isSolved = data.isSolved,
        )
        _state.value = CrosswordState(game = game, elapsedMillis = data.elapsedMillis)
        if (engine.isOver(game)) timer.stop() else timer.start(data.elapsedMillis)
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope is already cancelled here; the write runs on the application scope
        saveSession.persistNow()
    }
}
