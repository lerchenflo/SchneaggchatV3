package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoLand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMatch

/** In tiles. */
private const val TRAIL_WIDTH = 0.95f

/** Radius around the middle of the tile where a trail starts. */
private const val HOME_REACH = 0.7f
private val TRAIL_STROKE = Stroke(TRAIL_WIDTH, cap = StrokeCap.Round, join = StrokeJoin.Round)

/** So often that no step from tile to tile is left. */
private const val TRAIL_SMOOTHING = 4

/** The land of everyone as slabs that lie on the ground. */
internal fun DrawScope.drawLand(land: Map<Int, IoOutline>, view: BoardView, colors: IoColors) = inTiles(view) {
    // All walls first, so where two lands touch there is none
    land.forEach { (slot, outline) -> drawSlabWall(outline, view, colors.landWall(slot)) }
    land.forEach { (slot, outline) -> drawOutline(outline, view, colors.snail(slot)) }
}

/** The curves of the trails up to the last tile, kept until a trail gets longer. */
internal class IoTrailCurves(private val boardSize: Int) {
    /**
     * [start]: on the land, null when the land next to the trail is gone. [path] ends at [end], from there on
     * the line bends around the middle of the [last] tile to the snail.
     */
    class Curve(val tiles: List<Int>, val path: Path, val start: Offset?, val end: Offset, val last: Offset)

    private val curves = mutableMapOf<Int, Curve>()

    /** From the [land] of [slot] over the middle of its trail's [tiles], in tile units. */
    fun of(slot: Int, tiles: List<Int>, land: IoLand): Curve =
        curves[slot]?.takeIf { it.tiles === tiles } ?: curveOf(slot, tiles, land).also { curves[slot] = it }

    private fun curveOf(slot: Int, tiles: List<Int>, land: IoLand): Curve {
        val home = neighborsOf(tiles.first()).find { land[it] == slot }?.let(::middleOf)
        // The snail is still on the last tile, its middle can be behind it
        val points = listOfNotNull(home) + (if (tiles.size > 1) tiles.dropLast(1) else tiles).map(::middleOf)
        val curve = (1..TRAIL_SMOOTHING).fold(points) { line, _ -> line.smoothed(isClosed = false) }
        return Curve(tiles, Path().apply { addOpenCurve(curve) }, start = home, end = curve.last(), last = middleOf(tiles.last()))
    }

    private fun neighborsOf(index: Int): List<Int> = buildList {
        if (index % boardSize > 0) add(index - 1)
        if (index % boardSize < boardSize - 1) add(index + 1)
        if (index >= boardSize) add(index - boardSize)
        if (index < boardSize * (boardSize - 1)) add(index + boardSize)
    }

    private fun middleOf(index: Int) = Offset(index % boardSize + 0.5f, index / boardSize + 0.5f)
}

/** What a snail has driven since it left its land. */
internal fun DrawScope.drawTrails(match: IoMatch, curves: IoTrailCurves, scene: IoScene, view: BoardView, colors: IoColors) = inTiles(view) {
    match.trails.forEach { (slot, tiles) ->
        if (tiles.isEmpty()) return@forEach
        val curve = curves.of(slot, tiles, match.land)
        val color = colors.trail(slot)
        drawPath(curve.path, color, style = TRAIL_STROKE)
        scene.snails.find { it.slot == slot }?.let(scene::shownPose)?.let { head ->
            val lastPart = Path().apply {
                moveTo(curve.end.x, curve.end.y)
                val snail = Offset(head.x.toFloat(), head.y.toFloat())
                // The server can be a bit ahead of the snail that is shown, the trail must not be in front of it
                val isAhead = (curve.last - curve.end).getDistance() > (snail - curve.end).getDistance()
                val bend = if (isAhead) (curve.end + snail) / 2f else curve.last
                quadraticTo(bend.x, bend.y, snail.x, snail.y)
            }
            drawPath(lastPart, color, style = TRAIL_STROKE)
        }
        // The land comes over the beginning of the line, so it seems to come out from under it
        curve.start?.let { drawCircle(colors.snail(slot), HOME_REACH, it) }
    }
}
