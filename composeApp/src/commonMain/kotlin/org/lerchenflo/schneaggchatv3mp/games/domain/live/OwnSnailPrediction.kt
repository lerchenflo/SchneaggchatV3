package org.lerchenflo.schneaggchatv3mp.games.domain.live

import kotlin.math.IEEErem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

/** The server never moves a snail further in one step, so a hanging frame must not either. */
private const val MAX_STEP_MILLIS = 100.0

/** How much of the way back to the server's path is made up with each of its ticks: soft enough not to be seen. */
private const val CORRECTION_SHARE = 0.25

/** Further off than this (respawn, lost connection) the snail jumps to where the server has it. */
private const val MAX_ERROR_TILES = 2.5

/** Closer than this the two agree: small differences are not worth a pull that can be felt. */
private const val MIN_ERROR_TILES = 0.3

/** Longer than any playable delay between this device and the server. */
private const val PATH_MILLIS = 1_000.0

/** Where a snail is and where it looks, in tile units and radians. */
data class IoPose(val x: Double, val y: Double, val angle: Double)

/** A tile of the board, also one beside it. */
data class IoTilePlace(val column: Int, val row: Int)

val IoSnail.pose: IoPose get() = IoPose(x, y, angle)

/**
 * Moves the own snail at once instead of a round trip later, with the server's rules of movement
 * (its `Movement.step`). The server stays right: when the two differ
 * by more than a little, each tick pulls the snail back to its path.
 */
class OwnSnailPrediction(private val map: IoMap, private val tuning: IoTuning) {

    /** Null while the own snail is not alive. */
    var pose: IoPose? = null
        private set

    /** The blocking tile that was in the way of the last step, null when there was none. */
    var hitTile: IoTilePlace? = null
        private set

    private var isBoosted = false

    /** The last [PATH_MILLIS] of driving, oldest first. The server's snail is somewhere on it. */
    private val path = ArrayDeque<PathPoint>()

    private class PathPoint(var pose: IoPose, val millis: Double)

    /**
     * One frame toward [targetAngle]; null keeps the heading.
     * Keywords: move, steer, predict, snail, frame, step
     */
    fun advance(targetAngle: Double?, frameMillis: Double) {
        val current = pose ?: return
        // Android's frame times can go back by a nanosecond
        val millis = frameMillis.coerceIn(0.0, MAX_STEP_MILLIS)
        val moved = step(current, targetAngle ?: current.angle, millis)
        pose = moved
        path.addLast(PathPoint(moved, millis))
        var length = path.sumOf { it.millis }
        while (path.size > 1 && length > PATH_MILLIS) length -= path.removeFirst().millis
    }

    /** The server's newest word on the own snail; null when it's dead. */
    fun correct(serverSnail: IoSnail?) {
        val current = pose
        if (serverSnail == null) {
            restartAt(null)
            return
        }
        isBoosted = serverSnail.isBoosted
        // The server is a little behind, so it is compared with where the snail was and not where it is
        val passed = path.minByOrNull { it.pose.distanceTo(serverSnail) }?.pose
        if (current == null || passed == null || passed.distanceTo(serverSnail) > MAX_ERROR_TILES) {
            restartAt(serverSnail.pose)
            return
        }
        if (passed.distanceTo(serverSnail) < MIN_ERROR_TILES) return
        val shiftX = (serverSnail.x - passed.x) * CORRECTION_SHARE
        val shiftY = (serverSnail.y - passed.y) * CORRECTION_SHARE
        val corrected = current.shiftedBy(shiftX, shiftY)
        if (map.tileAt(corrected.x, corrected.y).blocks) return
        pose = corrected
        // The path moves along, else the next ticks would correct the same error again
        path.forEach { it.pose = it.pose.shiftedBy(shiftX, shiftY) }
    }

    private fun restartAt(newPose: IoPose?) {
        pose = newPose
        hitTile = null
        path.clear()
        if (newPose != null) path.addLast(PathPoint(newPose, 0.0))
    }

    /** In front of a blocking tile the snail slides along it, in a corner it only turns. */
    private fun step(from: IoPose, targetAngle: Double, millis: Double): IoPose {
        val seconds = millis / 1000
        val maxTurn = tuning.turnRate * seconds
        val angle = (from.angle + angleBetween(from.angle, targetAngle).coerceIn(-maxTurn, maxTurn)).IEEErem(2 * PI)
        val distance = speedAt(from) * seconds
        val moved = IoPose(from.x + cos(angle) * distance, from.y + sin(angle) * distance, angle)
        val slides = listOf(moved.copy(y = from.y), moved.copy(x = from.x))
        val longerFirst = if (abs(moved.x - from.x) >= abs(moved.y - from.y)) slides else slides.reversed()
        hitTile = blockingTile(from, moved)
        if (hitTile == null) return moved
        return longerFirst.firstOrNull { blockingTile(from, it) == null } ?: from.copy(angle = angle)
    }

    private fun speedAt(pose: IoPose): Double {
        val hill = if (map.tileAt(pose.x, pose.y) == IoTile.HILL) tuning.hillFactor else 1.0
        return tuning.speed * hill * (if (isBoosted) tuning.boostFactor else 1.0)
    }

    /** Over a corner the tile beside it counts too, like on the server. */
    private fun blockingTile(from: IoPose, to: IoPose): IoTilePlace? {
        val fromColumn = floor(from.x)
        val fromRow = floor(from.y)
        val toColumn = floor(to.x)
        val toRow = floor(to.y)
        if (map.tileAt(to.x, to.y).blocks) return IoTilePlace(toColumn.toInt(), toRow.toInt())
        if (fromColumn == toColumn || fromRow == toRow) return null
        val shareToColumn = abs((maxOf(fromColumn, toColumn) - from.x) / (to.x - from.x))
        val shareToRow = abs((maxOf(fromRow, toRow) - from.y) / (to.y - from.y))
        val (column, row) = if (shareToColumn < shareToRow) toColumn to fromRow else fromColumn to toRow
        return IoTilePlace(column.toInt(), row.toInt()).takeIf { map.tileAt(column, row).blocks }
    }
}

/** Signed turn from one heading to another, the short way round. */
fun angleBetween(from: Double, to: Double): Double = (to - from).IEEErem(2 * PI)

private fun IoPose.shiftedBy(shiftX: Double, shiftY: Double) = copy(x = x + shiftX, y = y + shiftY)

private fun IoPose.distanceTo(snail: IoSnail): Double = hypot(x - snail.x, y - snail.y)
