package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IO_NO_OWNER
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IO_NO_REGION
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoLand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMap
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoTile
import kotlin.math.abs

/** Shorter lines would shrink to a dot when they are smoothed. */
private const val MIN_SMOOTHED_POINTS = 8

/** Three points in a row bend less than this: a straight line. */
private const val STRAIGHT_LIMIT = 0.001f

/** The round line around a group of tiles that touch each other, with its holes, in tile units. It stays within half a tile of the real border. */
internal class IoOutline(val path: Path, val bounds: Rect)

/** What of the board never changes in a round. */
internal class IoGroundOutlines(map: IoMap) {
    /** Everything but the [IoTile.VOID] around it. */
    val island: List<IoOutline> = outlinesOf(map.size) { map.tiles[it] != IoTile.VOID }

    val regions: List<IoOutline> = map.regionIds.distinct().filter { it != IO_NO_REGION }
        .flatMap { region -> outlinesOf(map.size) { map.regionIds[it] == region } }

    private val byTile: Map<IoTile, List<IoOutline>> = listOf(IoTile.WATER, IoTile.MOUNTAIN, IoTile.FOREST, IoTile.HILL)
        .associateWith { tile -> outlinesOf(map.size) { map.tiles[it] == tile } }

    fun of(tile: IoTile): List<IoOutline> = byTile[tile].orEmpty()
}

/** Everyone's land. Only the owners whose land has changed since the last time are traced again. */
internal class IoLandOutlines(private val boardSize: Int) {
    private var land = IoLand.empty(boardSize * boardSize)
    private var byOwner: Map<Int, List<IoOutline>> = emptyMap()

    /** By owner slot. */
    fun of(newLand: IoLand): Map<Int, List<IoOutline>> {
        val changedOwners = mutableSetOf<Int>()
        for (index in 0 until newLand.size) {
            if (newLand[index] == land[index]) continue
            changedOwners += newLand[index]
            changedOwners += land[index]
        }
        land = newLand
        byOwner = byOwner + (changedOwners - IO_NO_OWNER).associateWith { owner -> outlinesOf(boardSize) { newLand[it] == owner } }
        return byOwner
    }
}

/** One outline for every group of touching tiles that are [isInside]. */
private fun outlinesOf(boardSize: Int, isInside: (index: Int) -> Boolean): List<IoOutline> {
    val groups = IntArray(boardSize * boardSize)
    val outlines = mutableListOf<IoOutline>()
    for (start in groups.indices) {
        if (groups[start] != 0 || !isInside(start)) continue
        val group = outlines.size + 1
        val tiles = markGroup(groups, group, start, boardSize, isInside)
        outlines += outlineOf(tiles) { x, y -> x in 0 until boardSize && y in 0 until boardSize && groups[y * boardSize + x] == group }
    }
    return outlines
}

/** Writes [group] on all tiles that are connected to [start], and returns them. */
private fun markGroup(groups: IntArray, group: Int, start: Int, boardSize: Int, isInside: (index: Int) -> Boolean): List<TilePosition> {
    val tiles = mutableListOf(TilePosition(start % boardSize, start / boardSize))
    groups[start] = group
    var next = 0
    while (next < tiles.size) {
        val tile = tiles[next++]
        TileSide.entries.map(tile::neighbor).forEach { neighbor ->
            if (neighbor.x !in 0 until boardSize || neighbor.y !in 0 until boardSize) return@forEach
            val index = neighbor.y * boardSize + neighbor.x
            if (groups[index] != 0 || !isInside(index)) return@forEach
            groups[index] = group
            tiles += neighbor
        }
    }
    return tiles
}

private data class TilePosition(val x: Int, val y: Int) {
    fun neighbor(side: TileSide) = TilePosition(x + side.outX, y + side.outY)

    fun middleOf(side: TileSide) = Offset(x + 0.5f + side.outX / 2f, y + 0.5f + side.outY / 2f)
}

/** The sides of a tile, clockwise. [outX] and [outY] point away from the tile. */
private enum class TileSide(val outX: Int, val outY: Int) {
    TOP(0, -1), RIGHT(1, 0), BOTTOM(0, 1), LEFT(-1, 0);

    /** Going around a group clockwise, the way along this side points to where the next one looks. */
    val next: TileSide get() = entries[(ordinal + 1) % entries.size]
    val previous: TileSide get() = entries[(ordinal + entries.size - 1) % entries.size]
}

private fun outlineOf(tiles: List<TilePosition>, isInGroup: (x: Int, y: Int) -> Boolean): IoOutline {
    val path = Path()
    // Every line around a group, also around a hole in it, has an upper side somewhere
    val openTops = tiles.filterTo(mutableSetOf()) { !isInGroup(it.x, it.y - 1) }
    while (openTops.isNotEmpty()) {
        path.addClosedCurve(sideMiddles(openTops.first(), isInGroup, onTop = { openTops -= it }).smoothed(isClosed = true))
    }
    return IoOutline(path, path.getBounds())
}

/** Once around the group from the upper side of [start]: the middle of every side on the way. Between them stairs become a straight slope. */
private fun sideMiddles(start: TilePosition, isInGroup: (x: Int, y: Int) -> Boolean, onTop: (TilePosition) -> Unit): List<Offset> {
    val middles = mutableListOf<Offset>()
    var tile = start
    var side = TileSide.TOP
    do {
        middles += tile.middleOf(side)
        if (side == TileSide.TOP) onTop(tile)
        val ahead = tile.neighbor(side.next)
        val aheadOutside = ahead.neighbor(side)
        when {
            !isInGroup(ahead.x, ahead.y) -> side = side.next
            !isInGroup(aheadOutside.x, aheadOutside.y) -> tile = ahead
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
    if (size < MIN_SMOOTHED_POINTS) return this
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

/** From the first of the [points] up to the middle between the last two, so the line can go on in a curve around the last one. */
internal fun Path.addOpenCurve(points: List<Offset>) {
    moveTo(points.first().x, points.first().y)
    for (index in 1 until points.lastIndex) curveAround(points[index - 1], points[index], points[index + 1])
    if (points.size > 1) lineTo(middle(points[points.lastIndex - 1], points.last()))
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
