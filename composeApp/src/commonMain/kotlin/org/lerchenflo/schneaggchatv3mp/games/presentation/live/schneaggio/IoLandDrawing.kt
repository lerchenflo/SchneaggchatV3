package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IO_NO_OWNER
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoLand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoPose
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoSlot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoSnail

/** In tiles. */
private const val TRAIL_WIDTH = 0.95f

/** Radius around the middle of the tile where a trail starts. */
private const val HOME_REACH = 0.7f
private val TRAIL_STROKE = Stroke(TRAIL_WIDTH, cap = StrokeCap.Round, join = StrokeJoin.Round)

/** So often that no step from tile to tile is left. */
private const val TRAIL_SMOOTHING = 4

/** Between two points of a trail, in tiles. */
private const val POINT_DISTANCE = 0.35f

/** From one frame to the next, in tiles: further away the snail came back somewhere else. */
private const val MAX_GAP = 2.5f

/** More points than a snail drives until the server has answered. */
private const val MAX_WAY_POINTS = 40

/** A trail with more tiles than this was not seen from its beginning. */
private const val MAX_MISSED_TILES = 5

/** The land of everyone as slabs that lie on the ground. */
internal fun DrawScope.drawLand(land: Map<Int, IoOutline>, view: BoardView, colors: IoColors) = inTiles(view) {
    // All walls first, so where two lands touch there is none
    land.forEach { (slot, outline) -> drawSlabWall(outline, view, colors.landWall(slot)) }
    land.forEach { (slot, outline) -> drawOutline(outline, view, colors.snail(slot)) }
}

/**
 * The way every snail was seen driving since it left its land. A line only grows: what is drawn once
 * stays where it is, also when the server's tiles are a little beside it.
 */
internal class IoTrailLines(private val boardSize: Int, slots: List<IoSlot>) {

    /** [start]: on the land, null when there is none next to the first point. */
    class Line(val start: Offset?, first: Offset) {
        val path = Path().apply { (start ?: first).let { moveTo(it.x, it.y) } }

        /** Here [path] ends, from there on the line bends around [last] to the snail. */
        var end = start ?: first
            private set
        var last = end
            private set

        /** The server's first tile of this trail, null until it knows of it. */
        var firstTile: Int? = null

        init {
            add(first)
        }

        fun add(point: Offset) {
            if ((point - last).getDistance() < POINT_DISTANCE) return
            end = (last + point) / 2f
            path.quadraticTo(last.x, last.y, end.x, end.y)
            last = point
        }
    }

    private val teams: Map<Int, Int> = slots.associate { it.slot to it.team }
    private val lines = mutableMapOf<Int, Line>()

    /**
     * The last places of every snail that belong to no line yet, oldest first. The server can start a new
     * trail when the snail is already further, then its line still begins at the land.
     */
    private val ways = mutableMapOf<Int, ArrayDeque<Offset>>()

    operator fun get(slot: Int): Line? = lines[slot]

    /** One frame further. [poseOf]: where a snail is shown. */
    fun follow(match: IoMatch, poseOf: (IoSnail) -> IoPose) {
        val living = match.snails.map { it.slot }.toSet()
        lines.keys.retainAll { it in living }
        ways.keys.retainAll { it in living }
        match.snails.forEach { snail ->
            val pose = poseOf(snail)
            val line = lineAfter(snail.slot, Offset(pose.x.toFloat(), pose.y.toFloat()), match.trails[snail.slot].orEmpty(), match.land)
            if (line == null) lines.remove(snail.slot) else lines[snail.slot] = line
        }
    }

    private fun lineAfter(slot: Int, place: Offset, tiles: List<Int>, land: IoLand): Line? {
        val tile = tileAt(place)
        val isAtHome = isHome(tile, slot, land)
        val way = wayTo(slot, place)
        val known = lines[slot]?.takeUnless { isOver(it, tiles, isAtHome) || (it.last - place).getDistance() > MAX_GAP }
        val line = when {
            isAtHome -> known
            known != null -> known.apply { add(place) }
            way.any { isHome(tileAt(it), slot, land) } -> lineFromHome(slot, way, place, land)
            tiles.size > MAX_MISSED_TILES -> lineAlong(slot, tiles, land)
            else -> Line(start = homeNextTo(tile, slot, land), first = place)
        }
        return line?.apply { firstTile = firstTile ?: tiles.firstOrNull() }
    }

    private fun wayTo(slot: Int, place: Offset): ArrayDeque<Offset> {
        val way = ways.getOrPut(slot) { ArrayDeque() }
        val distance = way.lastOrNull()?.let { (place - it).getDistance() }
        if (distance != null && distance > MAX_GAP) way.clear()
        if (distance == null || distance >= POINT_DISTANCE) way.addLast(place)
        if (way.size > MAX_WAY_POINTS) way.removeFirst()
        return way
    }

    /** From where the snail was last seen at home. That part of the [way] is used up: a trail that was cut must not grow back. */
    private fun lineFromHome(slot: Int, way: ArrayDeque<Offset>, place: Offset, land: IoLand): Line {
        val lastAtHome = way.indexOfLast { isHome(tileAt(it), slot, land) }
        val start = middleOf(tileAt(way[lastAtHome]))
        repeat(lastAtHome + 1) { way.removeFirst() }
        val points = way + place
        return Line(start = start, first = points.first()).apply { points.drop(1).forEach { add(it) } }
    }

    /** The own snail is ahead of the server: outside before the server knows of a trail, and back at home before the trail is gone. */
    private fun isOver(line: Line, tiles: List<Int>, isAtHome: Boolean): Boolean =
        if (line.firstTile == null) isAtHome && tiles.isEmpty() else line.firstTile != tiles.firstOrNull()

    /** Nobody saw this one from the beginning, so it goes over the middle of its tiles. */
    private fun lineAlong(slot: Int, tiles: List<Int>, land: IoLand): Line {
        // The snail is shown a little behind the last ones
        val points = (1..TRAIL_SMOOTHING).fold(tiles.dropLast(2).map(::middleOf)) { line, _ -> line.smoothed(isClosed = false) }
        return Line(start = homeNextTo(tiles.first(), slot, land), first = points.first()).apply { points.drop(1).forEach { add(it) } }
    }

    private fun homeNextTo(tile: Int, slot: Int, land: IoLand): Offset? =
        neighborsOf(tile).find { isHome(it, slot, land) }?.let(::middleOf)

    /** Land of the whole team: nobody leaves a trail there. */
    private fun isHome(tile: Int, slot: Int, land: IoLand): Boolean {
        val owner = if (tile in 0 until land.size) land[tile] else IO_NO_OWNER
        return owner != IO_NO_OWNER && (owner == slot || teams[owner] != null && teams[owner] == teams[slot])
    }

    private fun tileAt(place: Offset): Int = place.y.toInt() * boardSize + place.x.toInt()

    private fun neighborsOf(index: Int): List<Int> = buildList {
        if (index % boardSize > 0) add(index - 1)
        if (index % boardSize < boardSize - 1) add(index + 1)
        if (index >= boardSize) add(index - boardSize)
        if (index < boardSize * (boardSize - 1)) add(index + boardSize)
    }

    private fun middleOf(index: Int) = Offset(index % boardSize + 0.5f, index / boardSize + 0.5f)
}

/** What a snail has driven since it left its land. */
internal fun DrawScope.drawTrails(scene: IoScene, view: BoardView, colors: IoColors) = inTiles(view) {
    scene.snails.forEach { snail ->
        val line = scene.trails[snail.slot] ?: return@forEach
        val color = colors.trail(snail.slot)
        drawPath(line.path, color, style = TRAIL_STROKE)
        val head = scene.shownPose(snail)
        val lastPart = Path().apply {
            moveTo(line.end.x, line.end.y)
            quadraticTo(line.last.x, line.last.y, head.x.toFloat(), head.y.toFloat())
        }
        drawPath(lastPart, color, style = TRAIL_STROKE)
        // The land comes over the beginning of the line, so it seems to come out from under it
        line.start?.let { drawCircle(colors.snail(snail.slot), HOME_REACH, it) }
    }
}
