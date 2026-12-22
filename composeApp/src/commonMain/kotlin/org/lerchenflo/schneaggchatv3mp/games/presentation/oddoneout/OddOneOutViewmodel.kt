package org.lerchenflo.schneaggchatv3mp.games.presentation.oddoneout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficultyRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSave
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.awaitResume
import kotlin.random.Random
import kotlin.time.Clock

private const val WRONG_TAP_PAUSE_MILLIS = 400L
private const val CORRECT_HIGHLIGHT_MILLIS = 500L

class OddOneOutViewmodel(
    private val gameHighscoreRepository: GameHighscoreRepository,
    gameSaveRepository: GameSaveRepository,
    private val gameDifficultyRepository: GameDifficultyRepository,
) : ViewModel() {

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

    private var timerJob: Job? = null
    private var runStartTime = 0L
    private var roundStartTime = 0L
    private var roundDeadline = 0L
    private var config = difficultyConfig(gameDifficultyRepository.selected.value)
    private var currentDifficulty = gameDifficultyRepository.selected.value

    /** False while a life is being lost and the miss is briefly shown, so timeouts/taps don't double-count. */
    private var roundActive = false

    init {
        saveSession.start(onRestore = ::restore, onAppBackgrounded = ::pauseAndPersist)
    }

    fun onAction(action: OddOneOutAction) {
        when (action) {
            OddOneOutAction.StartGame -> startGame()
            OddOneOutAction.StopGame -> stopGame()
            OddOneOutAction.RestartGame -> startGame()
            OddOneOutAction.TogglePause -> togglePause()
            OddOneOutAction.LeaveGame -> pauseAndPersist()
            is OddOneOutAction.OnTileTapped -> onTileTapped(action.index)
        }
    }

    /** Leaving the screen or backgrounding the app: freeze the run and keep it for the next visit. */
    private fun pauseAndPersist() {
        val current = _state.value
        if (current.isPlaying && !current.isGameOver) {
            _state.update { it.copy(isPaused = true) }
        }
        persist()
    }

    private fun persist() = saveSession.persist(currentDifficulty, snapshotOrNull())

    /** Null when there is no run worth keeping (not started, already over, or score is 0). */
    private fun snapshotOrNull(): OddOneOutSnapshot? {
        val current = _state.value
        if (!current.isPlaying || current.isGameOver) return null
        if (current.score == 0) return null
        return OddOneOutSnapshot(
            score = current.score,
            lives = current.lives,
            round = current.round,
            gridSize = current.gridSize,
            tiles = current.tiles,
            oddIndex = current.oddIndex,
            variant = current.variant,
            oddLighten = current.oddLighten,
            oddDelta = current.oddDelta,
            roundTimeMillis = current.roundTimeMillis,
            roundTimeRemainingMillis = current.roundTimeRemainingMillis,
            elapsedMillis = current.elapsedMillis,
            awaitingNextRound = !roundActive,
        )
    }

    /** Brings a saved run back paused; the timer parks in awaitResume until the user resumes. */
    private fun restore(save: GameSave<OddOneOutSnapshot>) {
        val data = save.data
        applyDifficulty(save.difficulty)
        timerJob?.cancel()
        val now = Clock.System.now().toEpochMilliseconds()
        runStartTime = now - data.elapsedMillis
        _state.value = OddOneOutState(
            isPlaying = true,
            isGameOver = false,
            isPaused = true,
            score = data.score,
            lives = data.lives,
            round = data.round,
            gridSize = data.gridSize,
            tiles = data.tiles,
            oddIndex = data.oddIndex,
            variant = data.variant,
            oddLighten = data.oddLighten,
            oddDelta = data.oddDelta,
            roundTimeMillis = data.roundTimeMillis,
            roundTimeRemainingMillis = data.roundTimeRemainingMillis,
            elapsedMillis = data.elapsedMillis,
        )
        if (data.awaitingNextRound) {
            // The "show the miss, then next round" delay died with the old ViewModel
            startRound(data.round + 1)
        } else {
            roundDeadline = now + data.roundTimeRemainingMillis
            roundStartTime = roundDeadline - data.roundTimeMillis
            roundActive = true
        }
        startTimer()
    }

    private fun applyDifficulty(difficulty: GameDifficulty) {
        currentDifficulty = difficulty
        config = difficultyConfig(difficulty)
    }

    private fun togglePause() {
        val current = _state.value
        if (!current.isPlaying || current.isGameOver) return
        _state.update { it.copy(isPaused = !it.isPaused) }
    }

    private fun startGame() {
        applyDifficulty(gameDifficultyRepository.selected.value)
        timerJob?.cancel()
        runStartTime = Clock.System.now().toEpochMilliseconds()
        _state.value = OddOneOutState(gridSize = config.gridSize, isPlaying = true)
        startRound(round = 0)
        startTimer()
    }

    /** Ends the current run without submitting a score and returns to the start screen. */
    private fun stopGame() {
        timerJob?.cancel()
        roundActive = false
        saveSession.clear()
        _state.value = OddOneOutState()
    }

    private fun startRound(round: Int) {
        val roundTime = roundTimeMillis(config, round)
        val generated = generateRound(config, round, Random)
        roundStartTime = Clock.System.now().toEpochMilliseconds()
        roundDeadline = roundStartTime + roundTime
        roundActive = true
        _state.update {
            it.copy(
                round = round,
                tiles = generated.tiles,
                oddIndex = generated.oddIndex,
                variant = generated.variant,
                oddLighten = generated.lighten,
                oddDelta = generated.delta,
                roundTimeMillis = roundTime,
                roundTimeRemainingMillis = roundTime,
                wrongIndex = null,
                correctHighlightIndex = null,
            )
        }
    }

    private fun startTimer() {
        timerJob = viewModelScope.launch {
            while (isActive) {
                val drift = awaitResume { _state.value.isPaused }
                if (drift > 0) {
                    runStartTime += drift
                    roundStartTime += drift
                    roundDeadline += drift
                }

                delay(100L)
                val now = Clock.System.now().toEpochMilliseconds()
                val remaining = (roundDeadline - now).coerceAtLeast(0L)
                _state.update { it.copy(elapsedMillis = now - runStartTime, roundTimeRemainingMillis = remaining) }
                if (remaining <= 0L) onTimeout()
            }
        }
    }

    private fun onTimeout() {
        if (!roundActive) return
        roundActive = false
        loseLife(wrongIndex = null, round = _state.value.round)
    }

    private fun onTileTapped(index: Int) {
        val current = _state.value
        if (!current.isPlaying || current.isGameOver || current.isPaused || !roundActive) return
        roundActive = false
        if (index == current.oddIndex) {
            val reaction = Clock.System.now().toEpochMilliseconds() - roundStartTime
            val gained = roundScore(reaction, current.roundTimeMillis)
            _state.update { it.copy(score = it.score + gained) }
            startRound(current.round + 1)
        } else {
            loseLife(wrongIndex = index, round = current.round)
        }
    }

    private fun loseLife(wrongIndex: Int?, round: Int) {
        val current = _state.value
        val lives = current.lives - 1
        if (lives <= 0) {
            timerJob?.cancel()
            saveSession.clear()
            val elapsed = Clock.System.now().toEpochMilliseconds() - runStartTime
            _state.update {
                it.copy(
                    lives = 0,
                    isPlaying = false,
                    isGameOver = true,
                    wrongIndex = wrongIndex,
                    correctHighlightIndex = current.oddIndex,
                    elapsedMillis = elapsed,
                )
            }
            submitScore(current.score, elapsed)
        } else {
            _state.update {
                it.copy(
                    lives = lives,
                    wrongIndex = wrongIndex,
                    correctHighlightIndex = current.oddIndex,
                )
            }
            // Show the correct tile and the miss briefly before the next round
            viewModelScope.launch {
                delay(maxOf(WRONG_TAP_PAUSE_MILLIS, CORRECT_HIGHLIGHT_MILLIS))
                if (_state.value.isPlaying) startRound(round + 1)
            }
        }
    }

    private fun submitScore(score: Int, timeMillis: Long) {
        viewModelScope.launch {
            gameHighscoreRepository.submitScore(
                game = GameId.ODDONEOUT,
                difficulty = currentDifficulty,
                score = score.toLong(),
                timeMillis = timeMillis,
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        // viewModelScope is already cancelled here; the write runs on the application scope
        persist()
    }
}
