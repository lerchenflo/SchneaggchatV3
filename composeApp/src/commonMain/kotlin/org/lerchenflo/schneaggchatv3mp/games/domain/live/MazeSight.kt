package org.lerchenflo.schneaggchatv3mp.games.domain.live

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

private const val RAYS = 240
private const val RAY_STEP = 0.1f

/** The front of a wall can be seen, one tile deep. */
private const val WALL_SEEN_DEPTH = 1f

/** Half as wide as somebody is: seen as soon as one side looks out from behind the corner. */
private const val HALF_BODY = 0.35f

/** A place on the map in tiles, (0, 0) is the top left corner. */
data class MazePoint(val x: Float, val y: Float)

/** From tiles counted from their middle to tiles counted from their corner. */
fun MazePosition.toPoint() = MazePoint(x + 0.5f, y + 0.5f)

fun MazePoint.toPosition() = MazePosition(x - 0.5f, y - 0.5f)

/** The outline of what can be seen from [from] up to [reach] tiles away, with nothing behind the walls. */
fun Maze.sightFrom(from: MazePoint, reach: Float): List<MazePoint> = List(RAYS) { index ->
    val angle = 2 * PI * index / RAYS
    val length = rayLength(from, directionX = cos(angle).toFloat(), directionY = sin(angle).toFloat(), reach = reach)
    MazePoint(from.x + cos(angle).toFloat() * length, from.y + sin(angle).toFloat() * length)
}

/** Whether somebody at [to] is not hidden behind a wall. */
fun Maze.canSee(from: MazePoint, to: MazePoint): Boolean {
    val distance = hypot(to.x - from.x, to.y - from.y)
    if (distance == 0f) return true
    val sideX = -(to.y - from.y) / distance * HALF_BODY
    val sideY = (to.x - from.x) / distance * HALF_BODY
    return listOf(-1, 0, 1).any { side -> isFreeBetween(from, MazePoint(to.x + side * sideX, to.y + side * sideY)) }
}

/** From the middle of one tile to the middle of another. */
fun Maze.canSee(tile: Int, other: Int): Boolean = canSee(middleOf(tile), middleOf(other))

private fun Maze.middleOf(tile: Int) = MazePoint(tile % columns + 0.5f, tile / columns + 0.5f)

private fun Maze.isFreeBetween(from: MazePoint, to: MazePoint): Boolean {
    val steps = (hypot(to.x - from.x, to.y - from.y) / RAY_STEP).toInt()
    return (1..steps).none { step ->
        val share = step / steps.toFloat()
        isWallAt(from.x + (to.x - from.x) * share, from.y + (to.y - from.y) * share)
    }
}

private fun Maze.rayLength(from: MazePoint, directionX: Float, directionY: Float, reach: Float): Float {
    var length = 0f
    var depthInWall = 0f
    while (length < reach) {
        val isInWall = isWallAt(from.x + directionX * length, from.y + directionY * length)
        if (!isInWall && depthInWall > 0f || depthInWall >= WALL_SEEN_DEPTH) return length
        if (isInWall) depthInWall += RAY_STEP
        length += RAY_STEP
    }
    return reach
}

private fun Maze.isWallAt(x: Float, y: Float): Boolean = isWall(column = floor(x).toInt(), row = floor(y).toInt())
