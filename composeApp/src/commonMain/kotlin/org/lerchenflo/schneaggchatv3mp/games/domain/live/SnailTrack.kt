package org.lerchenflo.schneaggchatv3mp.games.domain.live

import kotlin.math.abs
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection.DOWN
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection.LEFT
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection.RIGHT
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection.UP

/** The others are shown this much later than they are: their places reach the device a bit late, here still in time. */
const val OTHERS_LATE_MILLIS = 150L

/** So often the places of everybody who moves are exchanged with the server. */
const val PLACES_MILLIS = 50L

/** Enough for [OTHERS_LATE_MILLIS] and a connection that hangs for a moment. */
private const val PLACES_KEPT = 12

/** Nobody walks that far from one place to the next one: a tunnel, or back at the start. */
private const val JUMP_DISTANCE = 1f

private const val STANDING_DISTANCE = 0.005f

/** Where somebody was at [at], by the server's clock. */
data class TimedPlace(val at: Long, val place: MazePosition)

/** The latest places the server told about somebody, the oldest first. Whoever stands still gets no new ones. */
data class SnailTrack(private val places: List<TimedPlace>) {
    constructor(place: MazePosition) : this(listOf(TimedPlace(at = 0, place = place)))

    val newest: MazePosition get() = places.last().place

    fun with(at: Long, x: Float, y: Float) = SnailTrack((places + TimedPlace(at, newest.movedTo(x, y))).takeLast(PLACES_KEPT))

    fun at(time: Long): MazePosition {
        val next = places.firstOrNull { it.at > time } ?: return newest
        val before = places.lastOrNull { it.at <= time } ?: return next.place
        // After a pause it only started just before the new place
        val leftAt = maxOf(before.at, next.at - PLACES_MILLIS)
        if (time <= leftAt || before.place.isJumpTo(next.place)) return before.place
        val done = (time - leftAt).toFloat() / (next.at - leftAt)
        return next.place.copy(x = between(before.place.x, next.place.x, done), y = between(before.place.y, next.place.y, done))
    }
}

/** Looks where it goes; standing still or after a jump as before. */
fun MazePosition.movedTo(x: Float, y: Float): MazePosition {
    val next = copy(x = x, y = y)
    val byColumns = x - this.x
    val byRows = y - this.y
    if (isJumpTo(next) || abs(byColumns) < STANDING_DISTANCE && abs(byRows) < STANDING_DISTANCE) return next
    val heading = when {
        abs(byColumns) >= abs(byRows) -> if (byColumns > 0) RIGHT else LEFT
        else -> if (byRows > 0) DOWN else UP
    }
    return next.copy(heading = heading, isFacingLeft = if (abs(byColumns) < STANDING_DISTANCE) isFacingLeft else byColumns < 0)
}

private fun MazePosition.isJumpTo(other: MazePosition): Boolean = abs(other.x - x) > JUMP_DISTANCE || abs(other.y - y) > JUMP_DISTANCE

private fun between(from: Float, to: Float, share: Float): Float = from + (to - from) * share
