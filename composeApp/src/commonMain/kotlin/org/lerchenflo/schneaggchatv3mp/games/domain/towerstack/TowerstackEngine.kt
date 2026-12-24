package org.lerchenflo.schneaggchatv3mp.games.domain.towerstack

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.engine.RealtimeGameRules

/** Size of the play area in game units; the screen scales it to the space it has. */
const val TOWERSTACK_WIDTH = 300f
const val TOWERSTACK_HEIGHT = 500f

/** Top edge of the bottom bar. */
const val TOWERSTACK_BASE_Y = 450f

/** How long a schneagg that hopped off its placed bar stays visible while falling. */
const val SNAIL_JUMP_MS = 1000L

private const val PLATFORM_WIDTH = 80f
private const val PLATFORM_HEIGHT = 15f

/** Share of the bar below that must be covered for a placement to count as perfect. */
private const val PERFECT_ACCURACY = 0.99f

/** This many perfect placements in a row widen the bar by [BONUS_WIDTH_FACTOR]. */
private const val PERFECT_STREAK_FOR_BONUS = 3
private const val BONUS_WIDTH_FACTOR = 0.05f

/** The bar gets faster by [SPEED_UP_FACTOR] every this many placed bars. */
private const val PLACEMENTS_PER_SPEED_UP = 5
private const val SPEED_UP_FACTOR = 1.1f
private const val MAX_SPEED = 8f

/** The bar moves by the game speed in this time, however often a frame comes. */
private const val SPEED_MILLIS = 16f

@Serializable
data class Platform(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float = 5f,
    val isMoving: Boolean = false,
    val direction: Float = 1f // 1f for right, -1f for left
)

/**
 * A schneagg that rode the moving bar and jumped off when the bar was placed.
 * Purely visual: the screen animates it from [atElapsedMillis], the engine drops it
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

data class TowerstackGame(
    val platforms: List<Platform> = emptyList(),
    val currentPlatform: Platform? = null,
    val snailJumps: List<SnailJump> = emptyList(),
    val score: Int = 0,
    val gameSpeed: Float = 2f,
    val perfectStreak: Int = 0,
    val elapsedMillis: Long = 0L,
    val difficulty: GameDifficulty = GameDifficulty.MEDIUM,
    val isOver: Boolean = false,
)

/** The only move of the game: drop the moving bar onto the tower. */
data object PlacePlatform

class TowerstackEngine : RealtimeGameRules<TowerstackGame, PlacePlatform> {

    fun newGame(difficulty: GameDifficulty) = TowerstackGame(
        platforms = listOf(
            Platform(
                x = TOWERSTACK_WIDTH / 2 - PLATFORM_WIDTH / 2,
                y = TOWERSTACK_BASE_Y,
                width = PLATFORM_WIDTH,
                height = PLATFORM_HEIGHT,
            )
        ),
        currentPlatform = movingPlatform(y = TOWERSTACK_BASE_Y - PLATFORM_HEIGHT, width = PLATFORM_WIDTH),
        gameSpeed = startSpeed(difficulty),
        difficulty = difficulty,
    )

    override fun apply(state: TowerstackGame, move: PlacePlatform): TowerstackGame {
        if (state.isOver) return state
        val moving = state.currentPlatform ?: return state
        val top = state.platforms.lastOrNull() ?: return state

        val overlapStart = maxOf(moving.x, top.x)
        val overlapWidth = minOf(moving.x + moving.width, top.x + top.width) - overlapStart
        if (overlapWidth <= 0) return state.copy(isOver = true)

        val streak = if (isNearPerfect(overlapWidth, top)) state.perfectStreak + 1 else 0
        val hasBonus = streak >= PERFECT_STREAK_FOR_BONUS
        val placed = placedPlatform(overlapStart, overlapWidth, y = top.y - PLATFORM_HEIGHT, hasBonus = hasBonus)
        val score = state.score + 1

        return state.copy(
            platforms = state.platforms + placed,
            currentPlatform = movingPlatform(y = placed.y - PLATFORM_HEIGHT, width = placed.width),
            snailJumps = state.snailJumps + jumpOff(state, moving),
            score = score,
            gameSpeed = speedAfter(score, state.gameSpeed),
            perfectStreak = if (hasBonus) 0 else streak,
        )
    }

    override fun tick(state: TowerstackGame, deltaMillis: Long): TowerstackGame {
        if (state.isOver) return state
        val elapsedMillis = state.elapsedMillis + deltaMillis
        return state.copy(
            currentPlatform = state.currentPlatform?.let { moved(it, distance = state.gameSpeed * deltaMillis / SPEED_MILLIS) },
            elapsedMillis = elapsedMillis,
            snailJumps = state.snailJumps.filter { elapsedMillis - it.atElapsedMillis < SNAIL_JUMP_MS },
        )
    }

    override fun isOver(state: TowerstackGame): Boolean = state.isOver

    override fun score(state: TowerstackGame): Long = state.score.toLong()

    private fun startSpeed(difficulty: GameDifficulty): Float = when (difficulty) {
        GameDifficulty.LOW -> 1.5f
        GameDifficulty.MEDIUM -> 2f
        GameDifficulty.HIGH -> 3f
    }

    private fun speedAfter(score: Int, speed: Float): Float =
        if (score % PLACEMENTS_PER_SPEED_UP == 0) (speed * SPEED_UP_FACTOR).coerceAtMost(MAX_SPEED) else speed

    private fun movingPlatform(y: Float, width: Float) = Platform(
        x = 0f,
        y = y,
        width = width,
        height = PLATFORM_HEIGHT,
        isMoving = true,
        direction = 1f,
    )

    /** The bar [distance] further; at the edge of the play area it stops there and turns around. */
    private fun moved(platform: Platform, distance: Float): Platform {
        if (!platform.isMoving) return platform
        val x = platform.x + platform.direction * distance
        return when {
            x <= 0f -> platform.copy(x = 0f, direction = -platform.direction)
            x + platform.width >= TOWERSTACK_WIDTH ->
                platform.copy(x = TOWERSTACK_WIDTH - platform.width, direction = -platform.direction)
            else -> platform.copy(x = x)
        }
    }

    private fun isNearPerfect(overlapWidth: Float, top: Platform): Boolean =
        top.width > 0f && overlapWidth / top.width >= PERFECT_ACCURACY

    /** Only the overlapping part stays; [hasBonus] widens it a little to both sides. */
    private fun placedPlatform(overlapStart: Float, overlapWidth: Float, y: Float, hasBonus: Boolean): Platform {
        if (!hasBonus) return Platform(x = overlapStart, y = y, width = overlapWidth, height = PLATFORM_HEIGHT)
        val bonusWidth = overlapWidth * BONUS_WIDTH_FACTOR
        val width = minOf(overlapWidth + bonusWidth, TOWERSTACK_WIDTH)
        return Platform(
            x = (overlapStart - bonusWidth / 2f).coerceIn(0f, TOWERSTACK_WIDTH - width),
            y = y,
            width = width,
            height = PLATFORM_HEIGHT,
        )
    }

    /** The schneagg riding the bar hops off where the bar was when it landed. */
    private fun jumpOff(state: TowerstackGame, platform: Platform) = SnailJump(
        x = platform.x + platform.width / 2f,
        y = platform.y,
        direction = platform.direction,
        colorIndex = state.platforms.size,
        atElapsedMillis = state.elapsedMillis,
    )
}
