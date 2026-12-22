package org.lerchenflo.schneaggchatv3mp.games.domain.crossword

import org.lerchenflo.schneaggchatv3mp.games.domain.engine.ScoredGameRules
import kotlin.random.Random

sealed interface CrosswordMove {
    /** Selects a cell; selecting the current one again turns the direction. */
    data class SelectCell(val index: Int) : CrosswordMove
    data class TypeLetter(val letter: Char) : CrosswordMove
    data object Backspace : CrosswordMove
    data object NextClue : CrosswordMove
    data object PreviousClue : CrosswordMove
    data object MarkMistakes : CrosswordMove
}

class CrosswordEngine(
    private val random: Random = Random.Default,
) : ScoredGameRules<CrosswordGame, CrosswordMove> {

    /** A fresh random puzzle from the local word list — there is no limit on how many can be played. */
    fun newGame(language: CrosswordLanguage): CrosswordGame {
        val words = when (language) {
            CrosswordLanguage.GERMAN -> germanCrosswordWords
            CrosswordLanguage.ENGLISH -> englishCrosswordWords
        }
        return emptyGame(language, generateCrosswordPuzzle(words, random.nextLong()))
    }

    /** The same grid without any entered letters. */
    fun restart(game: CrosswordGame): CrosswordGame = emptyGame(game.language, game.puzzle)

    override fun apply(state: CrosswordGame, move: CrosswordMove): CrosswordGame = when (move) {
        is CrosswordMove.SelectCell -> selectCell(state, move.index)
        is CrosswordMove.TypeLetter -> typeLetter(state, move.letter)
        CrosswordMove.Backspace -> backspace(state)
        CrosswordMove.NextClue -> moveClue(state, 1)
        CrosswordMove.PreviousClue -> moveClue(state, -1)
        CrosswordMove.MarkMistakes -> markMistakes(state)
    }

    override fun isOver(state: CrosswordGame): Boolean = state.isSolved

    override fun score(state: CrosswordGame): Long = state.puzzle.letterCellCount.toLong()

    private fun emptyGame(language: CrosswordLanguage, puzzle: CrosswordPuzzle): CrosswordGame {
        val firstClue = puzzle.clues.minWithOrNull(displayOrder)
        return CrosswordGame(
            language = language,
            puzzle = puzzle,
            entries = List(puzzle.rows * puzzle.cols) { null },
            selectedCell = firstClue?.cells?.firstOrNull() ?: -1,
            direction = firstClue?.direction ?: CrosswordDirection.ACROSS,
        )
    }

    private fun selectCell(game: CrosswordGame, index: Int): CrosswordGame {
        if (game.isSolved || game.puzzle.solution.getOrNull(index) == null) return game

        val hasAcross = game.puzzle.hasClue(CrosswordDirection.ACROSS, index)
        val hasDown = game.puzzle.hasClue(CrosswordDirection.DOWN, index)
        val direction = when {
            index == game.selectedCell && hasAcross && hasDown ->
                if (game.direction == CrosswordDirection.ACROSS) CrosswordDirection.DOWN else CrosswordDirection.ACROSS
            game.direction == CrosswordDirection.ACROSS && !hasAcross -> CrosswordDirection.DOWN
            game.direction == CrosswordDirection.DOWN && !hasDown -> CrosswordDirection.ACROSS
            else -> game.direction
        }
        return game.copy(selectedCell = index, direction = direction)
    }

    private fun CrosswordPuzzle.hasClue(direction: CrosswordDirection, cell: Int): Boolean =
        clues.any { it.direction == direction && cell in it.cells }

    private fun typeLetter(game: CrosswordGame, letter: Char): CrosswordGame {
        if (game.isSolved || game.selectedCell < 0) return game

        val entries = game.entries.toMutableList()
        entries[game.selectedCell] = letter.uppercaseChar()

        val clueCells = game.currentClue?.cells ?: emptyList()
        val position = clueCells.indexOf(game.selectedCell)
        val nextCell = if (position >= 0 && position < clueCells.size - 1) clueCells[position + 1] else game.selectedCell

        val solution = game.puzzle.solution
        val solved = solution.indices.all { i -> solution[i] == null || entries[i] == solution[i] }
        return game.copy(
            entries = entries,
            selectedCell = if (solved) game.selectedCell else nextCell,
            wrongCells = emptySet(),
            isSolved = solved,
        )
    }

    private fun backspace(game: CrosswordGame): CrosswordGame {
        if (game.isSolved || game.selectedCell < 0) return game

        val entries = game.entries.toMutableList()
        if (entries[game.selectedCell] != null) {
            entries[game.selectedCell] = null
            return game.copy(entries = entries, wrongCells = emptySet())
        }
        // Cell already empty: step back within the word and clear that cell
        val clueCells = game.currentClue?.cells ?: return game
        val position = clueCells.indexOf(game.selectedCell)
        if (position <= 0) return game
        val previousCell = clueCells[position - 1]
        entries[previousCell] = null
        return game.copy(entries = entries, selectedCell = previousCell, wrongCells = emptySet())
    }

    private fun moveClue(game: CrosswordGame, offset: Int): CrosswordGame {
        val ordered = game.puzzle.clues.sortedWith(displayOrder)
        if (ordered.isEmpty()) return game
        val currentClue = game.currentClue
        val currentIndex = ordered.indexOfFirst { it == currentClue }
        val nextIndex = ((if (currentIndex < 0) 0 else currentIndex + offset) + ordered.size) % ordered.size
        val clue = ordered[nextIndex]
        // Jump to the first empty cell of the clue (or its start when complete)
        val target = clue.cells.firstOrNull { game.entries[it] == null } ?: clue.cells.first()
        return game.copy(selectedCell = target, direction = clue.direction)
    }

    private fun markMistakes(game: CrosswordGame): CrosswordGame {
        if (game.isSolved) return game
        val solution = game.puzzle.solution
        val wrong = solution.indices.filterTo(mutableSetOf()) { i ->
            game.entries[i] != null && game.entries[i] != solution[i]
        }
        return game.copy(wrongCells = wrong)
    }

    private companion object {
        /** All across clues, then all down clues. */
        val displayOrder = compareBy<CrosswordClue>({ it.direction }, { it.number })
    }
}
