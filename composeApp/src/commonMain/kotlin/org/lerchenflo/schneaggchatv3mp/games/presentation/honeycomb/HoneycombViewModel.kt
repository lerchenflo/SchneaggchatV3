package org.lerchenflo.schneaggchatv3mp.games.presentation.honeycomb

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.lerchenflo.schneaggchatv3mp.games.data.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.data.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSave
import org.lerchenflo.schneaggchatv3mp.games.domain.SplitMix64
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HoneycombBoard
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HoneycombGenerator
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameDifficultySelection
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.awaitResume
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

class HoneycombViewModel(
    private val gameHighscoreRepository: GameHighscoreRepository,
    gameSaveRepository: GameSaveRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HoneycombState())
    val state = _state.asStateFlow()

    private val saveSession = GameSaveSession(
        game = GameId.HONEYCOMB,
        serializer = HoneycombSnapshot.serializer(),
        schemaVersion = HONEYCOMB_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )

    /** The screen waits for this before starting a puzzle, so a restored one is never overwritten. */
    val restoreChecked = saveSession.restoreChecked

    /** Earlier boards, newest last; hints are not undone (their time penalty stays). */
    private val undoHistory = ArrayDeque<HoneycombBoard>()
    private var timerJob: Job? = null
    private var generateJob: Job? = null
    private var gameStartTime = 0L
    private var currentDifficulty = GameDifficulty.MEDIUM

    init {
        saveSession.start(onRestore = ::restore, onAppBackgrounded = ::pauseAndPersist)
    }

    fun onAction(action: HoneycombAction) {
        when (action) {
            HoneycombAction.StartGame -> startGame()
            HoneycombAction.StopGame -> stopGame()
            HoneycombAction.LeaveGame -> pauseAndPersist()
            HoneycombAction.TogglePause -> togglePause()
            is HoneycombAction.SelectCell -> _state.update { it.copy(selectedCell = action.cell) }
            is HoneycombAction.EnterNumber -> editSelected { board, cell -> board.enterNumber(cell, action.number) }
            is HoneycombAction.ToggleMaybe -> editSelected { board, cell -> board.toggleMaybe(cell, action.number) }
            is HoneycombAction.ToggleNotHere -> editSelected { board, cell -> board.toggleNotHere(cell, action.number) }
            HoneycombAction.ClearCell -> editSelected { board, cell -> board.clearCell(cell) }
            HoneycombAction.Undo -> undo()
            HoneycombAction.Hint -> giveHint()
        }
    }

    private fun startGame() {
        currentDifficulty = GameDifficultySelection.selected
        timerJob?.cancel()
        generateJob?.cancel()
        undoHistory.clear()
        _state.value = HoneycombState(isGenerating = true)
        generateJob = viewModelScope.launch {
            val seed = Clock.System.now().toEpochMilliseconds()
            val puzzle = withContext(Dispatchers.Default) {
                HoneycombGenerator(SplitMix64(seed)).generate(currentDifficulty)
            }
            gameStartTime = Clock.System.now().toEpochMilliseconds()
            _state.value = HoneycombState(board = HoneycombBoard(puzzle), isGameStarted = true)
            startTimer()
        }
    }

    private fun stopGame() {
        timerJob?.cancel()
        generateJob?.cancel()
        undoHistory.clear()
        saveSession.clear()
        _state.value = HoneycombState()
    }

    /** Applies [change] to the selected cell, keeps the old board for undo, checks for the solve. */
    private fun editSelected(change: (HoneycombBoard, Int) -> HoneycombBoard) {
        val current = _state.value
        val board = current.board ?: return
        val cell = current.selectedCell ?: return
        if (!current.canEditSelected) return
        val changed = change(board, cell)
        if (changed == board) return
        pushUndo(board)
        updateBoard(changed)
    }

    private fun undo() {
        val current = _state.value
        if (!current.isGameStarted || current.isPaused || current.isSolved) return
        val previous = undoHistory.removeLastOrNull() ?: return
        updateBoard(previous)
    }

    private fun giveHint() {
        val current = _state.value
        val board = current.board ?: return
        if (!current.isGameStarted || current.isPaused || current.isSolved) return
        val cell = board.hintCell(preferred = current.selectedCell) ?: return
        pushUndo(board)
        _state.update { it.copy(hintsUsed = it.hintsUsed + 1, selectedCell = cell) }
        updateBoard(board.revealCell(cell))
    }

    private fun pushUndo(board: HoneycombBoard) {
        undoHistory.addLast(board)
        if (undoHistory.size > MAX_UNDO_STEPS) undoHistory.removeFirst()
    }

    private fun updateBoard(board: HoneycombBoard) {
        val solved = board.isSolved
        _state.update { it.copy(board = board, isSolved = solved, canUndo = !solved && undoHistory.isNotEmpty()) }
        if (solved) finishGame()
    }

    private fun finishGame() {
        timerJob?.cancel()
        _state.update { it.copy(elapsedMillis = Clock.System.now().toEpochMilliseconds() - gameStartTime, selectedCell = null) }
        saveSession.clear()
        submitTime(_state.value.totalMillis)
    }

    /** A race board: the score is always 0, the time with the hint penalty ranks. */
    private fun submitTime(totalMillis: Long) {
        val difficulty = currentDifficulty
        viewModelScope.launch {
            gameHighscoreRepository.submitScore(
                game = GameId.HONEYCOMB,
                difficulty = difficulty,
                score = 0L,
                timeMillis = totalMillis,
            )
        }
    }

    private fun togglePause() {
        val current = _state.value
        if (!current.isGameStarted || current.isSolved) return
        _state.update { it.copy(isPaused = !it.isPaused) }
    }

    /** Leaving the screen or backgrounding the app: freeze the puzzle and keep it for the next visit. */
    private fun pauseAndPersist() {
        val current = _state.value
        if (current.isGameStarted && !current.isSolved) _state.update { it.copy(isPaused = true) }
        persist()
    }

    private fun persist() = saveSession.persist(currentDifficulty, snapshotOrNull())

    /** Null when there is nothing worth keeping (no puzzle or already solved). */
    private fun snapshotOrNull(): HoneycombSnapshot? {
        val current = _state.value
        val board = current.board ?: return null
        if (!current.isGameStarted || current.isSolved) return null
        return HoneycombSnapshot.of(board, current.hintsUsed, current.elapsedMillis)
    }

    /** Brings a saved puzzle back paused; the timer waits in awaitResume until the user resumes. */
    private fun restore(save: GameSave<HoneycombSnapshot>) {
        val data = save.data
        currentDifficulty = save.difficulty
        timerJob?.cancel()
        undoHistory.clear()
        gameStartTime = Clock.System.now().toEpochMilliseconds() - data.elapsedMillis
        _state.value = HoneycombState(
            board = data.toBoard(),
            isGameStarted = true,
            isPaused = true,
            elapsedMillis = data.elapsedMillis,
            hintsUsed = data.hintsUsed,
        )
        startTimer()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                val drift = awaitResume { _state.value.isPaused }
                if (drift > 0) gameStartTime += drift
                _state.update { it.copy(elapsedMillis = Clock.System.now().toEpochMilliseconds() - gameStartTime) }
                delay(TIMER_TICK_MILLIS.milliseconds)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        // viewModelScope is already cancelled here; the write runs on the application scope
        persist()
    }

    private companion object {
        const val MAX_UNDO_STEPS = 200
        const val TIMER_TICK_MILLIS = 250L
    }
}
