package org.lerchenflo.schneaggchatv3mp.games.domain.crossword

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty

enum class CrosswordLanguage {
    ENGLISH,
    GERMAN
}

enum class CrosswordDirection {
    ACROSS,
    DOWN
}

@Serializable
data class CrosswordClue(
    val number: Int,
    val direction: CrosswordDirection,
    val text: String,
    /** Row-major cell indices of the answer, in word order. */
    val cells: List<Int>,
)

/**
 * Language-independent crossword puzzle, generated locally in criss-cross style
 * from the word list of its language (unused cells stay null like blocks).
 */
@Serializable
data class CrosswordPuzzle(
    val rows: Int,
    val cols: Int,
    /** Row-major solution letters (A-Z); null = block / unused cell. */
    val solution: List<Char?>,
    /** Row-major clue numbers; 0 = unnumbered cell. */
    val cellNumbers: List<Int>,
    val clues: List<CrosswordClue>,
    /** Attribution under the grid; only puzzles saved before the own English list have one. */
    val sourceInfo: String? = null,
)

/**
 * Leaderboard score: how many letters the grid takes to fill. Puzzles are drawn
 * at random and differ in size, so a denser grid is worth more; the solve time
 * breaks ties between equally sized ones.
 */
val CrosswordPuzzle.letterCellCount: Int
    get() = solution.count { it != null }

/** The leaderboard difficulty encodes the puzzle language (LOW = German, HIGH = English). */
val CrosswordLanguage.leaderboardDifficulty: GameDifficulty
    get() = when (this) {
        CrosswordLanguage.GERMAN -> GameDifficulty.LOW
        CrosswordLanguage.ENGLISH -> GameDifficulty.HIGH
    }

/** One puzzle being solved: the grid, the letters entered so far and the cursor. */
data class CrosswordGame(
    val language: CrosswordLanguage,
    val puzzle: CrosswordPuzzle,
    /** Row-major user letters; null = empty (and always null on block cells). */
    val entries: List<Char?>,
    val selectedCell: Int,
    val direction: CrosswordDirection,
    /** Cells marked wrong by the last "check" — cleared again on the next input. */
    val wrongCells: Set<Int> = emptySet(),
    val isSolved: Boolean = false,
) {
    /** The clue containing the selected cell in the active direction. */
    val currentClue: CrosswordClue?
        get() {
            if (selectedCell < 0) return null
            return puzzle.clues.firstOrNull { it.direction == direction && selectedCell in it.cells }
                ?: puzzle.clues.firstOrNull { selectedCell in it.cells }
        }
}
