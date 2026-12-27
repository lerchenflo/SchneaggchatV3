package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import kotlin.math.abs
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IO_NO_OWNER
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoLand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMap
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoSlot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoTile

/** A shorter line around a few tiles would shrink to a dot when it is smoothed. */
private const val MIN_SMOOTHED_POINTS = 8

/** Three points in a row bend less than this: a straight line. */
private const val STRAIGHT_LIMIT = 0.001f

/** How far land goes on below its neighbor, in tiles: further than a corner is rounded. */
private const val LAND_OVERLAP = 3

/** The round lines around tiles, with the holes in them, in tile units. They stay within half a tile of the real border. */
internal class IoOutline(val path: Path, val bounds: Rect)

/** What of the board never changes in a round. */
internal class IoGroundOutlines(map: IoMap) {
    /** Everything but the [IoTile.VOID] around it. */
    val island = outlineOf(map.size, BooleanArray(map.tiles.size) { map.tiles[it] != IoTile.VOID })
    val water = outlineOf(map, IoTile.WATER)
    val mountains = outlineOf(map, IoTile.MOUNTAIN)
    val peaks = peaksOf(map)
    val lakes = lakesOf(map)
    val forests = outlineOf(map, IoTile.FOREST)
    val hills = outlineOf(map, IoTile.HILL)

    private fun outlineOf(map: IoMap, tile: IoTile) = outlineOf(map.size, BooleanArray(map.tiles.size) { map.tiles[it] == tile })
}

/** The land of every team. Only teams with land near a change are traced again. Runs between two frames, so it makes no lists of tiles. */
internal class IoLandOutlines(private val boardSize: Int, slots: List<IoSlot>) {
    private val teamBySlot = slots.associate { it.slot to it.team }
    private val teamCount = (teamBySlot.values.maxOrNull() ?: -1) + 1
    private var teams = IntArray(boardSize * boardSize) { IO_NO_OWNER }
    private var byTeam: Map<Int, IoOutline> = emptyMap()

    /** By team, in the order they have to be drawn, see [outlineOf]. */
    fun of(land: IoLand): Map<Int, IoOutline> {
        val before = teams
        teams = IntArray(before.size) { if (it < land.size) teamBySlot[land[it]] ?: IO_NO_OWNER else IO_NO_OWNER }
        val isTeamChanged = BooleanArray(teamCount)
        for (index in teams.indices) {
            if (teams[index] == before[index]) continue
            if (before[index] != IO_NO_OWNER) isTeamChanged[before[index]] = true
            markTeamsAround(index, isTeamChanged)
        }
        val changedTeams = isTeamChanged.indices.filter { isTeamChanged[it] }
        byTeam = (byTeam + changedTeams.associateWith(::outlineOf)).entries.sortedBy { it.key }.associate { it.toPair() }
        return byTeam
    }

    /** Every line is rounded, so between two lands the ground would show at their corners: a team's land goes on a little below the teams drawn after it. */
    private fun outlineOf(team: Int): IoOutline {
        val isCovered = BooleanArray(teams.size) { teams[it] == team }
        repeat(LAND_OVERLAP) {
            val edge = mutableListOf<Int>()
            for (index in teams.indices) {
                if (teams[index] > team && !isCovered[index] && isBeside(index, isCovered)) edge += index
            }
            edge.forEach { isCovered[it] = true }
        }
        return outlineOf(boardSize, isCovered)
    }

    private fun isBeside(index: Int, tiles: BooleanArray): Boolean =
        index % boardSize > 0 && tiles[index - 1] ||
            index % boardSize < boardSize - 1 && tiles[index + 1] ||
            index >= boardSize && tiles[index - boardSize] ||
            index < boardSize * (boardSize - 1) && tiles[index + boardSize]

    /** Whose outline can change with this tile. */
    private fun markTeamsAround(index: Int, isMarked: BooleanArray) {
        val x = index % boardSize
        val y = index / boardSize
        for (row in (y - LAND_OVERLAP).coerceAtLeast(0)..(y + LAND_OVERLAP).coerceAtMost(boardSize - 1)) {
            for (column in (x - LAND_OVERLAP).coerceAtLeast(0)..(x + LAND_OVERLAP).coerceAtMost(boardSize - 1)) {
                val team = teams[row * boardSize + column]
                if (team != IO_NO_OWNER) isMarked[team] = true
            }
        }
    }
}

/** The tiles beside, above and below a tile. */
internal fun neighborsOf(index: Int, boardSize: Int): List<Int> = buildList {
    if (index % boardSize > 0) add(index - 1)
    if (index % boardSize < boardSize - 1) add(index + 1)
    if (index >= boardSize) add(index - boardSize)
    if (index < boardSize * (boardSize - 1)) add(index + boardSize)
}

/** [isInside]: for every tile of the board. */
internal fun outlineOf(boardSize: Int, isInside: BooleanArray): IoOutline {
    val path = Path()
    val isTopDone = BooleanArray(boardSize * boardSize)
    fun isInside(x: Int, y: Int) = x in 0 until boardSize && y in 0 until boardSize && isInside[y * boardSize + x]
    // Every line around tiles, also around a hole in them, has an upper side somewhere
    for (index in isTopDone.indices) {
        if (isTopDone[index] || !isInside[index] || index >= boardSize && isInside[index - boardSize]) continue
        val tile = TilePosition(index % boardSize, index / boardSize)
        val line = sideMiddles(tile, ::isInside, onTop = { isTopDone[it.y * boardSize + it.x] = true })
        path.addClosedCurve(line.smoothed(isClosed = true))
    }
    return IoOutline(path, path.getBounds())
}

private data class TilePosition(val x: Int, val y: Int) {
    fun neighbor(side: TileSide) = TilePosition(x + side.outX, y + side.outY)

    fun middleOf(side: TileSide) = Offset(x + 0.5f + side.outX / 2f, y + 0.5f + side.outY / 2f)
}

/** The sides of a tile, clockwise. [outX] and [outY] point away from the tile. */
private enum class TileSide(val outX: Int, val outY: Int) {
    TOP(0, -1), RIGHT(1, 0), BOTTOM(0, 1), LEFT(-1, 0);

    /** Going around tiles clockwise, the way along this side points to where the next one looks. */
    val next: TileSide get() = entries[(ordinal + 1) % entries.size]
    val previous: TileSide get() = entries[(ordinal + entries.size - 1) % entries.size]
}

/** Once around the tiles from the upper side of [start]: the middle of every side on the way. Between them stairs become a straight slope. */
private fun sideMiddles(start: TilePosition, isInside: (x: Int, y: Int) -> Boolean, onTop: (TilePosition) -> Unit): List<Offset> {
    val middles = mutableListOf<Offset>()
    var tile = start
    var side = TileSide.TOP
    do {
        middles += tile.middleOf(side)
        if (side == TileSide.TOP) onTop(tile)
        val ahead = tile.neighbor(side.next)
        val aheadOutside = ahead.neighbor(side)
        when {
            !isInside(ahead.x, ahead.y) -> side = side.next
            !isInside(aheadOutside.x, aheadOutside.y) -> tile = ahead
            else -> {
                tile = aheadOutside
                side = side.previous
            }
        }
    } while (tile != start || side != TileSide.TOP)
    return middles
}

/** Every point moves a little toward its neighbors; the two ends of an open line stay. */
internal fun List<Offset>.smoothed(isClosed: Boolean): List<Offset> {
    if (isClosed && size < MIN_SMOOTHED_POINTS) return this
    return mapIndexed { index, point ->
        if (!isClosed && (index == 0 || index == lastIndex)) return@mapIndexed point
        (this[(index + size - 1) % size] + point * 2f + this[(index + 1) % size]) / 4f
    }
}

/** From middle to middle of the [points]' connections, bent toward the points; straight parts are one line. */
private fun Path.addClosedCurve(points: List<Offset>) {
    val start = middle(points.last(), points.first())
    moveTo(start.x, start.y)
    points.forEachIndexed { index, point -> curveAround(points[(index + points.size - 1) % points.size], point, points[(index + 1) % points.size]) }
    close()
}

private fun Path.curveAround(before: Offset, point: Offset, after: Offset) {
    val arriving = point - before
    val leaving = after - point
    if (abs(arriving.x * leaving.y - arriving.y * leaving.x) < STRAIGHT_LIMIT) return
    lineTo(middle(before, point))
    val end = middle(point, after)
    quadraticTo(point.x, point.y, end.x, end.y)
}

private fun Path.lineTo(point: Offset) = lineTo(point.x, point.y)

private fun middle(one: Offset, other: Offset): Offset = (one + other) / 2f
