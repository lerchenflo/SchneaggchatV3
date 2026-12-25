package org.lerchenflo.schneaggchatv3mp.games.domain.crossword

import org.lerchenflo.schneaggchatv3mp.games.domain.engine.ScoredGameRules
import kotlin.random.Random

sealed interface CrosswordMove {
    /**
     * Selects a cell; selecting the current one again turns the direction. A cell with clues selects
     * the word of its clue, and the other one when it is selected again.
     */
    data class SelectCell(val index: Int) : CrosswordMove
    data class SelectClue(val clue: CrosswordClue) : CrosswordMove
    data class TypeLetter(val letter: Char) : CrosswordMove
    data object Backspace : CrosswordMove
    data object NextClue : CrosswordMove
    data object PreviousClue : CrosswordMove
    data object MarkMistakes : CrosswordMove
}

class CrosswordEngine(
    private val random: Random = Random.Default,
) : ScoredGameRules<CrosswordGame, CrosswordMove> {

    /** A fresh random puzzle, there is no limit on how many can be played. Slow, see [generateCrosswordPuzzle]. */
    fun newGame(language: CrosswordLanguage): CrosswordGame {
        val words = when (language) {
            CrosswordLanguage.GERMAN -> germanCrosswordWords
            CrosswordLanguage.ENGLISH -> englishCrosswordWords
        }
        return emptyGame(language, generateCrosswordPuzzle(words, random.nextLong()))
    }

    /** The same grid without any entered letters. */
    fun restart(game: CrosswordGame): CrosswordGame = emptyGame(game.language, game.puzzle)

    override fun apply(state: CrosswordGame, move: CrosswordMove): CrosswordGame = when {
        state.isSolved || state.selectedCell < 0 -> state
        else -> applyWhilePlaying(state, move).let { new ->
            // Only a backspace right after the jump goes back
            if (new.cursorBeforeJump == state.cursorBeforeJump) new.copy(cursorBeforeJump = null) else new
        }
    }

    override fun isOver(state: CrosswordGame): Boolean = state.isSolved

    override fun score(state: CrosswordGame): Long = state.puzzle.letterCellCount.toLong()

    private fun applyWhilePlaying(game: CrosswordGame, move: CrosswordMove): CrosswordGame = when (move) {
        is CrosswordMove.SelectCell -> if (game.puzzle.solution.getOrNull(move.index) == null) selectClueCell(game, move.index) else selectLetterCell(game, move.index)
        is CrosswordMove.SelectClue -> selectClue(game, move.clue)
        is CrosswordMove.TypeLetter -> typeLetter(game, move.letter.uppercaseChar())
        CrosswordMove.Backspace -> backspace(game)
        CrosswordMove.NextClue -> selectClue(game, nextClue(game, 1))
        CrosswordMove.PreviousClue -> selectClue(game, nextClue(game, -1))
        CrosswordMove.MarkMistakes -> markMistakes(game)
    }

    private fun emptyGame(language: CrosswordLanguage, puzzle: CrosswordPuzzle): CrosswordGame {
        val firstClue = puzzle.clues.firstOrNull()
        return CrosswordGame(
            language = language,
            puzzle = puzzle,
            entries = List(puzzle.rows * puzzle.cols) { null },
            selectedCell = firstClue?.cells?.firstOrNull() ?: -1,
            direction = firstClue?.direction ?: CrosswordDirection.ACROSS,
        )
    }

    private fun selectLetterCell(game: CrosswordGame, index: Int): CrosswordGame {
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

    private fun selectClueCell(game: CrosswordGame, index: Int): CrosswordGame {
        val clues = game.puzzle.clues.filter { it.clueCell == index }
        val clue = clues.getOrNull((clues.indexOf(game.currentClue) + 1) % clues.size.coerceAtLeast(1)) ?: return game
        return selectClue(game, clue)
    }

    /** Goes to the first empty cell of the word, to its first one when there is none. */
    private fun selectClue(game: CrosswordGame, clue: CrosswordClue): CrosswordGame {
        val cell = clue.cells.firstOrNull { game.entries[it] == null } ?: clue.cells.first()
        return game.copy(selectedCell = cell, direction = clue.direction)
    }

    /** The next one with something left to fill in; simply the next one when all are filled. */
    private fun nextClue(game: CrosswordGame, step: Int): CrosswordClue {
        val clues = game.puzzle.clues
        val current = clues.indexOf(game.currentClue)
        val others = (1 until clues.size).map { distance -> clues[(current + step * distance).mod(clues.size)] }
        return others.firstOrNull { !game.isFilled(it) } ?: others.firstOrNull() ?: clues.first()
    }

    private fun typeLetter(game: CrosswordGame, letter: Char): CrosswordGame {
        val clue = game.currentClue ?: return game
        val wasEmpty = game.entries[game.selectedCell] == null
        val entries = game.entries.toMutableList().also { it[game.selectedCell] = letter }
        val typed = game.copy(entries = entries, wrongCells = emptySet())

        val solution = game.puzzle.solution
        if (solution.indices.all { solution[it] == null || entries[it] == solution[it] }) return typed.copy(isSolved = true)
        return if (wasEmpty) goOnAfterFilling(typed, clue) else goOnAfterOverwriting(typed, clue)
    }

    /** Letters that are there already are skipped, and after the last one of a word comes the next word. */
    private fun goOnAfterFilling(game: CrosswordGame, clue: CrosswordClue): CrosswordGame {
        val emptyCells = clue.cells.filter { game.entries[it] == null }
        val nextCell = emptyCells.firstOrNull { clue.cells.indexOf(it) > clue.cells.indexOf(game.selectedCell) } ?: emptyCells.firstOrNull()
        if (nextCell != null) return game.copy(selectedCell = nextCell)

        val next = nextClue(game, 1)
        if (game.isFilled(next)) return game
        return selectClue(game, next).copy(cursorBeforeJump = CrosswordCursor(game.selectedCell, game.direction))
    }

    private fun goOnAfterOverwriting(game: CrosswordGame, clue: CrosswordClue): CrosswordGame {
        val nextCell = clue.cells.getOrNull(clue.cells.indexOf(game.selectedCell) + 1) ?: game.selectedCell
        return game.copy(selectedCell = nextCell)
    }

    private fun backspace(game: CrosswordGame): CrosswordGame {
        val clue = game.currentClue ?: return game
        val cursor = when {
            game.entries[game.selectedCell] != null -> CrosswordCursor(game.selectedCell, game.direction)
            game.cursorBeforeJump != null -> game.cursorBeforeJump
            else -> clue.cells.getOrNull(clue.cells.indexOf(game.selectedCell) - 1)?.let { CrosswordCursor(it, game.direction) }
        } ?: return game
        return game.copy(
            entries = game.entries.toMutableList().also { it[cursor.cell] = null },
            selectedCell = cursor.cell,
            direction = cursor.direction,
            wrongCells = emptySet(),
        )
    }

    private fun markMistakes(game: CrosswordGame): CrosswordGame {
        val solution = game.puzzle.solution
        val wrong = solution.indices.filterTo(mutableSetOf()) { i -> game.entries[i] != null && game.entries[i] != solution[i] }
        return game.copy(wrongCells = wrong)
    }
}
