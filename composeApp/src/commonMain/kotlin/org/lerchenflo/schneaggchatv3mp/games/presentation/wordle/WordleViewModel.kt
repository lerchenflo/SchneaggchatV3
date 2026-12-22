package org.lerchenflo.schneaggchatv3mp.games.presentation.wordle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.AppLifecycleManager
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSave
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WORDLE_SNAPSHOT_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleGame
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleLanguage
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleMove
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleSnapshot
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.leaderboardDifficulty
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameScoreSubmitter
import org.lerchenflo.schneaggchatv3mp.games.presentation.PausableGameTimer

class WordleViewModel(
    gameHighscoreRepository: GameHighscoreRepository,
    gameSaveRepository: GameSaveRepository,
) : ViewModel() {

    private val engine = WordleEngine()

    private val _state = MutableStateFlow(WordleState())
    val state = _state.asStateFlow()

    private val scoreSubmitter = GameScoreSubmitter(GameId.WORDLE, gameHighscoreRepository, viewModelScope)

    private val saveSession = GameSaveSession(
        game = GameId.WORDLE,
        serializer = WordleSnapshot.serializer(),
        schemaVersion = WORDLE_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )
    /** The screen shows the loading state until this is true, so a restored game is not preceded by the language chooser. */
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
            difficulty = { _state.value.game?.puzzle?.language?.leaderboardDifficulty ?: GameDifficulty.HIGH },
        )
        viewModelScope.launch {
            AppLifecycleManager.appResumedEvent.collect { if (screenVisible) resumeTimerIfNeeded() }
        }
    }

    fun onAction(action: WordleAction) {
        when (action) {
            is WordleAction.SelectLanguage -> startNewGame(action.language)
            WordleAction.NewWord -> _state.value.game?.let { startNewGame(it.puzzle.language) }
            WordleAction.EnterGame -> {
                screenVisible = true
                resumeTimerIfNeeded()
            }
            // Leaving has to stop the clock: the elapsed time is this board's leaderboard tiebreaker
            WordleAction.LeaveGame -> {
                screenVisible = false
                timer.stop()
                saveSession.persistNow()
            }
            is WordleAction.KeyPressed -> play(WordleMove.TypeLetter(action.letter))
            WordleAction.Backspace -> play(WordleMove.Backspace)
            WordleAction.SubmitGuess -> play(WordleMove.SubmitGuess)
        }
    }

    private fun startNewGame(language: WordleLanguage) {
        saveSession.clear()
        _state.value = WordleState(game = engine.newGame(language))
        timer.start()
    }

    private fun resumeTimerIfNeeded() {
        val current = _state.value
        val game = current.game ?: return
        if (!engine.isOver(game) && !timer.isRunning) timer.start(current.elapsedMillis)
    }

    private fun play(move: WordleMove) {
        val game = _state.value.game ?: return
        val updated = engine.apply(game, move)
        if (updated !== game) {
            _state.update { it.copy(game = updated, inputError = null) }
            if (engine.isOver(updated)) finishGame(updated)
        } else if (move == WordleMove.SubmitGuess && !engine.isOver(game)) {
            _state.update { it.copy(inputError = WordleInputError.TOO_SHORT, errorNonce = it.errorNonce + 1) }
        }
    }

    private fun finishGame(game: WordleGame) {
        timer.stop()
        if (game.isSolved) {
            scoreSubmitter.submit(
                difficulty = game.puzzle.language.leaderboardDifficulty,
                score = engine.score(game),
                timeMillis = _state.value.elapsedMillis,
            )
        }
        // Keep the finished game so coming back shows the result until a new word is started
        saveSession.persistNow()
    }

    /**
     * Null until a word is loaded or while no guess was submitted (only the clock ran), so an untouched
     * game is dropped and the next visit starts at the language chooser. Finished games are kept so the
     * result survives leaving the screen.
     */
    private fun snapshotOrNull(): WordleSnapshot? {
        val current = _state.value
        val game = current.game ?: return null
        if (game.guesses.isEmpty()) return null
        return WordleSnapshot(
            puzzle = game.puzzle,
            guesses = game.guesses,
            isSolved = game.isSolved,
            isFailed = game.isFailed,
            elapsedMillis = current.elapsedMillis,
        )
    }

    /** Brings the saved progress back; an unfinished game starts counting again right away. */
    private fun restore(save: GameSave<WordleSnapshot>) {
        val data = save.data
        val game = WordleGame(
            puzzle = data.puzzle,
            guesses = data.guesses,
            isSolved = data.isSolved,
            isFailed = data.isFailed,
        )
        _state.value = WordleState(game = game, elapsedMillis = data.elapsedMillis)
        if (engine.isOver(game)) timer.stop() else timer.start(data.elapsedMillis)
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope is already cancelled here; the write runs on the application scope
        saveSession.persistNow()
    }
}
