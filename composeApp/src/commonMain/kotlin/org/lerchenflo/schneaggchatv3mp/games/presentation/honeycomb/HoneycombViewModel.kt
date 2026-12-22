package org.lerchenflo.schneaggchatv3mp.games.presentation.honeycomb

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficultyRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSave
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.SplitMix64
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HONEYCOMB_SNAPSHOT_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HoneycombBoard
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HoneycombGenerator
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HoneycombSnapshot
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameScoreSubmitter
import org.lerchenflo.schneaggchatv3mp.games.presentation.PausableGameTimer

class HoneycombViewModel(
    gameHighscoreRepository: GameHighscoreRepository,
    gameSaveRepository: GameSaveRepository,
    private val gameDifficultyRepository: GameDifficultyRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HoneycombState(selectedDifficulty = gameDifficultyRepository.selected.value))
    val state = _state.asStateFlow()

    private val saveSession = GameSaveSession(
        game = GameId.HONEYCOMB,
        serializer = HoneycombSnapshot.serializer(),
        schemaVersion = HONEYCOMB_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )

    private val scoreSubmitter = GameScoreSubmitter(GameId.HONEYCOMB, gameHighscoreRepository, viewModelScope)

    private val timer = PausableGameTimer(
        scope = viewModelScope,
        tickMillis = TIMER_TICK_MILLIS,
        isPaused = { _state.value.isPaused },
        onTick = { elapsed -> _state.update { it.copy(elapsedMillis = elapsed) } },
    )

    /** The screen waits for this before starting a puzzle, so a restored one is never overwritten. */
    val restoreChecked = saveSession.restoreChecked

    /** Earlier boards, newest last; hints are not undone (their time penalty stays). */
    private val undoHistory = ArrayDeque<HoneycombBoard>()
    private var generateJob: Job? = null

    init {
        saveSession.bind(
            snapshot = ::snapshotOrNull,
            onRestore = ::restore,
            onAppBackgrounded = ::pause,
            difficulty = { _state.value.difficulty },
        )
        observeSelectedDifficulty()
    }

    fun onAction(action: HoneycombAction) {
        when (action) {
            is HoneycombAction.Common -> onCommonAction(action.action)
            is HoneycombAction.SelectDifficulty -> gameDifficultyRepository.select(action.difficulty)
            is HoneycombAction.SelectCell -> _state.update { it.copy(selectedCells = setOf(action.cell)) }
            is HoneycombAction.PaintCells -> _state.update { it.copy(selectedCells = it.selectedCells + action.cells) }
            is HoneycombAction.EnterNumber -> enterNumber(action.number)
            is HoneycombAction.ToggleMaybe -> editSelected { board, cells -> board.toggleMaybe(cells, action.number) }
            is HoneycombAction.ToggleNotHere -> editSelected { board, cells -> board.toggleNotHere(cells, action.number) }
            HoneycombAction.ClearCells -> editSelected { board, cells -> board.clearCells(cells) }
            HoneycombAction.Undo -> undo()
            HoneycombAction.Hint -> giveHint()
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

    private fun observeSelectedDifficulty() {
        viewModelScope.launch {
            gameDifficultyRepository.selected.collect { selected ->
                _state.update { it.copy(selectedDifficulty = selected) }
            }
        }
    }

    private fun startGame() {
        val difficulty = gameDifficultyRepository.selected.value
        timer.stop()
        generateJob?.cancel()
        undoHistory.clear()
        _state.value = HoneycombState(isGenerating = true, difficulty = difficulty, selectedDifficulty = difficulty)
        generateJob = viewModelScope.launch {
            val seed = Clock.System.now().toEpochMilliseconds()
            val puzzle = withContext(Dispatchers.Default) {
                HoneycombGenerator(SplitMix64(seed)).generate(difficulty)
            }
            _state.update {
                HoneycombState(
                    board = HoneycombBoard(puzzle),
                    isGameStarted = true,
                    difficulty = difficulty,
                    selectedDifficulty = it.selectedDifficulty,
                )
            }
            timer.start()
        }
    }

    private fun stopGame() {
        timer.stop()
        generateJob?.cancel()
        undoHistory.clear()
        saveSession.clear()
        _state.update { HoneycombState(selectedDifficulty = it.selectedDifficulty) }
    }

    private fun enterNumber(number: Int) {
        val cell = _state.value.singleSelectedCell ?: return
        editSelected { board, _ -> board.enterNumber(cell, number) }
    }

    /** Applies [change] to the selected cells as one undo step, checks for the solve. */
    private fun editSelected(change: (HoneycombBoard, Set<Int>) -> HoneycombBoard) {
        val current = _state.value
        val board = current.board ?: return
        if (!current.isPlaying) return
        val changed = change(board, current.selectedCells)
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
        val cell = board.hintCell(preferred = current.singleSelectedCell) ?: return
        pushUndo(board)
        _state.update { it.copy(hintsUsed = it.hintsUsed + 1, selectedCells = setOf(cell)) }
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
        timer.stop()
        _state.update { it.copy(elapsedMillis = timer.elapsedNow(), selectedCells = emptySet()) }
        saveSession.clear()
        val solved = _state.value
        // A race board: the score is always 0, the time with the hint penalty ranks
        scoreSubmitter.submit(difficulty = solved.difficulty, score = 0L, timeMillis = solved.totalMillis)
    }

    private fun togglePause() {
        val current = _state.value
        if (!current.isGameStarted || current.isSolved) return
        _state.update { it.copy(isPaused = !it.isPaused) }
    }

    /** Leaving the screen or backgrounding the app freezes the puzzle. */
    private fun pause() {
        val current = _state.value
        if (current.isGameStarted && !current.isSolved) _state.update { it.copy(isPaused = true) }
    }

    /** Null when there is nothing worth keeping (no puzzle or already solved). */
    private fun snapshotOrNull(): HoneycombSnapshot? {
        val current = _state.value
        val board = current.board ?: return null
        if (!current.isGameStarted || current.isSolved) return null
        return HoneycombSnapshot.of(board, current.hintsUsed, current.elapsedMillis)
    }

    /** Brings a saved puzzle back paused; the timer waits until the user resumes. */
    private fun restore(save: GameSave<HoneycombSnapshot>) {
        val data = save.data
        undoHistory.clear()
        _state.update {
            HoneycombState(
                board = data.toBoard(),
                isGameStarted = true,
                isPaused = true,
                elapsedMillis = data.elapsedMillis,
                hintsUsed = data.hintsUsed,
                difficulty = save.difficulty,
                selectedDifficulty = it.selectedDifficulty,
            )
        }
        timer.start(fromElapsedMillis = data.elapsedMillis)
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope is already cancelled here; the write runs on the application scope
        saveSession.persistNow()
    }

    private companion object {
        const val MAX_UNDO_STEPS = 200
        const val TIMER_TICK_MILLIS = 250L
    }
}
