package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CAR_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.railX
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.mix
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.smooth
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

private const val HALF_TURN = PI.toFloat()

/** The goal moves a bit, and it is only known once the server has told where the car stays. */
private const val GOAL_SECONDS = 0.15f

/** Where the car stays on the road, as everybody can hit it there. */
internal class RestingPlace(val x: Float, val z: Float)

/** What is seen of a car after its driver is out. [from]: where that happened. */
internal sealed class CarEnding(private val from: CarState, private val lasts: Float, private val isOver: Boolean) {
    private var passed = if (isOver) lasts else 0f
    private var goal: RestingPlace? = null

    /** As long as nobody has told of another one: so that nobody has to drive through it. */
    protected abstract val ownGoal: RestingPlace

    var x = from.x.toFloat()
        private set
    var z = toWorldZ(from.place)
        private set
    open val y: Float get() = 0f
    open val pitch: Float get() = 0f
    open val roll: Float get() = 0f
    abstract val turn: Float

    /** [goal] null: the server knows no wreck, or not any more. */
    fun follow(seconds: Float, goal: RestingPlace?) {
        passed = minOf(passed + seconds, lasts)
        val share = passed / lasts
        val next = comeCloser(goal, seconds)
        val slowing = share * (2 - share)
        x = mix(from.x.toFloat(), next.x, slowing)
        z = mix(toWorldZ(from.place), next.z, slowing)
        moveTo(share)
    }

    private fun comeCloser(wanted: RestingPlace?, seconds: Float): RestingPlace {
        val before = goal ?: if (isOver) wanted ?: ownGoal else ownGoal
        val share = 1f - exp(-seconds / GOAL_SECONDS)
        return (if (wanted == null) before else RestingPlace(mix(before.x, wanted.x, share), mix(before.z, wanted.z, share))).also { goal = it }
    }

    protected abstract fun moveTo(share: Float)
}

private const val FLIGHT_SECONDS = 1.5f
private const val LIES_BESIDE = 1.9f

/** The first time it comes down, and the second time after it bounced. */
private const val DOWN_AT = 0.62f
private const val DOWN_AGAIN_AT = 0.86f
private const val BOUNCES = 0.28f

/** Hit less far from the middle, the car goes over its front, else around its side. */
private const val OVER_FRONT_WITHIN = 0.3f

/** After a head-on crash: how high, how often around and how it comes to rest depends on how it was hit and on luck. */
internal class CrashFlight(
    from: CarState,
    crash: Crash,
    lanes: Int,
    private val length: Float,
    private val height: Float,
    isOver: Boolean,
) : CarEnding(from, FLIGHT_SECONDS, isOver) {
    // Over the rail beside the own way
    override val ownGoal = RestingPlace(x = (if (from.x < 0) -1 else 1) * (railX(lanes) + CAR_WIDTH / 2 + LIES_BESIDE).toFloat(), z = toWorldZ(from.place) + between(4f, 11f))
    private val side = sideOf(crash.turns)
    private val wildness = shareBetween(crash.strength, 0f, 1f) * between(0.75f, 1.1f)
    private val flies = mix(0.9f, 3f, wildness)
    private val turns = side * mix(0.4f, 1.6f, abs(crash.turns)) * 2 * HALF_TURN * between(0.8f, 1.2f)
    private val isOverFront = abs(crash.turns) < OVER_FRONT_WITHIN
    private val rolls = if (isOverFront) 0f else side * restingRoll(rounds = if (wildness > 0.7f) 2 else 1)
    private val flips = if (isOverFront) -2 * HALF_TURN else 0f

    override var y = 0f
        private set
    private val pointed = -from.turn.toFloat()
    override var turn = pointed
        private set
    override var pitch = 0f
        private set
    override var roll = 0f
        private set

    override fun moveTo(share: Float) {
        val slowing = share * (2 - share)
        val turned = smooth(shareBetween(share, 0f, DOWN_AGAIN_AT))
        turn = pointed + turns * slowing
        pitch = flips * turned
        roll = rolls * turned
        y = liftOf(pitch, roll, length, height) + flies * (arc(share, 0f, DOWN_AT) + BOUNCES * arc(share, DOWN_AT, DOWN_AGAIN_AT))
    }

    private fun arc(share: Float, from: Float, to: Float): Float = shareBetween(share, from, to).let { 4 * it * (1 - it) }

    private companion object {
        /** On its wheels, or sometimes on the roof. */
        fun restingRoll(rounds: Int): Float = (2 * rounds - if (Random.nextInt(3) == 0) 1 else 0) * HALF_TURN
    }
}

private const val ROLL_OUT_SECONDS = 2.6f
private const val FROM_RAIL = 0.2

/** It has had enough: it rolls out. */
internal class Breakdown(from: CarState, lanes: Int, isOver: Boolean) : CarEnding(from, ROLL_OUT_SECONDS, isOver) {
    private val side = if (from.x < 0) -1f else 1f
    private val pointed = -from.turn.toFloat()

    /** Nearly along the road again, whichever way it pointed. */
    private val stopsAt = (if (abs(pointed) > HALF_TURN / 2) sideOf(pointed) * HALF_TURN else 0f) - side * between(0.05f, 0.3f)

    // Beside the road, or where it is on the open land
    override val ownGoal = RestingPlace(x = side * maxOf(abs(from.x), railX(lanes) - CAR_WIDTH / 2 - FROM_RAIL).toFloat(), z = toWorldZ(from.place + from.speed * ROLL_OUT_SECONDS / 2))

    override var turn = pointed
        private set

    override fun moveTo(share: Float) {
        turn = mix(pointed, stopsAt, share)
    }
}

/** So high a car of this [length] and [height] has to be that turns around the middle of its floor, or its corners would be in the road. */
internal fun liftOf(pitch: Float, roll: Float, length: Float, height: Float): Float {
    val low = minOf(0f, height * cos(roll)) - (CAR_WIDTH / 2).toFloat() * abs(sin(roll))
    val high = maxOf(0f, height * cos(roll)) + (CAR_WIDTH / 2).toFloat() * abs(sin(roll))
    val lowest = minOf(low * cos(pitch), high * cos(pitch)) - length / 2 * abs(sin(pitch))
    return -lowest
}
