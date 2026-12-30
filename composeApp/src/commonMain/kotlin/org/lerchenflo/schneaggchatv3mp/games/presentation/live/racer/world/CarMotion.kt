package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.GRAVITY
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Follower
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Spring
import kotlin.math.atan

private const val PITCH_PER_FORCE = 0.0042f
private const val ROLL_PER_FORCE = 0.0036f
private const val MOST_FORCE = 30f
private const val KICK = 0.9f

private const val NORMAL_LEAN = 1f

/** How far the body leans, the index is the `model` in the frames: a sports car is low and stiff, a van high and soft. */
private val LEANS = listOf(
    /* sports car  */ 0.4f,
    /* convertible */ 0.65f,
    /* estate      */ 0.95f,
    /* off-roader  */ 1.4f,
    /* pickup      */ 1.25f,
    /* big van     */ 1.5f,
    /* tractor     */ 1.2f,
)

/** How fast a motorcycle leans over, and at most how far, in radians. */
private const val LEANS_WITHIN_SECONDS = 0.13f
private const val LEANS_AT_MOST = 0.95f

/** How the body of a car leans on its springs: back with the gas, forward with the brake, outwards in a turn. And how a motorcycle leans into a turn, see [intoTurn]. */
internal class CarMotion(model: Int) {
    private val lean = LEANS.getOrElse(model) { NORMAL_LEAN }
    private val pitchSpring = Spring(swings = 1.9f, damping = 0.42f)
    private val rollSpring = Spring(swings = 2.1f, damping = 0.38f)
    private var forward: Float? = null
    private var aside = 0f

    val pitch: Float get() = pitchSpring.value
    val roll: Float get() = rollSpring.value

    private val leaning = Follower(LEANS_WITHIN_SECONDS)

    /** How far a motorcycle leans to the right, in radians: as far as it has to at this speed in this turn, without any swinging. */
    val intoTurn: Float get() = leaning.value

    /**
     * Lets the springs work with what the car does in this picture. In a bend the force to the side comes from the turning itself.
     * Keywords: spring, lean, roll, pitch, body, force, bend
     */
    fun follow(state: CarState, seconds: Float) {
        if (seconds <= 0f) return
        val nextForward = state.forward.toFloat()
        val nextAside = state.aside.toFloat()
        val along = (nextForward - (forward ?: nextForward)) / seconds
        val toSide = (nextAside - aside) / seconds + if (state.isSliding) 0f else (state.forward * state.turnSpeed).toFloat()
        leaning.follow(atan((state.forward * state.turnSpeed / GRAVITY).toFloat()).coerceIn(-LEANS_AT_MOST, LEANS_AT_MOST), seconds)
        forward = nextForward
        aside = nextAside
        pitchSpring.follow(along.coerceIn(-MOST_FORCE, MOST_FORCE) * PITCH_PER_FORCE * lean, seconds)
        rollSpring.follow(toSide.coerceIn(-MOST_FORCE, MOST_FORCE) * ROLL_PER_FORCE * lean, seconds)
    }

    /** Hit from one side: 1 throws the car to the right. */
    fun kick(side: Float, strength: Float) = rollSpring.push(side * KICK * strength)

    fun dive(strength: Float) = pitchSpring.push(-KICK * strength)
}
