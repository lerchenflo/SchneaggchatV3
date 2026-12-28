package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Spring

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

/** How the body of a car leans on its springs: back with the gas, forward with the brake, outwards in a turn. */
internal class CarMotion(model: Int) {
    private val lean = LEANS.getOrElse(model) { NORMAL_LEAN }
    private val pitchSpring = Spring(swings = 1.9f, damping = 0.42f)
    private val rollSpring = Spring(swings = 2.1f, damping = 0.38f)
    private var speed: Float? = null
    private var sideways = 0f

    val pitch: Float get() = pitchSpring.value
    val roll: Float get() = rollSpring.value

    fun follow(state: CarState, seconds: Float) {
        if (seconds <= 0f) return
        val nextSpeed = state.speed.toFloat()
        val nextSideways = state.sideways.toFloat()
        val along = (nextSpeed - (speed ?: nextSpeed)) / seconds
        val aside = (nextSideways - sideways) / seconds
        speed = nextSpeed
        sideways = nextSideways
        pitchSpring.follow(along.coerceIn(-MOST_FORCE, MOST_FORCE) * PITCH_PER_FORCE * lean, seconds)
        rollSpring.follow(aside.coerceIn(-MOST_FORCE, MOST_FORCE) * ROLL_PER_FORCE * lean, seconds)
    }

    /** Hit from one side: 1 throws the car to the right. */
    fun kick(side: Float, strength: Float) = rollSpring.push(side * KICK * strength)

    fun dive(strength: Float) = pitchSpring.push(-KICK * strength)
}
