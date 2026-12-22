package org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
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

@Serializable
data class Platform(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float = 5f,
    val isMoving: Boolean = false,
    val direction: Float = 1f // 1f for right, -1f for left
)

/** How long a schneagg that hopped off its placed bar stays visible while falling. */
internal const val SNAIL_JUMP_MS = 1000L

/**
 * A schneagg that rode the moving bar and jumped off when the bar was placed.
 * Purely visual: the screen animates it from [atElapsedMillis], the loop drops it
 * after [SNAIL_JUMP_MS], and it is not persisted.
 */
data class SnailJump(
    /** Horizontal center of the bar at take-off (game units). */
    val x: Float,
    /** Top edge of the bar at take-off (game units). */
    val y: Float,
    /** 1 when the bar was heading right, -1 when heading left. */
    val direction: Float,
    /** Index of the bar it rode, so the screen can paint it in the same rainbow color. */
    val colorIndex: Int,
    val atElapsedMillis: Long,
)

data class GameState(
    val platforms: List<Platform> = emptyList(),
    val currentPlatform: Platform? = null,
    val snailJumps: List<SnailJump> = emptyList(),
    val score: Int = 0,
    val isGameOver: Boolean = false,
    val isGameStarted: Boolean = false,
    val gameSpeed: Float = 2f,
    val elapsedMillis: Long = 0L,
    val perfectStreak: Int = 0,
    val isPaused: Boolean = false,
)

sealed class GameAction {
    object StartGame : GameAction()
    object PlacePlatform : GameAction()
    object ResetGame : GameAction()
    object TogglePause : GameAction()
    /** Screen is leaving (back, rotation, tab switch): pause and keep the run for the next visit. */
    object LeaveGame : GameAction()
}

class TowerstackViewModel(
    private val gameHighscoreRepository: GameHighscoreRepository,
    gameSaveRepository: GameSaveRepository,
    private val gameDifficultyRepository: GameDifficultyRepository,
) : ViewModel() {

    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val saveSession = GameSaveSession(
        game = GameId.TOWERSTACK,
        serializer = TowerstackSnapshot.serializer(),
        schemaVersion = TOWERSTACK_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )
    /** The screen waits for this before auto-starting a run, so a restored one is never overwritten. */
    val restoreChecked = saveSession.restoreChecked

    private var gameLoopJob: Job? = null
    private var gameStartTime = 0L
    private var currentDifficulty = GameDifficulty.MEDIUM
    
    companion object {
        private const val SCREEN_WIDTH = 300f
        private const val PLATFORM_WIDTH = 80f
        private const val PLATFORM_HEIGHT = 15f
        private const val BASE_Y = 450f
    }
    
    init {
        saveSession.start(onRestore = ::restore, onAppBackgrounded = ::pauseAndPersist)
    }
    
    fun onAction(action: GameAction) {
        when (action) {
            is GameAction.StartGame -> startGame()
            is GameAction.PlacePlatform -> placePlatform()
            is GameAction.ResetGame -> resetGame()
            is GameAction.TogglePause -> togglePause()
            is GameAction.LeaveGame -> pauseAndPersist()
        }
    }

    /** Leaving the screen or backgrounding the app: freeze the run and keep it for the next visit. */
    private fun pauseAndPersist() {
        val current = _gameState.value
        if (current.isGameStarted && !current.isGameOver) {
            _gameState.value = current.copy(isPaused = true)
        }
        persist()
    }

    private fun persist() = saveSession.persist(currentDifficulty, snapshotOrNull())

    /** Null when there is no run worth keeping (not started, already over, or score is 0). */
    private fun snapshotOrNull(): TowerstackSnapshot? {
        val current = _gameState.value
        if (!current.isGameStarted || current.isGameOver) return null
        if (current.score == 0) return null
        return TowerstackSnapshot(
            platforms = current.platforms,
            currentPlatform = current.currentPlatform,
            score = current.score,
            gameSpeed = current.gameSpeed,
            elapsedMillis = current.elapsedMillis,
            perfectStreak = current.perfectStreak,
        )
    }

    /** Brings a saved run back paused; the game loop parks in awaitResume until the user resumes. */
    private fun restore(save: GameSave<TowerstackSnapshot>) {
        val data = save.data
        currentDifficulty = save.difficulty
        gameLoopJob?.cancel()
        gameStartTime = Clock.System.now().toEpochMilliseconds() - data.elapsedMillis
        _gameState.value = GameState(
            platforms = data.platforms,
            currentPlatform = data.currentPlatform,
            score = data.score,
            isGameOver = false,
            isGameStarted = true,
            gameSpeed = data.gameSpeed,
            elapsedMillis = data.elapsedMillis,
            perfectStreak = data.perfectStreak,
            isPaused = true,
        )
        startGameLoop()
    }

    private fun togglePause() {
        val current = _gameState.value
        if (!current.isGameStarted || current.isGameOver) return
        _gameState.value = current.copy(isPaused = !current.isPaused)
    }
    
    private fun startGame() {
        val currentState = _gameState.value
        if (currentState.isGameStarted) return
        
        val basePlatform = Platform(
            x = SCREEN_WIDTH / 2 - PLATFORM_WIDTH / 2,
            y = BASE_Y,
            width = PLATFORM_WIDTH,
            height = PLATFORM_HEIGHT,
            isMoving = false
        )
        
        val firstMovingPlatform = Platform(
            x = 0f,
            y = BASE_Y - PLATFORM_HEIGHT,
            width = PLATFORM_WIDTH,
            height = PLATFORM_HEIGHT,
            isMoving = true,
            direction = 1f
        )
        
        currentDifficulty = gameDifficultyRepository.selected.value
        gameStartTime = Clock.System.now().toEpochMilliseconds()
        _gameState.value = currentState.copy(
            platforms = listOf(basePlatform),
            currentPlatform = firstMovingPlatform,
            isGameStarted = true,
            isGameOver = false,
            gameSpeed = when (currentDifficulty) {
                GameDifficulty.LOW -> 1.5f
                GameDifficulty.MEDIUM -> 2f
                GameDifficulty.HIGH -> 3f
            }
        )

        startGameLoop()
    }
    
    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            while (isActive) {
                val drift = awaitResume { _gameState.value.isPaused }
                if (drift > 0) gameStartTime += drift

                updateMovingPlatform()
                val elapsedMillis = Clock.System.now().toEpochMilliseconds() - gameStartTime
                _gameState.value = _gameState.value.let { state ->
                    state.copy(
                        elapsedMillis = elapsedMillis,
                        snailJumps = state.snailJumps.filter { elapsedMillis - it.atElapsedMillis < SNAIL_JUMP_MS },
                    )
                }
                delay(16.milliseconds) // ~60 FPS
            }
        }
    }
    
    private fun updateMovingPlatform() {
        val currentState = _gameState.value
        val current = currentState.currentPlatform ?: return
        
        if (!current.isMoving) return
        
        val newX = current.x + (current.direction * currentState.gameSpeed)
        val newDirection = if (newX <= 0f || newX + current.width >= SCREEN_WIDTH) {
            -current.direction
        } else {
            current.direction
        }
        
        val updatedPlatform = current.copy(
            x = if (newX <= 0f) 0f else if (newX + current.width >= SCREEN_WIDTH) SCREEN_WIDTH - current.width else newX,
            direction = newDirection
        )
        
        _gameState.value = currentState.copy(currentPlatform = updatedPlatform)
    }
    
    private fun placePlatform() {
        val currentState = _gameState.value
        if (!currentState.isGameStarted || currentState.isGameOver || currentState.isPaused) return
        
        val current = currentState.currentPlatform ?: return
        val platforms = currentState.platforms
        if (platforms.isEmpty()) return
        
        val topPlatform = platforms.last()
        
        // Calculate overlap
        val overlapStart = maxOf(current.x, topPlatform.x)
        val overlapEnd = minOf(current.x + current.width, topPlatform.x + topPlatform.width)
        val overlapWidth = overlapEnd - overlapStart
        
        if (overlapWidth <= 0) {
            // No overlap - game over
            gameOver()
            return
        }

        val accuracy = if (topPlatform.width > 0f) overlapWidth / topPlatform.width else 0f
        val isNearPerfect = accuracy >= 0.99f
        val updatedStreak = if (isNearPerfect) currentState.perfectStreak + 1 else 0

        val (finalX, finalWidth, remainingStreak) = if (updatedStreak >= 3) {
            val bonusWidth = overlapWidth * 0.05f
            val expandedWidth = minOf(overlapWidth + bonusWidth, SCREEN_WIDTH)
            val centeredX = (overlapStart - bonusWidth / 2f).coerceIn(0f, SCREEN_WIDTH - expandedWidth)
            Triple(centeredX, expandedWidth, 0)
        } else {
            Triple(overlapStart, overlapWidth, updatedStreak)
        }
        
        // Create the placed platform (only the overlapping part, expanded if bonus awarded)
        val placedPlatform = Platform(
            x = finalX,
            y = topPlatform.y - PLATFORM_HEIGHT,
            width = finalWidth,
            height = PLATFORM_HEIGHT,
            isMoving = false
        )
        
        // Update score and create new moving platform
        val newScore = currentState.score + 1
        val newPlatforms = platforms + placedPlatform
        val newY = placedPlatform.y - PLATFORM_HEIGHT
        
        val newMovingPlatform = Platform(
            x = 0f,
            y = newY,
            width = finalWidth, // New platform has width of the placed platform
            height = PLATFORM_HEIGHT,
            isMoving = true,
            direction = 1f
        )
        
        // Increase speed slightly every 5 successful placements
        val newSpeed = if (newScore % 5 == 0) {
            (currentState.gameSpeed * 1.1f).coerceAtMost(8f)
        } else {
            currentState.gameSpeed
        }

        // The schneagg riding the bar hops off where the bar was when it landed
        val snailJump = SnailJump(
            x = current.x + current.width / 2f,
            y = current.y,
            direction = current.direction,
            colorIndex = platforms.size,
            atElapsedMillis = currentState.elapsedMillis,
        )
        
        _gameState.value = currentState.copy(
            platforms = newPlatforms,
            currentPlatform = newMovingPlatform,
            snailJumps = currentState.snailJumps + snailJump,
            score = newScore,
            gameSpeed = newSpeed,
            perfectStreak = remainingStreak
        )
    }
    
    private fun gameOver() {
        gameLoopJob?.cancel()
        saveSession.clear()
        _gameState.value = _gameState.value.copy(isGameOver = true)
        submitScore()
    }

    private fun submitScore() {
        val finalScore = _gameState.value.score.toLong()
        val finalTime = Clock.System.now().toEpochMilliseconds() - gameStartTime

        viewModelScope.launch {
            gameHighscoreRepository.submitScore(
                game = GameId.TOWERSTACK,
                difficulty = currentDifficulty,
                score = finalScore,
                timeMillis = finalTime,
            )
        }
    }
    
    private fun resetGame() {
        gameLoopJob?.cancel()
        saveSession.clear()
        _gameState.value = GameState()
    }
    
    override fun onCleared() {
        super.onCleared()
        gameLoopJob?.cancel()
        // viewModelScope is already cancelled here; the write runs on the application scope
        persist()
    }
}

