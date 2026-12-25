package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.DUCK_MS
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Spring
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.mix
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.pow

private const val TURNS_PER_DUCK = 2f

/** Above 1: begins fast and ends slowly. */
private const val SPIN_SLOWS_DOWN = 2.4f
private const val SPIN_SETTLES_SECONDS = 0.045f
private const val HOP_SECONDS = 0.16f
private const val HOP_HEIGHT = 0.28f

/** The feelers only follow when the head is this far inside. */
private const val FEELERS_WAIT_UNTIL = 0.8f
private const val FULL_TURN = 2 * PI.toFloat()

/**
 * How a snail ducks: it slips into its shell, the feelers last. The shell drops onto the board and spins like a top,
 * until the snail pops out again.
 */
internal class SnailTuck {
    private val head = Spring(swings = 5f, damping = 0.45f)
    private val feelers = Spring(swings = 6.5f, damping = 0.4f)
    private val down = Spring(swings = 4.5f, damping = 0.6f)

    private var isOnGround = true
    private var spinsSince = 0L

    /** All in full turns. With [turnsAfter] the snail looks ahead again. */
    private var turns = 0f
    private var turnsBefore = 0f
    private var turnsAfter = 0f

    var isTucked = false
        private set

    /** 0 outside, 1 completely in the shell, a bit below 0 when it pops out. */
    val headInside: Float get() = head.value.coerceAtMost(1f)
    val feelersInside: Float get() = feelers.value.coerceAtMost(1f)

    /** 0 on the foot, 1 on the board. */
    val shellDown: Float get() = down.value

    /** Of the shell, in radians. */
    val turned: Float get() = turns * FULL_TURN

    /** Of the shell over the board, when it lets itself fall into it. */
    var hop = 0f
        private set

    fun follow(isTucked: Boolean, isOnGround: Boolean, now: Long, seconds: Float) {
        val hitsGround = isOnGround && !this.isOnGround
        if (isTucked && (!this.isTucked || hitsGround || now - spinsSince >= DUCK_MS)) spinOn(now)
        if (!isTucked && this.isTucked) turnsAfter = ceil(turns)
        this.isTucked = isTucked
        this.isOnGround = isOnGround
        head.follow(if (isTucked) 1f else 0f, seconds)
        feelers.follow(if (isTucked && head.value > FEELERS_WAIT_UNTIL) 1f else 0f, seconds)
        down.follow(if (isTucked) 1f else 0f, seconds)
        spin(now, seconds)
        val hopShare = (now - spinsSince) / 1000f / HOP_SECONDS
        hop = if (isTucked && isOnGround && hopShare in 0f..1f) 4 * hopShare * (1 - hopShare) * HOP_HEIGHT else 0f
    }

    private fun spinOn(now: Long) {
        spinsSince = now
        turnsBefore = turns - turnsAfter
        turnsAfter = TURNS_PER_DUCK
    }

    private fun spin(now: Long, seconds: Float) {
        if (isTucked) {
            val left = 1f - shareBetween((now - spinsSince).toFloat(), 0f, DUCK_MS.toFloat())
            turns = mix(turnsAfter, turnsBefore, left.pow(SPIN_SLOWS_DOWN))
        } else {
            turns += (turnsAfter - turns) * (1f - exp(-seconds / SPIN_SETTLES_SECONDS))
        }
    }
}
