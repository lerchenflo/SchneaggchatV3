package org.lerchenflo.schneaggchatv3mp.games.domain.live.runner

import kotlin.math.abs
import kotlin.math.sqrt

// This file, RunnerObjects.kt and RunnerBody.kt are the same in the app and on the server (only the package
// differs), so that a phone and the server see the same run. Distances in meters, times in milliseconds
// since the start of the run.

const val LANES = 5
const val LANE_WIDTH = 2.2

const val LANE_CHANGE_MS = 170L

/** On the way out of a slime puddle. */
const val SLOW_LANE_CHANGE_MS = 340L
const val SLOW_MS = 2_000L

const val JUMP_MS = 680L
const val JUMP_HEIGHT = 2.8
const val HIGH_JUMP_MS = 950L
const val HIGH_JUMP_HEIGHT = 5.0
const val DUCK_MS = 650L

/** Whoever ducks in the air goes down this fast, in meters per second. */
const val DIVE_SPEED = 26.0

/** With the propeller: up within [FLY_RISE_MS], over everything on the track, and down again at the end. */
const val FLY_MS = 6_000L
const val FLY_RISE_MS = 700L
const val FLY_HEIGHT = 6.5

/** Nobody can choose where they come down, so nothing harms them for this long after a flight. */
const val LANDING_SAFE_MS = 1_500L

const val STUMBLE_LAG = 5.0
const val MAX_LAG = 9.0
const val STUMBLE_MS = 500L
const val CATCH_UP_MS = 4_000L

// A normal jump gets over a LOW only. From PLATFORM_HEIGHT minus EDGE_HELP on it would land on the roofs without a ramp.
const val PLATFORM_HEIGHT = 3.4
const val BLOCK_HEIGHT = 3.1
const val LOW_HEIGHT = 1.2
const val HIGH_BAR_TOP = 3.5

/** Up to this far below an edge somebody still gets onto it. */
const val EDGE_HELP = 0.4

/** The same for an obstacle. With more a normal jump would get onto a BLOCK. */
const val OBSTACLE_HELP = 0.2

const val PICKUP_REACH = 1.0
const val PICKUP_HEIGHT = 1.2
const val MAGNET_REACH = 6.0

fun laneX(lane: Int): Double = lane * LANE_WIDTH

/** From 0 to 1 with a soft start and end. */
fun smooth(share: Double): Double = share.coerceIn(0.0, 1.0).let { it * it * (3 - 2 * it) }

/**
 * How much of its height a jump has reached after this [share] of its time: up fast, a moment at the top, down fast.
 * Goes on below 0 for whoever lands deeper than they jumped off.
 */
fun jumpShare(share: Double): Double = abs(2 * share - 1).let { 1 - it * it * sqrt(it) }

/** Meters per second: at the [start], how many more in every second, and at most. An infinite [top] means faster and faster. */
interface SpeedCurve {
    val start: Double
    val gain: Double
    val top: Double
}

/** The curves of the online matches, chosen in the lobby. */
enum class RunnerSpeed(override val start: Double, override val gain: Double, override val top: Double) : SpeedCurve {
    EASY(9.0, 0.07, 20.0),
    NORMAL(11.0, 0.10, 26.0),
    HARD(13.0, 0.13, 30.0),
}

/** How far the pack has come: everybody runs here, apart from their own lag. */
class RunnerPace(private val speed: SpeedCurve) {
    private val secondsToTop = (speed.top - speed.start) / speed.gain
    private val distanceToTop = grownDistance(secondsToTop)

    fun distanceAt(millis: Long): Double {
        val seconds = millis.coerceAtLeast(0) / 1000.0
        return if (seconds <= secondsToTop) grownDistance(seconds) else distanceToTop + (seconds - secondsToTop) * speed.top
    }

    fun secondsAt(distance: Double): Double = when {
        distance <= 0 -> 0.0
        distance <= distanceToTop -> (sqrt(speed.start * speed.start + 2 * speed.gain * distance) - speed.start) / speed.gain
        else -> secondsToTop + (distance - distanceToTop) / speed.top
    }

    fun speedAt(distance: Double): Double = minOf(speed.top, speed.start + speed.gain * secondsAt(distance))

    private fun grownDistance(seconds: Double): Double = speed.start * seconds + speed.gain * seconds * seconds / 2
}
