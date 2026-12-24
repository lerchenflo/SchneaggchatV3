package org.lerchenflo.schneaggchatv3mp.games.domain.live

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round

/** Whoever turns this little after a crossing still gets the turn. */
private const val LATE_TURN_REACH = 0.35f

private const val ON_CROSSING = 0.0001f

/**
 * Walks [distance] tiles along the middle lines of the corridors. [wanted] is taken as soon as there is a way,
 * until then it goes straight on. Only ghosts get through the door of their house.
 */
fun Maze.walkCorridor(from: MazePosition, wanted: MazeDirection, distance: Float, isGhost: Boolean): MazePosition {
    var place = from
    var left = distance
    while (left > 0f) {
        val direction = nextDirection(place, wanted, isGhost) ?: return place.copy(heading = wanted)
        val step = minOf(left, place.distanceToNextCrossing(direction))
        place = place.movedBy(step, direction).throughTunnel(columns)
        left -= step
    }
    return place
}

/** Null in front of a wall. */
private fun Maze.nextDirection(place: MazePosition, wanted: MazeDirection, isGhost: Boolean): MazeDirection? {
    val column = round(place.x).toInt()
    val row = round(place.y).toInt()
    val offX = place.x - column
    val offY = place.y - row
    fun isOpen(direction: MazeDirection) = isWayOpen(column + direction.columns, row + direction.rows, isGhost)
    if (abs(offX) < ON_CROSSING && abs(offY) < ON_CROSSING) return wanted.takeIf(::isOpen) ?: place.heading?.takeIf(::isOpen)
    val isInRow = abs(offX) >= ON_CROSSING
    val heading = place.heading?.takeIf { it.isInRow == isInRow } ?: toMiddle(offX, offY)
    val passedBy = offX * heading.columns + offY * heading.rows
    return when {
        wanted.isInRow == isInRow -> wanted
        isOpen(wanted) && passedBy in 0f..LATE_TURN_REACH -> heading.opposite
        else -> heading
    }
}

private fun toMiddle(offX: Float, offY: Float): MazeDirection = when {
    offX >= ON_CROSSING -> MazeDirection.LEFT
    offX <= -ON_CROSSING -> MazeDirection.RIGHT
    offY > 0 -> MazeDirection.UP
    else -> MazeDirection.DOWN
}

private fun MazePosition.distanceToNextCrossing(direction: MazeDirection): Float {
    val along = x * direction.columns + y * direction.rows
    return floor(along + ON_CROSSING) + 1f - along
}

private fun MazePosition.movedBy(step: Float, direction: MazeDirection): MazePosition =
    copy(x = (x + direction.columns * step).snapped(), y = (y + direction.rows * step).snapped(), heading = direction)

/** Without it, rounding errors would let a crossing slip by. */
private fun Float.snapped(): Float = round(this).takeIf { abs(it - this) < ON_CROSSING } ?: this

/** Out on one side and in on the other, in the middle between the two tiles. */
private fun MazePosition.throughTunnel(columns: Int): MazePosition = when {
    x < -0.5f -> copy(x = x + columns)
    x >= columns - 0.5f -> copy(x = x - columns)
    else -> this
}

private fun Maze.isWayOpen(column: Int, row: Int, isGhost: Boolean): Boolean {
    val columnInside = column.mod(columns)
    return !isWall(columnInside, row) && (isGhost || !isDoor(columnInside, row))
}

private val MazeDirection.columns: Int
    get() = when (this) {
        MazeDirection.LEFT -> -1
        MazeDirection.RIGHT -> 1
        MazeDirection.UP, MazeDirection.DOWN -> 0
    }

private val MazeDirection.rows: Int
    get() = when (this) {
        MazeDirection.UP -> -1
        MazeDirection.DOWN -> 1
        MazeDirection.LEFT, MazeDirection.RIGHT -> 0
    }

private val MazeDirection.isInRow: Boolean get() = rows == 0

private val MazeDirection.opposite: MazeDirection
    get() = when (this) {
        MazeDirection.UP -> MazeDirection.DOWN
        MazeDirection.DOWN -> MazeDirection.UP
        MazeDirection.LEFT -> MazeDirection.RIGHT
        MazeDirection.RIGHT -> MazeDirection.LEFT
    }
