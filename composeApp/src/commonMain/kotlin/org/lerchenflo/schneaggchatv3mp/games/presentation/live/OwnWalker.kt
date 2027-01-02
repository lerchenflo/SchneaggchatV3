package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazePosition
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OwnWalk
import org.lerchenflo.schneaggchatv3mp.games.domain.live.PLACES_MILLIS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SnailMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SnailPut
import org.lerchenflo.schneaggchatv3mp.games.domain.live.Walking

/** The clock of the drawing runs a little behind the server's, it must still find the way it is on. */
private const val DRAWN_LATE_MILLIS = 100L

/** The server puts back who hangs for longer, and closes the connection when too many moves come at once. */
private const val LONGEST_CATCH_UP_MILLIS = 1000L

/**
 * Moves the own snail without waiting for the server and tells it where the snail is. Only for the main thread.
 * [walkingAt] null: nobody may walk now, which also ends the walk.
 */
class OwnWalker<D : Any>(
    private val scope: CoroutineScope,
    private val serverNow: () -> Long,
    private val walkingAt: (now: Long) -> Walking<D>?,
    private val send: suspend (SnailMove) -> Unit,
) {
    private val _walk = MutableStateFlow<OwnWalk<D>?>(null)

    /** Null for who watches. */
    val walk = _walk.asStateFlow()

    private var direction: D? = null
    private var reporting: Job? = null
    private var reportedUntil = 0L
    private var lastReport: SnailMove? = null

    /** The server decides where the snail is, from there it goes on in the same direction. */
    fun onPut(put: SnailPut?) {
        val before = _walk.value
        if (put == before?.put) return
        _walk.value = put?.let {
            val place = (before?.place ?: MazePosition(it.x, it.y)).copy(x = it.x, y = it.y)
            OwnWalk(put = it, place = place, since = it.at, direction = direction)
        }
        reportedUntil = put?.at ?: 0
        lastReport = put?.let { SnailMove(it.x, it.y, it.number) }
    }

    /** Null: stands still. */
    fun steer(newDirection: D?) {
        if (newDirection == direction) return
        val now = serverNow()
        val walking = walkingAt(now) ?: return stop()
        if (direction == null) reportedUntil = now
        direction = newDirection
        _walk.value = _walk.value?.turnedTo(newDirection, now, walking)
        if (newDirection == null) {
            standWhereReported()
        } else if (reporting?.isActive != true) {
            reporting = scope.launch {
                while (direction != null) {
                    delay(PLACES_MILLIS)
                    walkOn()
                }
            }
        }
    }

    /**
     * Stands exactly where the server is told: between two tiles the rounding decides on which one the snail is, and
     * a task the app starts would not count for the server.
     * Keywords: stop, stand, report, place, tile, rounding, server
     */
    private fun standWhereReported() {
        val walk = _walk.value ?: return
        val place = walk.place.copy(x = walk.place.x.inHundredths(), y = walk.place.y.inHundredths())
        _walk.value = walk.copy(place = place)
        report(place, walk.put)
    }

    private fun walkOn() {
        val now = serverNow()
        val walking = walkingAt(now) ?: return stop()
        val walk = _walk.value ?: return
        // After a pause of the app all places in between, so the server sees the corners
        reportedUntil = maxOf(reportedUntil, now - LONGEST_CATCH_UP_MILLIS)
        while (reportedUntil + PLACES_MILLIS <= now) {
            reportedUntil += PLACES_MILLIS
            report(walk.at(reportedUntil, walking), walk.put)
        }
        _walk.value = walk.continuedAt(now - DRAWN_LATE_MILLIS, walking)
    }

    private fun stop() {
        direction = null
        _walk.value = _walk.value?.copy(direction = null)
    }

    private fun report(place: MazePosition, put: SnailPut) {
        val move = SnailMove(place.x.inHundredths(), place.y.inHundredths(), put.number)
        if (move == lastReport) return
        lastReport = move
        scope.launch { send(move) }
    }
}

private fun Float.inHundredths(): Float = (this * 100).roundToInt() / 100f
