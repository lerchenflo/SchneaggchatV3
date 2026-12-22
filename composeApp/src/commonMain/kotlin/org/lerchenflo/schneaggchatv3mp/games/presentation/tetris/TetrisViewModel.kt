package org.lerchenflo.schneaggchatv3mp.games.presentation.tetris

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficultyRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSave
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.awaitResume
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

data class TetrisState(
    val board: List<List<Color?>> = List(20) { List(10) { null } },
    val currentPiece: Tetromino? = null,
    val nextPiece: Tetromino? = null,
    val piecePosition: Pair<Int, Int> = 0 to 0, // Row, Column
    val score: Int = 0,
    val isGameOver: Boolean = false,
    val isPlaying: Boolean = false,
    val gameTime: Long = 0L, // Total game time in milliseconds
    val isSoftDropping: Boolean = false,
    val isPaused: Boolean = false,
)

/** Row the current piece would land on if dropped straight down; null when no piece is active. */
fun TetrisState.landingRow(): Int? {
    val piece = currentPiece ?: return null
    val (row, col) = piecePosition
    var dropRow = row
    while (canPlace(piece, dropRow + 1, col)) {
        dropRow++
    }
    return dropRow
}

/** Whether the piece fits at the given position on this board. */
fun TetrisState.canPlace(piece: Tetromino, row: Int, col: Int): Boolean {
    return piece.getShape().all { (rOffset, cOffset) ->
        val targetRow = row + rOffset
        val targetCol = col + cOffset

        targetRow < 20 && targetCol in 0..9 && (targetRow < 0 || board[targetRow][targetCol] == null)
    }
}

enum class TetrominoType {
    I, J, L, O, S, T, Z
}

data class Tetromino(
    val type: TetrominoType,
    val rotation: Int = 0, // 0, 1, 2, 3
    val color: Color
) {
    // Returns list of (row, col) offsets relative to pivot
    fun getShape(): List<Pair<Int, Int>> {
        return when (type) {
            TetrominoType.I -> when (rotation % 2) {
                0 -> listOf(0 to -1, 0 to 0, 0 to 1, 0 to 2) 
                else -> listOf(-1 to 1, 0 to 1, 1 to 1, 2 to 1)
            }
            TetrominoType.J -> when (rotation % 4) {
                0 -> listOf(-1 to -1, 0 to -1, 0 to 0, 0 to 1)
                1 -> listOf(-1 to 1, -1 to 0, 0 to 0, 1 to 0)
                2 -> listOf(0 to -1, 0 to 0, 0 to 1, 1 to 1) 
                else -> listOf(1 to -1, 1 to 0, 0 to 0, -1 to 0) // Fixed rotation
            }
            TetrominoType.L -> when (rotation % 4) {
                 0 -> listOf(0 to -1, 0 to 0, 0 to 1, -1 to 1)
                 1 -> listOf(-1 to 0, 0 to 0, 1 to 0, 1 to 1)
                 2 -> listOf(1 to -1, 0 to -1, 0 to 0, 0 to 1)
                 else -> listOf(-1 to -1, -1 to 0, 0 to 0, 1 to 0)
            }
            TetrominoType.O -> listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1)
            TetrominoType.S -> when (rotation % 2) {
                0 -> listOf(0 to -1, 0 to 0, -1 to 0, -1 to 1)
                else -> listOf(-1 to 0, 0 to 0, 0 to 1, 1 to 1)
            }
            TetrominoType.T -> when (rotation % 4) {
                0 -> listOf(0 to -1, 0 to 0, 0 to 1, -1 to 0)
                1 -> listOf(-1 to 0, 0 to 0, 1 to 0, 0 to 1)
                2 -> listOf(0 to -1, 0 to 0, 0 to 1, 1 to 0)
                else -> listOf(-1 to 0, 0 to 0, 1 to 0, 0 to -1)
            }
            TetrominoType.Z -> when (rotation % 2) {
                0 -> listOf(-1 to -1, -1 to 0, 0 to 0, 0 to 1)
                else -> listOf(1 to 0, 0 to 0, 0 to 1, -1 to 1)
            }
        }
    }
}

/** Granularity of the game loop in ms — small enough for the soft drop to react instantly. */
private const val LOOP_RESOLUTION = 25L

class TetrisViewModel(
    private val gameHighscoreRepository: GameHighscoreRepository,
    gameSaveRepository: GameSaveRepository,
    private val gameDifficultyRepository: GameDifficultyRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(TetrisState())
    val state = _state.asStateFlow()

    private val saveSession = GameSaveSession(
        game = GameId.TETRIS,
        serializer = TetrisSnapshot.serializer(),
        schemaVersion = TETRIS_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )
    /** The screen waits for this before auto-starting a run, so a restored one is never overwritten. */
    val restoreChecked = saveSession.restoreChecked

    private var gameLoopJob: Job? = null
    private var baseTickRate = 500L // ms, set from the selected difficulty on game start
    private val softDropMultiplier = 0.1f // 10x faster when soft dropping
    private var gameStartTime = 0L
    private var currentDifficulty = GameDifficulty.MEDIUM
    private var ignoreSoftDropUntilReset = false
    
    private fun getCurrentTickRate(): Long {
        val currentState = _state.value
        val speedMultiplier = calculateSpeedMultiplier(currentState.gameTime)
        val tickRate = (baseTickRate / speedMultiplier).toLong()
        
        return if (currentState.isSoftDropping) {
            (tickRate * softDropMultiplier).toLong()
        } else {
            tickRate
        }
    }
    
    private fun calculateSpeedMultiplier(gameTime: Long): Float {
        // Increase speed every 30 seconds, max 3x speed
        val speedIncreaseInterval = 30000L // 30 seconds
        val maxSpeedMultiplier = 3f
        val speedIncrease = (gameTime / speedIncreaseInterval).toFloat()
        return (1f + speedIncrease).coerceAtMost(maxSpeedMultiplier)
    }

    init {
        saveSession.start(onRestore = ::restore, onAppBackgrounded = ::leaveGame)
    }

    private fun applyDifficulty(difficulty: GameDifficulty) {
        currentDifficulty = difficulty
        baseTickRate = when (difficulty) {
            GameDifficulty.LOW -> 650L
            GameDifficulty.MEDIUM -> 500L
            GameDifficulty.HIGH -> 350L
        }
    }

    fun startGame() {
        applyDifficulty(gameDifficultyRepository.selected.value)
        gameStartTime = Clock.System.now().toEpochMilliseconds()
        _state.value = TetrisState(isPlaying = true)
        spawnPiece()
        startGameLoop()
    }

    /** Leaving the screen or backgrounding the app: freeze the run and keep it for the next visit. */
    fun leaveGame() {
        val current = _state.value
        if (current.isPlaying && !current.isGameOver) {
            _state.update { it.copy(isPaused = true, isSoftDropping = false) }
        }
        persist()
    }

    private fun persist() = saveSession.persist(currentDifficulty, snapshotOrNull())

    /** Null when there is no run worth keeping: not started, already over, or an untouched board. */
    private fun snapshotOrNull(): TetrisSnapshot? {
        val current = _state.value
        if (!current.isPlaying || current.isGameOver) return null
        // Not "score == 0": the score only moves on a line clear, so minutes of stacking can
        // legitimately sit at zero and used to be thrown away on every background
        if (current.score == 0 && current.board.all { row -> row.all { it == null } }) return null
        return TetrisSnapshot(
            board = current.board.map { row -> row.map { it?.toArgb() } },
            currentPiece = current.currentPiece?.toSnapshot(),
            nextPiece = current.nextPiece?.toSnapshot(),
            pieceRow = current.piecePosition.first,
            pieceCol = current.piecePosition.second,
            score = current.score,
            gameTime = current.gameTime,
        )
    }

    /** Brings a saved run back paused; the game loop parks in awaitResume until the user resumes. */
    private fun restore(save: GameSave<TetrisSnapshot>) {
        val data = save.data
        applyDifficulty(save.difficulty)
        gameLoopJob?.cancel()
        ignoreSoftDropUntilReset = false
        gameStartTime = Clock.System.now().toEpochMilliseconds() - data.gameTime
        _state.value = TetrisState(
            board = data.board.map { row -> row.map { argb -> argb?.let { Color(it) } } },
            currentPiece = data.currentPiece?.toTetromino(),
            nextPiece = data.nextPiece?.toTetromino(),
            piecePosition = data.pieceRow to data.pieceCol,
            score = data.score,
            isGameOver = false,
            isPlaying = true,
            gameTime = data.gameTime,
            isSoftDropping = false,
            isPaused = true,
        )
        startGameLoop()
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            var elapsedInTick = 0L
            while (state.value.isPlaying && !state.value.isGameOver) {
                val drift = awaitResume { _state.value.isPaused }
                if (drift > 0) gameStartTime += drift

                val currentTime = Clock.System.now().toEpochMilliseconds()
                val gameTime = currentTime - gameStartTime
                _state.update { it.copy(gameTime = gameTime) }

                // Tick in small slices so starting a soft drop takes effect right
                // away instead of only after the current (slow) tick has elapsed.
                delay(LOOP_RESOLUTION.milliseconds)
                elapsedInTick += LOOP_RESOLUTION

                if (elapsedInTick >= getCurrentTickRate()) {
                    elapsedInTick = 0L
                    moveDown()
                }
            }
        }
    }

    /** Ends the current run without submitting a score and returns to the start screen. */
    fun stopGame() {
        gameLoopJob?.cancel()
        saveSession.clear()
        _state.value = TetrisState()
    }

    fun togglePause() {
        val current = _state.value
        if (!current.isPlaying || current.isGameOver) return
        _state.update { it.copy(isPaused = !it.isPaused) }
    }

    fun restartGame() {
        gameStartTime = Clock.System.now().toEpochMilliseconds()
        startGame()
    }

    private fun randomPiece(): Tetromino {
        val type = TetrominoType.entries.random()
        val color = when (type) {
            TetrominoType.I -> Color.Cyan
            TetrominoType.J -> Color.Blue
            TetrominoType.L -> Color(0xFFFFA500) // Orange
            TetrominoType.O -> Color.Yellow
            TetrominoType.S -> Color.Green
            TetrominoType.T -> Color.Magenta
            TetrominoType.Z -> Color.Red
        }
        return Tetromino(type, 0, color)
    }

    private fun spawnPiece() {
        // The piece shown in the preview becomes the falling one, and a new
        // preview piece is drawn behind it.
        val piece = _state.value.nextPiece ?: randomPiece()
        val startRow = 1 // Start slightly visible
        val startCol = 4

        if (!isValidMove(piece, startRow, startCol)) {
             _state.update { it.copy(isGameOver = true, isPlaying = false, nextPiece = null) }
             gameLoopJob?.cancel()
             saveSession.clear()
             submitScore()
        } else {
             _state.update {
                it.copy(
                    currentPiece = piece,
                    nextPiece = randomPiece(),
                    piecePosition = startRow to startCol
                )
            }
        }
    }


    fun moveLeft() {
        move(0, -1)
    }

    fun moveRight() {
        move(0, 1)
    }

    private fun move(rowOffset: Int, colOffset: Int) {
        val currentState = _state.value
        if (!currentState.isPlaying || currentState.isGameOver || currentState.isPaused || currentState.currentPiece == null) return

        val (r, c) = currentState.piecePosition
        if (isValidMove(currentState.currentPiece, r + rowOffset, c + colOffset)) {
            _state.update {
                it.copy(piecePosition = (r + rowOffset) to (c + colOffset))
            }
        } else if (rowOffset > 0) {
            // Hit bottom or piece when moving down
            lockPiece()
        }
    }
    
    fun rotate() {
        val currentState = _state.value
        if (!currentState.isPlaying || currentState.isGameOver || currentState.isPaused || currentState.currentPiece == null) return

        val currentPiece = currentState.currentPiece
        val nextRotation = (currentPiece.rotation + 1) % 4
        val rotatedPiece = currentPiece.copy(rotation = nextRotation)
        
        if (isValidMove(rotatedPiece, currentState.piecePosition.first, currentState.piecePosition.second)) {
             _state.update { it.copy(currentPiece = rotatedPiece) }
        } else {
            // Wall kick attempt (simple: try 1 left, 1 right)
             if (isValidMove(rotatedPiece, currentState.piecePosition.first, currentState.piecePosition.second - 1)) {
                 _state.update { it.copy(currentPiece = rotatedPiece, piecePosition = currentState.piecePosition.first to currentState.piecePosition.second - 1) }
             } else if (isValidMove(rotatedPiece, currentState.piecePosition.first, currentState.piecePosition.second + 1)) {
                 _state.update { it.copy(currentPiece = rotatedPiece, piecePosition = currentState.piecePosition.first to currentState.piecePosition.second + 1) }
             }
        }
    }
    
    fun hardDrop() {
       val currentState = _state.value
        if (!currentState.isPlaying || currentState.isGameOver || currentState.isPaused || currentState.currentPiece == null) return
        
        var dropRow = currentState.piecePosition.first
        while (isValidMove(currentState.currentPiece, dropRow + 1, currentState.piecePosition.second)) {
            dropRow++
        }
        
        _state.update { it.copy(piecePosition = dropRow to currentState.piecePosition.second) }
        lockPiece()
    }


    private fun moveDown() {
        move(1, 0)
    }

    private fun isValidMove(piece: Tetromino, row: Int, col: Int): Boolean {
        return _state.value.canPlace(piece, row, col)
    }

    fun setSoftDropping(isSoftDropping: Boolean) {
        if (_state.value.isPaused) return
        if (isSoftDropping) {
            if (!ignoreSoftDropUntilReset) {
                _state.update { it.copy(isSoftDropping = true) }
            }
        } else {
            ignoreSoftDropUntilReset = false
            _state.update { it.copy(isSoftDropping = false) }
        }
    }

    private fun lockPiece() {
        val currentState = _state.value
        val piece = currentState.currentPiece ?: return
        val (pRow, pCol) = currentState.piecePosition
        
        // Reset soft dropping when piece lands
        if (currentState.isSoftDropping) {
            ignoreSoftDropUntilReset = true
            _state.update { it.copy(isSoftDropping = false) }
        }
        
        val newBoard = currentState.board.map { it.toMutableList() }.toMutableList()
        
        piece.getShape().forEach { (r, c) ->
            val boardRow = pRow + r
            val boardCol = pCol + c
            if (boardRow in 0..19 && boardCol in 0..9) {
                newBoard[boardRow][boardCol] = piece.color
            }
        }
        
        // Clear lines
        val linesToClear = mutableListOf<Int>()
        newBoard.forEachIndexed { index, row ->
            if (row.all { it != null }) {
                linesToClear.add(index)
            }
        }
        
        var scoreAdd = 0
        if (linesToClear.isNotEmpty()) {
            linesToClear.forEach { 
                newBoard.removeAt(it)
                newBoard.add(0, MutableList(10) { null })
            }
            scoreAdd = when(linesToClear.size) {
                1 -> 100
                2 -> 300
                3 -> 500
                4 -> 800
                else -> 0
            }
        }
        
        _state.update {
            it.copy(
                board = newBoard,
                score = it.score + scoreAdd,
                currentPiece = null
            )
        }

        spawnPiece()
    }

    private fun submitScore() {
        val finalScore = _state.value.score.toLong()
        val finalTime = Clock.System.now().toEpochMilliseconds() - gameStartTime

        viewModelScope.launch {
            gameHighscoreRepository.submitScore(
                game = GameId.TETRIS,
                difficulty = currentDifficulty,
                score = finalScore,
                timeMillis = finalTime,
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        gameLoopJob?.cancel()
        // viewModelScope is already cancelled here; the write runs on the application scope
        persist()
    }
}
