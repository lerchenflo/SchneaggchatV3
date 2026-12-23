package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoLand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMatch

/** See-through, so it is told apart from land. */
private const val TRAIL_ALPHA = 0.55f

/** In tiles. */
private const val TRAIL_WIDTH = 0.85f

/** The land of everyone as slabs that lie on the ground. */
internal fun DrawScope.drawLand(land: Map<Int, List<IoOutline>>, view: BoardView, colors: IoColors) = inTiles(view) {
    // All walls first, so where two lands touch there is none
    land.forEach { (slot, outlines) -> drawSlabWalls(outlines, view, colors.landWall(slot)) }
    land.forEach { (slot, outlines) -> drawOutlines(outlines, view, colors.snail(slot)) }
}

/** The curves of the trails up to the last tile, kept until a trail gets longer. */
internal class IoTrailCurves(private val boardSize: Int) {
    private class Curve(val tiles: List<Int>, val points: List<Offset>, val path: Path)

    private val curves = mutableMapOf<Int, Curve>()

    /** From the [land] of [slot] over the middle of its trail's [tiles] to [head], in tile units. */
    fun path(slot: Int, tiles: List<Int>, land: IoLand, head: Offset?): Path {
        val curve = curves[slot]?.takeIf { it.tiles === tiles } ?: curveOf(slot, tiles, land).also { curves[slot] = it }
        val last = curve.points.last()
        val end = head ?: last
        return Path().apply {
            addPath(curve.path)
            quadraticTo(last.x, last.y, end.x, end.y)
        }
    }

    private fun curveOf(slot: Int, tiles: List<Int>, land: IoLand): Curve {
        val home = neighborsOf(tiles.first()).find { land[it] == slot }
        // The snail is still on the last tile, its middle can be behind it
        val points = (listOfNotNull(home) + (if (tiles.size > 1) tiles.dropLast(1) else tiles)).map(::middleOf).smoothed(isClosed = false)
        return Curve(tiles, points, Path().apply { addOpenCurve(points) })
    }

    private fun neighborsOf(index: Int): List<Int> = buildList {
        if (index % boardSize > 0) add(index - 1)
        if (index % boardSize < boardSize - 1) add(index + 1)
        if (index >= boardSize) add(index - boardSize)
        if (index < boardSize * (boardSize - 1)) add(index + boardSize)
    }

    private fun middleOf(index: Int) = Offset(index % boardSize + 0.5f, index / boardSize + 0.5f)
}

/** What a snail has driven since it left its land. On the own land the line can't be seen, so the two are one shape. */
internal fun DrawScope.drawTrails(match: IoMatch, curves: IoTrailCurves, scene: IoScene, view: BoardView, colors: IoColors) = inTiles(view) {
    match.trails.forEach { (slot, tiles) ->
        if (tiles.isEmpty()) return@forEach
        val head = scene.snails.find { it.slot == slot }?.let(scene::shownPose)?.let { Offset(it.x.toFloat(), it.y.toFloat()) }
        drawPath(
            path = curves.path(slot, tiles, match.land, head),
            color = colors.snail(slot),
            alpha = TRAIL_ALPHA,
            style = Stroke(TRAIL_WIDTH, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}
