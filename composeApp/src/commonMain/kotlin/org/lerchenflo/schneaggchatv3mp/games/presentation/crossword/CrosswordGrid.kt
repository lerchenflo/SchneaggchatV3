package org.lerchenflo.schneaggchatv3mp.games.presentation.crossword

import androidx.compose.foundation.Canvas
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordClue
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordGame
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordPuzzle

/** Everything is drawn for cells of this size and then scaled, so the texts are measured only once. */
internal val DRAWN_CELL_SIZE = 64.dp

/** Smaller clues are only a grey line, then the arrows alone say more. */
private val MIN_CELL_SIZE_FOR_CLUES = 34.dp

private const val LETTER_SIZE = 0.58f
private const val NUMBER_SIZE = 0.26f
private const val MAX_CLUE_FONT_SIZE = 0.2f
private const val CLUE_PADDING = 0.05f
private const val ARROW_LENGTH = 0.13f
private const val CLUE_TOO_LONG = "…"
private const val WORD_OUTLINE = 0.06f

private class CrosswordColors(scheme: ColorScheme) {
    val letterCell = scheme.surface to scheme.onSurface
    val clueCell = scheme.surfaceVariant to scheme.onSurfaceVariant
    val currentClue = scheme.tertiaryContainer to scheme.onTertiaryContainer
    val currentWord = scheme.secondaryContainer to scheme.onSecondaryContainer
    val selectedCell = scheme.primary to scheme.onPrimary
    val wrongCell = scheme.errorContainer to scheme.onErrorContainer
    val block = scheme.inverseSurface
    val line = scheme.outline
}

/** The layouts of all texts in the grid, each measured when it is drawn for the first time. */
private class CrosswordTexts(private val measurer: TextMeasurer, private val density: Density, private val cell: Float) {
    private val letters = mutableMapOf<Char, TextLayoutResult>()
    private val numbers = mutableMapOf<Int, TextLayoutResult>()
    private val clues = mutableMapOf<CrosswordClue, TextLayoutResult>()

    fun letter(letter: Char) = letters.getOrPut(letter) { measure(letter.toString(), LETTER_SIZE, FontWeight.Bold) }

    fun number(number: Int) = numbers.getOrPut(number) { measure(number.toString(), NUMBER_SIZE, FontWeight.Normal) }

    fun clue(clue: CrosswordClue, box: Size) = clues.getOrPut(clue) {
        measurer.measureCellText(clue.cellText ?: CLUE_TOO_LONG, box, maxFontSize = cell * MAX_CLUE_FONT_SIZE, density = density)
    }

    private fun measure(text: String, size: Float, weight: FontWeight) = measurer.measure(
        text = AnnotatedString(text),
        style = TextStyle(fontSize = with(density) { (cell * size).toSp() }, fontWeight = weight),
    )
}

@Composable
internal fun CrosswordGrid(
    game: CrosswordGame,
    viewport: CrosswordViewport,
    onCellTapped: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val puzzle = game.puzzle
    val density = LocalDensity.current
    val cell = with(density) { DRAWN_CELL_SIZE.toPx() }
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val texts = remember(puzzle, density) { CrosswordTexts(measurer, density, cell) }
    val cluesByCell = remember(puzzle) { puzzle.clues.filter { it.clueCell != null }.groupBy { it.clueCell } }
    val scheme = MaterialTheme.colorScheme
    val colors = remember(scheme) { CrosswordColors(scheme) }

    Canvas(modifier = modifier.clipToBounds().crosswordGestures(viewport, onCellTapped)) {
        if (viewport.cellSize <= 0f) return@Canvas
        val scale = viewport.cellSize / cell
        val areCluesReadable = viewport.cellSize >= MIN_CELL_SIZE_FOR_CLUES.toPx()
        withTransform({
            translate(viewport.offset.x, viewport.offset.y)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            val visible = Rect(offset = -viewport.offset / scale, size = size / scale)
            val visibleCells = puzzle.solution.indices.filter { puzzle.cellRect(it, cell).overlaps(visible) }
            visibleCells.forEach { index ->
                val rect = puzzle.cellRect(index, cell)
                val clues = cluesByCell[index]
                when {
                    puzzle.solution[index] != null -> drawLetterCell(game, index, rect, colors, texts)
                    clues != null -> drawClueCell(clues, game.currentClue, rect, colors, texts, areCluesReadable)
                    cluesByCell.isEmpty() -> drawRect(colors.block, rect.topLeft, rect.size)
                    else -> drawRect(colors.clueCell.first, rect.topLeft, rect.size)
                }
                drawRect(colors.line, rect.topLeft, rect.size, style = Stroke(width = 1.dp.toPx()))
            }
            // Above the cells, because an arrow points into the first cell of its word
            visibleCells.forEach { index -> cluesByCell[index]?.forEach { drawArrow(it, puzzle.cellRect(it.cells.first(), cell), game, colors) } }
            game.currentClue?.takeIf { !game.isSolved }?.let { clue ->
                val word = Rect(puzzle.cellRect(clue.cells.first(), cell).topLeft, puzzle.cellRect(clue.cells.last(), cell).bottomRight)
                drawRect(colors.selectedCell.first, word.topLeft, word.size, style = Stroke(width = cell * WORD_OUTLINE))
            }
        }
    }
}

private fun CrosswordPuzzle.cellRect(index: Int, cell: Float) = Rect(Offset(index % cols * cell, index / cols * cell), Size(cell, cell))

private fun CrosswordGame.colorsOf(cell: Int, colors: CrosswordColors): Pair<Color, Color> = when {
    cell == selectedCell && !isSolved -> colors.selectedCell
    cell in wrongCells -> colors.wrongCell
    currentClue?.cells?.contains(cell) == true && !isSolved -> colors.currentWord
    else -> colors.letterCell
}

private fun DrawScope.drawLetterCell(game: CrosswordGame, index: Int, rect: Rect, colors: CrosswordColors, texts: CrosswordTexts) {
    val (background, foreground) = game.colorsOf(index, colors)
    drawRect(background, rect.topLeft, rect.size)
    val number = game.puzzle.cellNumbers[index]
    if (number != 0) drawText(texts.number(number), foreground, rect.topLeft + Offset(rect.width * CLUE_PADDING, 0f))
    game.entries[index]?.let { drawCentered(texts.letter(it), foreground, rect) }
}

/** Two clues share the cell: the word to the right above, the word downwards below. */
private fun DrawScope.drawClueCell(
    clues: List<CrosswordClue>,
    currentClue: CrosswordClue?,
    rect: Rect,
    colors: CrosswordColors,
    texts: CrosswordTexts,
    isReadable: Boolean,
) {
    val height = rect.height / clues.size
    clues.forEachIndexed { position, clue ->
        val part = Rect(Offset(rect.left, rect.top + position * height), Size(rect.width, height))
        val (background, foreground) = if (clue == currentClue) colors.currentClue else colors.clueCell
        drawRect(background, part.topLeft, part.size)
        if (position > 0) drawLine(colors.line, part.topLeft, part.topRight, strokeWidth = 1.dp.toPx())
        if (isReadable) {
            val textArea = part.deflate(rect.width * CLUE_PADDING)
            drawCentered(texts.clue(clue, textArea.size), foreground, part)
        }
    }
}

private fun DrawScope.drawCentered(layout: TextLayoutResult, color: Color, area: Rect) =
    drawText(layout, color, area.center - Offset(layout.size.width / 2f, layout.size.height / 2f))

/** A small triangle at the edge towards the clue. */
private fun DrawScope.drawArrow(clue: CrosswordClue, firstCell: Rect, game: CrosswordGame, colors: CrosswordColors) {
    val length = firstCell.width * ARROW_LENGTH
    val path = Path().apply {
        if (clue.direction == CrosswordDirection.ACROSS) {
            moveTo(firstCell.left, firstCell.center.y - length)
            lineTo(firstCell.left + length, firstCell.center.y)
            lineTo(firstCell.left, firstCell.center.y + length)
        } else {
            moveTo(firstCell.center.x - length, firstCell.top)
            lineTo(firstCell.center.x, firstCell.top + length)
            lineTo(firstCell.center.x + length, firstCell.top)
        }
        close()
    }
    drawPath(path, game.colorsOf(clue.cells.first(), colors).second)
}
