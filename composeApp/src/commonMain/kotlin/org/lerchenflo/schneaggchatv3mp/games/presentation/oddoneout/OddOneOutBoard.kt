package org.lerchenflo.schneaggchatv3mp.games.presentation.oddoneout

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.OddOneOutGrid
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.OddTileVariant
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.TilePalette

private val TILE_COLORS = mapOf(
    TilePalette.A to Color(0xFFEF5350), // red
    TilePalette.B to Color(0xFF42A5F5), // blue
    TilePalette.C to Color(0xFF66BB6A), // green
    TilePalette.D to Color(0xFFFFCA28), // yellow
    TilePalette.E to Color(0xFFAB47BC), // purple
)

private val RIGHT_TILE_COLOR = Color(0xFF4CAF50)

/** The tiles of one round; [wrongIndex] and [rightIndex] get a frame. */
@Composable
internal fun OddOneOutBoard(
    grid: OddOneOutGrid,
    wrongIndex: Int?,
    rightIndex: Int?,
    onTileClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val wrongColor = MaterialTheme.colorScheme.error
    val currentOnTileClick by rememberUpdatedState(onTileClick)
    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .fillMaxSize()
            .pointerInput(grid) {
                detectTapGestures(onTap = { offset -> tileIndexAt(offset, size, grid.size)?.let { currentOnTileClick(it) } })
            }
    ) {
        repeat(grid.size * grid.size) { index ->
            drawTile(grid, index)
            if (index == wrongIndex) drawTileFrame(grid, index, wrongColor)
            if (index == rightIndex) drawTileFrame(grid, index, RIGHT_TILE_COLOR)
        }
    }
}

private fun DrawScope.drawTile(grid: OddOneOutGrid, index: Int) {
    val baseColor = TILE_COLORS.getValue(grid.palette)
    val hasOtherColor = index == grid.oddIndex && grid.variant == OddTileVariant.COLOR
    drawRoundRect(
        color = if (hasOtherColor) lerp(baseColor, if (grid.oddLighten) Color.White else Color.Black, grid.oddDelta) else baseColor,
        topLeft = tileTopLeft(grid, index),
        size = tileSize(grid),
        cornerRadius = tileCorner(grid, index),
    )
}

private fun DrawScope.drawTileFrame(grid: OddOneOutGrid, index: Int, color: Color) {
    drawRoundRect(
        color = color,
        topLeft = tileTopLeft(grid, index),
        size = tileSize(grid),
        cornerRadius = tileCorner(grid, index),
        style = Stroke(width = tileSpace(grid) * 0.08f, cap = StrokeCap.Round),
    )
}

/** Side of a tile with the gap around it. */
private fun DrawScope.tileSpace(grid: OddOneOutGrid): Float = size.width / grid.size

private fun DrawScope.tileGap(grid: OddOneOutGrid): Float = tileSpace(grid) * 0.08f

private fun DrawScope.tileSize(grid: OddOneOutGrid): Size = (tileSpace(grid) - 2 * tileGap(grid)).let { Size(it, it) }

private fun DrawScope.tileTopLeft(grid: OddOneOutGrid, index: Int): Offset {
    val space = tileSpace(grid)
    return Offset(index % grid.size * space + tileGap(grid), index / grid.size * space + tileGap(grid))
}

private fun DrawScope.tileCorner(grid: OddOneOutGrid, index: Int): CornerRadius {
    val space = tileSpace(grid)
    val hasOtherShape = index == grid.oddIndex && grid.variant == OddTileVariant.SHAPE
    val radius = if (hasOtherShape) (space * (0.16f + 0.65f * grid.oddDelta)).coerceAtMost(space / 2f) else space * 0.16f
    return CornerRadius(radius, radius)
}

private fun tileIndexAt(offset: Offset, size: IntSize, gridSize: Int): Int? {
    val space = size.width.toFloat() / gridSize
    if (space <= 0f) return null
    val column = (offset.x / space).toInt()
    val row = (offset.y / space).toInt()
    if (row !in 0 until gridSize || column !in 0 until gridSize) return null
    return row * gridSize + column
}

@Preview
@Composable
private fun OddOneOutBoardPreview() {
    val grid = OddOneOutGrid(size = 4, palette = TilePalette.B, variant = OddTileVariant.SHAPE, oddIndex = 6, oddLighten = true, oddDelta = 0.3f)
    SchneaggchatTheme { OddOneOutBoard(grid = grid, wrongIndex = 2, rightIndex = 6, onTileClick = {}) }
}
