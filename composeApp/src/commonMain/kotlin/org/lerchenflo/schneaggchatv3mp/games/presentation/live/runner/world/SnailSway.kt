package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Spring
import kotlin.math.abs

/** Radians per meter and second to the side. */
private const val LEAN_PER_SPEED = 0.05f
private const val MOST_LEAN = 0.72f
private const val STRETCH_PER_SPEED = 0.018f
private const val MOST_STRETCH = 0.2f
private const val SQUASH_PER_LANDING = 0.42f
private const val LUNGE_SPEED = 9f
private const val WHIP_SPEED = 14f
private const val TAKE_OFF_SPEED = 3f
private const val STUMBLE_SPEED = 9f

/**
 * How a snail sways on its board. Everything hangs on springs, and the higher up the softer: the board carves first, foot and
 * shell lean after it, head and feelers come last.
 */
internal class SnailSway {
    private val board = Spring(swings = 6f, damping = 0.8f)
    private val foot = Spring(swings = 4.2f, damping = 0.6f)
    private val shell = Spring(swings = 3f, damping = 0.36f)
    private val head = Spring(swings = 2.6f, damping = 0.34f)
    private val feelers = Spring(swings = 2.8f, damping = 0.16f)
    private val stretch = Spring(swings = 4f, damping = 0.36f, start = 1f)
    private val lunge = Spring(swings = 3.2f, damping = 0.6f)
    private val feelersBack = Spring(swings = 3f, damping = 0.2f)

    /** All as rolls, to the right they are negative. */
    val boardRoll: Float get() = -board.value
    val footRoll: Float get() = -foot.value - lunge.value * 0.9f

    /** Of the shell on the foot, of the head on the foot and of the feelers on the head. */
    val shellRoll: Float get() = foot.value - shell.value
    val headRoll: Float get() = foot.value - head.value
    val feelersRoll: Float get() = head.value - feelers.value

    /** Looks to where it goes. */
    val headTurn: Float get() = -board.value * 0.9f
    val feelersPitch: Float get() = feelersBack.value

    /** To the side of the board, in meters. */
    val aside: Float get() = lunge.value

    /** 1 normal, less flat, more tall. */
    val tallness: Float get() = stretch.value

    /** [sideways] and [upwards] in meters per second, [upwards] 0 on the ground. */
    fun follow(sideways: Float, upwards: Float, seconds: Float) {
        val lean = (sideways * LEAN_PER_SPEED).coerceIn(-MOST_LEAN, MOST_LEAN)
        board.follow(lean, seconds)
        foot.follow(board.value, seconds)
        shell.follow(foot.value, seconds)
        head.follow(shell.value, seconds)
        feelers.follow(head.value, seconds)
        lunge.follow(0f, seconds)
        val stretched = 1f + (abs(upwards) * STRETCH_PER_SPEED).coerceAtMost(MOST_STRETCH)
        stretch.follow(stretched, seconds)
        feelersBack.follow((upwards * 0.05f).coerceIn(-0.5f, 0.5f), seconds)
    }

    /** [speed] in meters per second. */
    fun land(speed: Float) = stretch.push(-speed * SQUASH_PER_LANDING)

    fun takeOff() = stretch.push(TAKE_OFF_SPEED)

    /** Nearly falls: the board slides away to a [side], everything above it swings against that. */
    fun stumble(side: Int) {
        board.push(side * STUMBLE_SPEED)
        foot.push(-side * STUMBLE_SPEED)
        head.push(-side * STUMBLE_SPEED * 2)
    }

    /** The feelers come after everything else. */
    fun whipFeelers() = feelersBack.push(WHIP_SPEED)

    /** Throws itself to a side, against somebody. */
    fun lunge(side: Int) = lunge.push(side * LUNGE_SPEED)
}
