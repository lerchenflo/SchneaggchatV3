package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsLevel
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsMover
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsMoverLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsSpot

/** Everything of a level that never moves. All sizes are in fields of the grid, whoever draws scales them up. */

private const val BRICK_WIDTH = 2f
private const val TORCH_EVERY = 9

/** Places on the back wall for torches: over a floor, with enough room. */
internal fun ElementsLevel.torches(): List<Offset> {
    val spots = mutableListOf<Offset>()
    for (row in 4 until rowCount) for (column in 2 until columns - 2) {
        val isFree = (row - 4 until row).all { above -> (column - 1..column + 1).all { isOpen(it, above) } }
        val spot = Offset(column + 0.5f, row - 2.6f)
        val isNearAnother = spots.any { kotlin.math.abs(it.x - spot.x) < TORCH_EVERY && kotlin.math.abs(it.y - spot.y) < 3 }
        val isNearDoor = doors.any { kotlin.math.abs(it.x - spot.x) < 2 && kotlin.math.abs(it.y - row) < 1 }
        if (isFree && isSolid(column, row) && !isNearAnother && !isNearDoor) spots += spot
    }
    return spots
}

private fun ElementsLevel.isOpen(column: Int, row: Int): Boolean = !isSolid(column, row) && !isSlope(column, row)

internal fun DrawScope.drawTemple(level: ElementsLevel, torches: List<Offset>) {
    drawBackWall(level)
    torches.forEach { drawTorchLight(it) }
    level.doors.forEach { drawDoorFrame(it) }
    level.movers.filter { it.look == ElementsMoverLook.WALL }.forEach { drawGateSlot(it) }
    for (row in 0 until level.rowCount) for (column in 0 until level.columns) {
        when {
            level.isSlope(column, row) -> drawSlope(level, column, row)
            level.isSolid(column, row) && level.bottomOf(column, row) < row + 1 -> drawPlank(level, column, row)
            level.isSolid(column, row) -> drawStone(column, row)
        }
    }
    // Not before all stones are there, else each one would leave a thin line in the pool beside it
    for (row in 0 until level.rowCount) for (column in 0 until level.columns) if (level.poolAt(column, row) != null) drawBasin(column, row)
    for (row in 0 until level.rowCount) for (column in 0 until level.columns) {
        if (level.isSolid(column, row) && level.poolAt(column, row) == null) drawEdges(level, column, row)
    }
    torches.forEach { drawTorchHolder(it) }
}

/** The same every time for the same place, from 0 to 1. */
internal fun noise(column: Int, row: Int, salt: Int = 0): Float {
    var hash = column * 374761393 + row * 668265263 + salt * 1274126177
    hash = (hash xor (hash ushr 13)) * 1103515245
    return ((hash xor (hash ushr 16)) and 0xFFFF) / 65535f
}

private fun DrawScope.drawBackWall(level: ElementsLevel) {
    val wall = Size(level.columns.toFloat(), level.rowCount.toFloat())
    drawRect(Brush.verticalGradient(listOf(ElementsColors.caveTop, ElementsColors.caveBottom), endY = wall.height), size = wall)
    for (row in 0 until level.rowCount) {
        val shift = if (row % 2 == 0) 0f else -BRICK_WIDTH / 2
        for (brick in 0..(level.columns / BRICK_WIDTH).toInt()) {
            val left = brick * BRICK_WIDTH + shift
            drawRoundRect(
                color = ElementsColors.caveBrick.copy(alpha = 0.25f + 0.4f * noise(brick, row, salt = 7)),
                topLeft = Offset(left + 0.05f, row + 0.05f),
                size = Size(BRICK_WIDTH - 0.1f, 0.9f),
                cornerRadius = CornerRadius(0.12f),
            )
        }
    }
}

private fun DrawScope.drawTorchLight(torch: Offset) = drawCircle(
    brush = Brush.radialGradient(listOf(ElementsColors.torch.copy(alpha = 0.34f), Color.Transparent), center = torch, radius = 4.6f),
    radius = 4.6f,
    center = torch,
)

private fun DrawScope.drawTorchHolder(torch: Offset) {
    drawLine(ElementsColors.darkWood, torch + Offset(0f, 0.1f), torch + Offset(0f, 0.85f), strokeWidth = 0.2f, cap = StrokeCap.Round)
    drawLine(ElementsColors.lightIron, torch + Offset(-0.2f, 0.12f), torch + Offset(0.2f, 0.12f), strokeWidth = 0.13f, cap = StrokeCap.Round)
}

private fun isLeftHalf(column: Int, row: Int): Boolean = (column + row) % 2 == 0

private fun stoneColor(column: Int, row: Int): Color =
    lerp(ElementsColors.darkStone, ElementsColors.stone, noise(if (isLeftHalf(column, row)) column else column - 1, row))

private fun DrawScope.drawStone(column: Int, row: Int) {
    val x = column.toFloat()
    val y = row.toFloat()
    drawRect(ElementsColors.mortar, Offset(x, y), Size(1.02f, 1.02f))
    // Bricks are two fields wide and shifted in every other row, each field draws its half
    val isLeftHalf = isLeftHalf(column, row)
    val color = stoneColor(column, row)
    val left = if (isLeftHalf) x + 0.05f else x - 0.02f
    val right = if (isLeftHalf) x + 1.02f else x + 0.95f
    drawRect(color, Offset(left, y + 0.05f), Size(right - left, 0.9f))
    drawRect(ElementsColors.stoneEdge.copy(alpha = 0.18f), Offset(left, y + 0.05f), Size(right - left, 0.1f))
    drawRect(ElementsColors.shadow.copy(alpha = 0.2f), Offset(left, y + 0.83f), Size(right - left, 0.12f))
    if (noise(column, row, salt = 3) > 0.92f) drawCrack(column, row)
}

/** Each one from a corner of the stone into it, in small turns. */
private fun DrawScope.drawCrack(column: Int, row: Int) {
    val side = if (noise(column, row, salt = 4) > 0.5f) 1f else -1f
    var from = Offset(column + 0.5f - side * 0.35f, if (noise(column, row, salt = 5) > 0.5f) row + 0.08f else row + 0.9f)
    val upOrDown = if (from.y < row + 0.5f) 1f else -1f
    repeat(3) { index ->
        val to = from + Offset(side * (0.05f + 0.2f * noise(column, row, salt = 80 + index)), upOrDown * (0.08f + 0.17f * noise(column, row, salt = 90 + index)))
        drawLine(ElementsColors.mortar, from, to, strokeWidth = 0.055f - index * 0.014f, cap = StrokeCap.Round)
        from = to
    }
}

/** Light on the sides that are open, moss on some of the floors. */
private fun DrawScope.drawEdges(level: ElementsLevel, column: Int, row: Int) {
    val x = column.toFloat()
    val y = row.toFloat()
    val bottom = level.bottomOf(column, row).toFloat()
    if (level.isOpen(column, row - 1)) {
        drawRect(ElementsColors.stoneEdge, Offset(x, y), Size(1.01f, 0.13f))
        if (noise(column / 2, row, salt = 11) > 0.45f) drawMoss(column, row)
    }
    if (level.isOpen(column, row + 1)) drawRect(ElementsColors.shadow.copy(alpha = 0.55f), Offset(x, bottom - 0.12f), Size(1.01f, 0.12f))
    if (level.isOpen(column - 1, row)) drawRect(ElementsColors.stoneEdge.copy(alpha = 0.45f), Offset(x, y), Size(0.08f, bottom - y))
    if (level.isOpen(column + 1, row)) drawRect(ElementsColors.shadow.copy(alpha = 0.4f), Offset(x + 0.92f, y), Size(0.08f, bottom - y))
}

private fun DrawScope.drawMoss(column: Int, row: Int) {
    repeat(4) { index ->
        val size = 0.13f + 0.12f * noise(column, row, salt = 20 + index)
        val color = lerp(ElementsColors.moss, ElementsColors.lightMoss, noise(column, row, salt = 30 + index))
        val center = Offset(column + 0.14f + index * 0.24f, row + 0.1f)
        drawCircle(color, size, center)
        drawLine(color, center, center + Offset(0f, 0.12f + 0.3f * noise(column, row, salt = 40 + index)), strokeWidth = 0.1f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawPlank(level: ElementsLevel, column: Int, row: Int) {
    val height = (level.bottomOf(column, row) - row).toFloat()
    drawRect(lerp(ElementsColors.darkStone, ElementsColors.stone, 0.4f + 0.4f * noise(column, row)), Offset(column.toFloat(), row.toFloat()), Size(1.01f, height))
}

private fun DrawScope.drawSlope(level: ElementsLevel, column: Int, row: Int) {
    val isHighRight = level.downhillAt(column, row) < 0
    val left = column.toFloat()
    val bottom = row + 1.02f
    val from = Offset(left, if (isHighRight) row + 1f else row.toFloat())
    val to = Offset(left + 1f, if (isHighRight) row.toFloat() else row + 1f)
    val body = Path().apply {
        moveTo(from.x, from.y)
        lineTo(to.x, to.y)
        lineTo(to.x, bottom)
        lineTo(from.x, bottom)
        close()
    }
    drawPath(body, stoneColor(column, row))
    drawLine(ElementsColors.stoneEdge, from + Offset(0f, 0.06f), to + Offset(0f, 0.06f), strokeWidth = 0.14f, cap = StrokeCap.Round)
}

/** What is in it moves and is drawn on top. */
private fun DrawScope.drawBasin(column: Int, row: Int) {
    drawRect(ElementsColors.caveBottom, Offset(column.toFloat(), row.toFloat()), Size(1.02f, 0.88f))
}

/** The rails of a gate, to be seen when it is open. */
private fun DrawScope.drawGateSlot(gate: ElementsMover) {
    val corner = Offset(gate.x.toFloat(), gate.y.toFloat())
    val size = Size(gate.width.toFloat(), gate.height.toFloat())
    drawRect(ElementsColors.shadow.copy(alpha = 0.6f), corner, size)
    for (x in listOf(corner.x + 0.06f, corner.x + size.width - 0.06f)) {
        drawLine(ElementsColors.iron, Offset(x, corner.y), Offset(x, corner.y + size.height), strokeWidth = 0.12f)
    }
}

private fun DrawScope.drawDoorFrame(door: ElementsSpot) {
    val colors = door.element?.colors ?: return
    val x = door.x.toFloat()
    val y = door.y.toFloat()
    val opening = Path().apply {
        moveTo(x - 0.85f, y)
        lineTo(x - 0.85f, y - 1.45f)
        cubicTo(x - 0.85f, y - 2.55f, x + 0.85f, y - 2.55f, x + 0.85f, y - 1.45f)
        lineTo(x + 0.85f, y)
        close()
    }
    drawPath(opening, ElementsColors.stoneEdge, style = Stroke(width = 0.5f))
    drawPath(opening, ElementsColors.darkStone, style = Stroke(width = 0.34f))
    drawPath(opening, Brush.verticalGradient(listOf(colors.deep, ElementsColors.caveBottom), startY = y - 2.3f, endY = y))
    drawPath(opening, colors.main.copy(alpha = 0.8f), style = Stroke(width = 0.09f))
}
