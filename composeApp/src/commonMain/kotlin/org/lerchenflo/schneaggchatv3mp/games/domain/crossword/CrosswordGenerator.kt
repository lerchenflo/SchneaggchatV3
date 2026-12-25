package org.lerchenflo.schneaggchatv3mp.games.domain.crossword

private const val ATTEMPTS_PER_SIZE = 3
private const val SEED_STEP = 7_919L

/** The first row and column have no letters: the clues of the words at the edge stand there. */
private const val CLUE_MARGIN = 1

/** Letter rows and columns. The smaller ones are only for word lists that can't fill the first one. */
private val letterAreas = listOf(20 to 14, 16 to 12, 12 to 10, 9 to 9)

private class PlacedWord(val word: String, val direction: CrosswordDirection, val cells: List<Int>, val clueCell: Int)

/**
 * A crossword like in a newspaper: the clues stand in the grid, next to or above their word, and all
 * letters beside or below each other are words. The same [seed] always gives the same puzzle.
 * Takes up to some seconds, so never call it on the main thread.
 */
fun generateCrosswordPuzzle(words: List<CrosswordEntry>, seed: Long): CrosswordPuzzle {
    val tree = CrosswordWordTree(words.map { it.word })
    val grid = generateSequence(0) { it + 1 }.firstNotNullOf { attempt ->
        val (rows, cols) = letterAreas[(attempt / ATTEMPTS_PER_SIZE).coerceAtMost(letterAreas.lastIndex)]
        CrosswordGridSearch(tree, rows, cols, seed + attempt * SEED_STEP).findGrid()
    }
    return grid.toPuzzle(words.associateBy { it.word })
}

private fun CrosswordLetterGrid.toPuzzle(entries: Map<String, CrosswordEntry>): CrosswordPuzzle {
    val puzzleRows = rows + CLUE_MARGIN
    val puzzleCols = cols + CLUE_MARGIN
    val solution = List(puzzleRows * puzzleCols) { cell -> letterAt(cell / puzzleCols - CLUE_MARGIN, cell % puzzleCols - CLUE_MARGIN) }
    val clues = CrosswordDirection.entries
        .flatMap { direction -> placedWords(solution, puzzleCols, direction) }
        .sortedWith(compareBy({ it.clueCell }, { it.direction }))
        .map { placed ->
            val entry = entries.getValue(placed.word)
            CrosswordClue(
                number = 0,
                direction = placed.direction,
                text = entry.clue,
                cells = placed.cells,
                clueCell = placed.clueCell,
                cellText = entry.cellText,
            )
        }
    return CrosswordPuzzle(
        rows = puzzleRows,
        cols = puzzleCols,
        solution = solution,
        cellNumbers = List(solution.size) { 0 },
        clues = clues,
    )
}

/** Because of the clue margin no word begins at the edge, so the cell before its first letter always exists. */
private fun placedWords(solution: List<Char?>, cols: Int, direction: CrosswordDirection): List<PlacedWord> {
    val step = if (direction == CrosswordDirection.ACROSS) 1 else cols
    fun staysInLine(cell: Int) = cell < solution.size && (direction == CrosswordDirection.DOWN || cell % cols != 0)

    return solution.indices
        .filter { cell -> solution[cell] != null && solution[cell - step] == null }
        .map { first -> generateSequence(first) { it + step }.takeWhile { staysInLine(it) && solution[it] != null }.toList() }
        .filter { it.size > 1 }
        .map { cells ->
            PlacedWord(
                word = cells.joinToString("") { solution[it].toString() },
                direction = direction,
                cells = cells,
                clueCell = cells.first() - step,
            )
        }
}
