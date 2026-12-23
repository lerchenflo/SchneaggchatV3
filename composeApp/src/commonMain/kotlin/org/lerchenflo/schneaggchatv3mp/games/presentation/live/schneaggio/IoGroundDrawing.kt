package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMap
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoTile

/** Height of the wall below the lower edge of a slab, in tiles. */
private const val SLAB_HEIGHT = 0.3f

private const val HILL_ALPHA = 0.05f
private const val FOREST_ALPHA = 0.1f
private const val REGION_LINE_ALPHA = 0.1f
private const val SYMBOL_ALPHA = 0.22f
private const val PEAK_ALPHA = 0.5f
private const val UNOWNED_BADGE_ALPHA = 0.6f

/** Around the middle of a tile, in tile units. */
private val PEAK = trianglePath(middleY = 0f, reach = 0.3f)
private val ROOF = trianglePath(middleY = -0.18f, reach = 0.24f)

private fun trianglePath(middleY: Float, reach: Float) = Path().apply {
    moveTo(0f, middleY - reach)
    lineTo(reach, middleY + reach)
    lineTo(-reach, middleY + reach)
    close()
}

/** The board as one calm island, with water in it. */
internal fun DrawScope.drawGround(map: IoMap, ground: IoGroundOutlines, view: BoardView, colors: IoColors) {
    drawRect(colors.background)
    inTiles(view) {
        val brush = Brush.verticalGradient(listOf(colors.groundTop, colors.groundBottom), startY = 0f, endY = map.size.toFloat())
        drawSlabWalls(ground.island, view, colors.groundWall)
        ground.island.forEach { drawPath(it.path, brush) }
        drawOutlines(ground.of(IoTile.WATER), view, colors.water)
    }
}

/** What the ground is made of, as a tint that also lets the land below shine through; only what blocks the way stands up from it. */
internal fun DrawScope.drawTerrain(map: IoMap, ground: IoGroundOutlines, view: BoardView, colors: IoColors) = inTiles(view) {
    drawOutlines(ground.of(IoTile.HILL), view, colors.symbol, HILL_ALPHA)
    drawOutlines(ground.of(IoTile.FOREST), view, colors.symbol, FOREST_ALPHA)
    drawOutlines(ground.regions, view, colors.symbol, REGION_LINE_ALPHA, Stroke(view.tiles(1.dp.toPx())))
    drawSlabWalls(ground.of(IoTile.MOUNTAIN), view, colors.mountainWall)
    drawOutlines(ground.of(IoTile.MOUNTAIN), view, colors.mountain)
    drawSymbols(map, view, colors.symbol)
}

/** In tile units, see [inTiles]. Only what is in view. */
internal fun DrawScope.drawOutlines(outlines: List<IoOutline>, view: BoardView, color: Color, alpha: Float = 1f, stroke: Stroke? = null) {
    outlines.forEach { if (it.bounds.overlaps(view.visible)) drawPath(it.path, color, alpha, stroke ?: Fill) }
}

/** The walls of slabs, seen below their tops, which come over them. */
internal fun DrawScope.drawSlabWalls(outlines: List<IoOutline>, view: BoardView, color: Color) =
    translate(top = SLAB_HEIGHT / BOARD_TILT) { drawOutlines(outlines, view, color) }

/** Few and pale signs, so the ground is told apart by more than its tint. */
private fun DrawScope.drawSymbols(map: IoMap, view: BoardView, color: Color) {
    val trees = mutableListOf<Offset>()
    val waveEnds = mutableListOf<Offset>()
    for (row in view.rows(map)) {
        for (column in view.columns(map)) {
            // Slanted rows with gaps
            val place = column * 2 + row * 3
            val middle = Offset(column + 0.5f, row + 0.5f)
            when (map.tiles[row * map.size + column]) {
                IoTile.MOUNTAIN -> if (place % 2 == 0) translate(middle.x, middle.y) { drawPath(PEAK, color, PEAK_ALPHA) }
                IoTile.FOREST -> if (place % 5 == 0) trees += middle
                IoTile.HOUSE -> translate(middle.x, middle.y) { drawHouse(color) }
                IoTile.LANDMARK -> drawCircle(color, radius = 0.3f, center = middle, alpha = SYMBOL_ALPHA, style = Stroke(0.12f))
                IoTile.WATER -> if (place % 5 == 0) {
                    waveEnds += middle - Offset(0.4f, 0f)
                    waveEnds += middle + Offset(0.4f, 0f)
                }
                IoTile.HILL -> if (place % 7 == 0) drawHill(middle, color)
                IoTile.VOID, IoTile.GRASS, IoTile.FIELD -> Unit
            }
        }
    }
    drawPoints(trees, PointMode.Points, color, strokeWidth = 0.6f, cap = StrokeCap.Round, alpha = SYMBOL_ALPHA)
    drawPoints(waveEnds, PointMode.Lines, color, strokeWidth = 0.1f, cap = StrokeCap.Round, alpha = SYMBOL_ALPHA)
}

private fun DrawScope.drawHouse(color: Color) {
    drawPath(ROOF, color, SYMBOL_ALPHA)
    drawRect(color, Offset(-0.17f, 0.06f), Size(0.34f, 0.26f), SYMBOL_ALPHA)
}

private fun DrawScope.drawHill(middle: Offset, color: Color) {
    drawArc(
        color = color,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = middle - Offset(0.45f, 0.2f),
        size = Size(0.9f, 0.7f),
        alpha = SYMBOL_ALPHA,
        style = Stroke(0.1f, cap = StrokeCap.Round),
    )
}

/** What an area pays, in the color of the team that gets it. */
internal fun DrawScope.drawRegionBadges(
    match: IoMatch,
    map: IoMap,
    view: BoardView,
    colors: IoColors,
    measurer: TextMeasurer,
    style: TextStyle,
) {
    map.regions.filter { it.points > 0 }.forEach { region ->
        val owner = match.regionOwners[region.id]
        val text = measurer.measure("+${region.points}", style)
        val topLeft = view.point(region.centerX, region.centerY) - Offset(text.size.width / 2f, text.size.height / 2f)
        if (owner != null) drawBadgeBackground(topLeft, Size(text.size.width.toFloat(), text.size.height.toFloat()), colors.labelBackground)
        drawText(text, color = owner?.let(colors::team) ?: colors.label.copy(alpha = UNOWNED_BADGE_ALPHA), topLeft = topLeft)
    }
}

/** The color of a team can't be read on its own land. */
private fun DrawScope.drawBadgeBackground(textTopLeft: Offset, textSize: Size, color: Color) {
    val padding = Offset(6.dp.toPx(), 1.dp.toPx())
    val size = Size(textSize.width + padding.x * 2, textSize.height + padding.y * 2)
    drawRoundRect(color, textTopLeft - padding, size, CornerRadius(size.height / 2))
}
