package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.HitKind
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Spring
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.mix
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sign
import kotlin.random.Random

private const val FULL_TURN = 2 * PI.toFloat()

/** In radians per second. */
private const val WEAKEST_SWING = 0.5f
private const val STRONGEST_SWING = 8f

/** From this strength on some cars go around twice. */
private const val TWICE_FROM = 0.85f
private const val ROUND_SECONDS = 0.85f
private const val SLIDES_FROM = 0.12f
private const val THROWN_BACK = 9f

/** How a car that was hit turns: a light hit shakes it, a middle one throws it sideways, a hard one all the way around. */
internal class Skid {
    private val swing = Spring(swings = 1f, damping = 0.3f)
    private val backwards = Spring(swings = 0.4f, damping = 0.8f)
    private var goal = 0f
    private var passed = 0f
    private var lasts = 1f

    /** In meters: it is thrown away from what it hit, else it would turn right through it. */
    val back: Float get() = backwards.value
    val angle: Float get() = swing.value + roundAngle()

    /** Then the tires smoke. */
    val isSliding: Boolean get() = passed < lasts && goal != 0f || abs(swing.value) > SLIDES_FROM

    fun start(crash: Crash) {
        val side = sideOf(crash.turns)
        swing.push(side * mix(WEAKEST_SWING, STRONGEST_SWING, crash.strength) * between(0.7f, 1.1f))
        backwards.push(THROWN_BACK * crash.strength)
        if (!crash.isHard) return
        val rounds = if (crash.strength > TWICE_FROM && Random.nextBoolean()) 2 else 1
        goal = side * rounds * FULL_TURN
        passed = 0f
        lasts = ROUND_SECONDS * rounds * between(0.9f, 1.15f)
    }

    fun follow(seconds: Float) {
        swing.follow(0f, seconds)
        backwards.follow(0f, seconds)
        passed = minOf(passed + seconds, lasts)
    }

    /** First fast and then slower. */
    private fun roundAngle(): Float = (passed / lasts).let { goal * it * (2 - it) }
}

private const val SHOVED_AHEAD = 9f
private const val SHOVED_BACK = 26f
private const val SHOVED_TURN = 7f
private const val SHOVED_DIVE = 1.6f

/** What a vehicle does that was hit. It is only seen: by the rules it drives on evenly, so it comes back to its place. */
internal class Shove(private val weight: Float) {
    private val alongSpring = Spring(swings = 0.35f, damping = 0.75f)
    private val turnSpring = Spring(swings = 0.7f, damping = 0.32f)
    private val pitchSpring = Spring(swings = 1.7f, damping = 0.35f)

    /** In meters in the direction the drivers go. */
    val along: Float get() = alongSpring.value
    val turn: Float get() = turnSpring.value
    val pitch: Float get() = pitchSpring.value

    fun start(crash: Crash) {
        val force = crash.strength / weight
        alongSpring.push(force * if (crash.kind == HitKind.HEAD_ON) SHOVED_BACK else SHOVED_AHEAD)
        turnSpring.push(sideOf(crash.turns) * force * SHOVED_TURN * mix(0.35f, 1f, abs(crash.turns)))
        pitchSpring.push(-force * SHOVED_DIVE)
    }

    fun follow(seconds: Float) {
        alongSpring.follow(0f, seconds)
        turnSpring.follow(0f, seconds)
        pitchSpring.follow(0f, seconds)
    }
}

private const val SLOWEST = 0.22f
private const val SLOW_SECONDS = 0.28f
private const val FASTER_SECONDS = 0.5f

/** After a hard hit the cars turn and the parts fly in slow motion for a moment. Only the picture, the race never waits. */
internal class SlowMotion {
    private var passed = SLOW_SECONDS + FASTER_SECONDS

    fun begin() {
        passed = 0f
    }

    fun slowed(seconds: Float): Float {
        passed += seconds
        return seconds * mix(SLOWEST, 1f, shareBetween(passed, SLOW_SECONDS, SLOW_SECONDS + FASTER_SECONDS))
    }
}

/** Hit exactly in the middle it is left to luck. */
internal fun sideOf(turns: Float): Float = if (turns != 0f) sign(turns) else if (Random.nextBoolean()) 1f else -1f

internal fun between(from: Float, to: Float): Float = from + Random.nextFloat() * (to - from)
