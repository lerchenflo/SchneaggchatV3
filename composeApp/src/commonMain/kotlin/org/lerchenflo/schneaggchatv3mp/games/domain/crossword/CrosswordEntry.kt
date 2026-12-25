package org.lerchenflo.schneaggchatv3mp.games.domain.crossword

/** Where a long word of a clue may be split, e.g. `"Erwach|sene Frau"`. */
private const val SPLIT_MARK = '|'
private const val SOFT_HYPHEN = '\u00AD'

/** Longer clues can't be read in a cell of the grid. */
private const val MAX_CELL_TEXT_LENGTH = 34

/**
 * A word (A-Z only, Ä is AE) and its clue. [clueWithMarks] may contain [SPLIT_MARK]s; a clue that is
 * too long for a cell can bring a [shortClue].
 */
class CrosswordEntry(
    val word: String,
    private val clueWithMarks: String,
    private val shortClue: String? = null,
) {
    val clue: String get() = clueWithMarks.filter { it != SPLIT_MARK }

    /** With soft hyphens where it may be split. Null when the clue is only readable outside of the grid. */
    val cellText: String?
        get() = (shortClue ?: clueWithMarks)
            .takeIf { text -> text.count { it != SPLIT_MARK } <= MAX_CELL_TEXT_LENGTH }
            ?.replace(SPLIT_MARK, SOFT_HYPHEN)
}
