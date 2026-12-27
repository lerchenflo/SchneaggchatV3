package org.lerchenflo.schneaggchatv3mp.games.domain.towerstack

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.engine.RealtimeGameRules

/** How long a schneagg that hopped off its placed bar stays visible while falling. */
const val SNAIL_JUMP_MS = 1000L

/** How long what was cut off stays visible while falling. */
const val CUT_FALL_MS = 1200L

/** Share of the block below that must be covered for a placement to count as perfect. */
private const val PERFECT_ACCURACY = 0.99f

/** This many perfect placements in a row widen the block by [BONUS_SIZE_FACTOR]. */
private const val PERFECT_STREAK_FOR_BONUS = 3
private const val BONUS_SIZE_FACTOR = 0.05f

/** The bar gets faster by [SPEED_UP_FACTOR] every this many placed bars. */
private const val PLACEMENTS_PER_SPEED_UP = 5
private const val SPEED_UP_FACTOR = 1.1f
private const val MAX_SPEED = 8f

/** The bar moves by the game speed in this time, however often a frame comes. */
private const val SPEED_MILLIS = 16f

/** The bar over the tower. [direction]: 1 away from the start of its [axis], -1 back. */
@Serializable
data class SlidingBlock(val area: BlockArea, val axis: SlideAxis, val direction: Float = 1f)

/**
 * A schneagg that rode the moving bar and jumped off when the bar was placed.
 * Purely visual like [CutPiece]: the screen animates it from [atElapsedMillis], the engine drops it
 * after [SNAIL_JUMP_MS], and it is not persisted.
 */
data class SnailJump(val from: SlidingBlock, /** How high in the tower, the ground is 0. */ val level: Int, val atElapsedMillis: Long)

/** What hung over when the bar of [level] was placed. */
data class CutPiece(val area: BlockArea, val axis: SlideAxis, val level: Int, val atElapsedMillis: Long)

data class TowerstackGame(
    /** From the ground up. */
    val blocks: List<BlockArea> = emptyList(),
    val moving: SlidingBlock? = null,
    val snailJumps: List<SnailJump> = emptyList(),
    val cutPieces: List<CutPiece> = emptyList(),
    val score: Int = 0,
    val gameSpeed: Float = 2f,
    val perfectStreak: Int = 0,
    val elapsedMillis: Long = 0L,
    val difficulty: GameDifficulty = GameDifficulty.MEDIUM,
    val isOver: Boolean = false,
)

/** The only move of the game: drop the moving bar onto the tower. */
data object PlacePlatform

/** Bars come from two directions in turn, what hangs over is cut off. */
class TowerstackEngine : RealtimeGameRules<TowerstackGame, PlacePlatform> {

    fun newGame(difficulty: GameDifficulty) = TowerstackGame(
        blocks = listOf(BlockArea.GROUND),
        moving = nextBar(top = BlockArea.GROUND, height = 0),
        gameSpeed = startSpeed(difficulty),
        difficulty = difficulty,
    )

    override fun apply(state: TowerstackGame, move: PlacePlatform): TowerstackGame {
        if (state.isOver) return state
        val moving = state.moving ?: return state
        val top = state.blocks.lastOrNull() ?: return state
        val axis = moving.axis

        val start = maxOf(moving.area.startOn(axis), top.startOn(axis))
        val size = minOf(moving.area.endOn(axis), top.endOn(axis)) - start
        if (size <= 0) return state.copy(isOver = true)

        val streak = if (size / top.sizeOn(axis) >= PERFECT_ACCURACY) state.perfectStreak + 1 else 0
        val hasBonus = streak >= PERFECT_STREAK_FOR_BONUS
        val covered = top.with(axis, start, size)
        val placed = if (hasBonus) covered.widenedOn(axis) else covered
        val score = state.score + 1
        val level = state.blocks.size
        val cutPiece = moving.area.overhangBeside(covered, axis)?.let { CutPiece(it, axis, level, state.elapsedMillis) }

        return state.copy(
            blocks = state.blocks + placed,
            moving = nextBar(top = placed, height = score),
            snailJumps = state.snailJumps + SnailJump(moving, level, state.elapsedMillis),
            cutPieces = state.cutPieces + listOfNotNull(cutPiece),
            score = score,
            gameSpeed = speedAfter(score, state.gameSpeed),
            perfectStreak = if (hasBonus) 0 else streak,
        )
    }

    override fun tick(state: TowerstackGame, deltaMillis: Long): TowerstackGame {
        if (state.isOver) return state
        val elapsedMillis = state.elapsedMillis + deltaMillis
        return state.copy(
            moving = state.moving?.movedBy(state.gameSpeed * deltaMillis / SPEED_MILLIS),
            elapsedMillis = elapsedMillis,
            snailJumps = state.snailJumps.filter { elapsedMillis - it.atElapsedMillis < SNAIL_JUMP_MS },
            cutPieces = state.cutPieces.filter { elapsedMillis - it.atElapsedMillis < CUT_FALL_MS },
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

    /** As big as the [top] and exactly over it on the axis it doesn't slide on. */
    private fun nextBar(top: BlockArea, height: Int): SlidingBlock {
        val axis = SlideAxis.atHeight(height)
        return SlidingBlock(area = top.with(axis, start = 0f), axis = axis)
    }

    /** At the edge of the field it stops there and turns around. */
    private fun SlidingBlock.movedBy(distance: Float): SlidingBlock {
        val end = TOWER_FIELD_SIZE - area.sizeOn(axis)
        val start = area.startOn(axis) + direction * distance
        return when {
            start <= 0f -> copy(area = area.with(axis, 0f), direction = 1f)
            start >= end -> copy(area = area.with(axis, end), direction = -1f)
            else -> copy(area = area.with(axis, start))
        }
    }

    /** A little to both sides. */
    private fun BlockArea.widenedOn(axis: SlideAxis): BlockArea {
        val bonus = sizeOn(axis) * BONUS_SIZE_FACTOR
        val size = minOf(sizeOn(axis) + bonus, TOWER_FIELD_SIZE)
        return with(axis, (startOn(axis) - bonus / 2).coerceIn(0f, TOWER_FIELD_SIZE - size), size)
    }
}
