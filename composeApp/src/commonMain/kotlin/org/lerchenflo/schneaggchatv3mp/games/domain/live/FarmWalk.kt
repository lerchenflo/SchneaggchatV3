package org.lerchenflo.schneaggchatv3mp.games.domain.live

import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

/** As wide as a snail is against walls, less than half a tile, so it fits through every door. */
private const val BODY_RADIUS = 0.35f

/** Shorter than the body, so no step can jump over the corner of a wall. */
private const val LONGEST_STEP = 0.1f

/** Walks [distance] tiles at any [angle]; along a wall and around its corners the snail slides on. */
fun Maze.walkFreely(from: MazePosition, angle: Double, distance: Float): MazePosition {
    val end = walkFreely(from.toPoint(), angle, distance).toPosition()
    return from.movedTo(end.x, end.y)
}

private fun Maze.walkFreely(from: MazePoint, angle: Double, distance: Float): MazePoint {
    val directionX = cos(angle).toFloat()
    val directionY = sin(angle).toFloat()
    var place = from
    var left = distance
    while (left > 0f) {
        val step = minOf(left, LONGEST_STEP)
        place = pushedOutOfWalls(MazePoint(place.x + directionX * step, place.y + directionY * step))
        left -= step
    }
    return place
}

private fun Maze.pushedOutOfWalls(place: MazePoint): MazePoint {
    val column = floor(place.x).toInt()
    val row = floor(place.y).toInt()
    // The tiles beside it first: pushed off a straight wall, the corners in that wall are out of the way too
    return NEIGHBOURS.fold(place) { pushed, (byColumns, byRows) ->
        if (isWall(column + byColumns, row + byRows)) pushed.pushedOutOf(column + byColumns, row + byRows) else pushed
    }
}

private fun MazePoint.pushedOutOf(column: Int, row: Int): MazePoint {
    val nearestX = x.coerceIn(column.toFloat(), column + 1f)
    val nearestY = y.coerceIn(row.toFloat(), row + 1f)
    val distance = hypot(x - nearestX, y - nearestY)
    if (distance >= BODY_RADIUS || distance == 0f) return this
    val push = BODY_RADIUS / distance
    return MazePoint(nearestX + (x - nearestX) * push, nearestY + (y - nearestY) * push)
}

private val NEIGHBOURS = listOf(0 to -1, 0 to 1, -1 to 0, 1 to 0, -1 to -1, 1 to -1, -1 to 1, 1 to 1)
