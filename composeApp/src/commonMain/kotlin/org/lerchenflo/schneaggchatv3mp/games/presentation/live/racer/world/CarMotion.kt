package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.Spring

private const val PITCH_PER_FORCE = 0.0042f
private const val ROLL_PER_FORCE = 0.0036f
private const val MOST_FORCE = 30f
private const val KICK = 0.9f

/** How the body of a car leans on its springs: back with the gas, forward with the brake, outwards in a turn. */
internal class CarMotion {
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
        pitchSpring.follow(along.coerceIn(-MOST_FORCE, MOST_FORCE) * PITCH_PER_FORCE, seconds)
        rollSpring.follow(aside.coerceIn(-MOST_FORCE, MOST_FORCE) * ROLL_PER_FORCE, seconds)
    }

    /** Hit from one side: 1 throws the car to the right. */
    fun kick(side: Int, strength: Float) = rollSpring.push(side * KICK * strength)

    fun dive(strength: Float) = pitchSpring.push(-KICK * strength)
}
