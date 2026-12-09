package org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb

/**
 * What the player has filled in on one puzzle. Immutable: every change returns a new board, so a
 * list of boards is the undo history.
 *
 * Lists are indexed by cell. Notes are bitmasks (bit n = number n): [maybeNotes] are candidates
 * the player considers, [notHereNotes] numbers the player ruled out. A number is never in both.
 *
 * @param numbers the number in every cell, givens included; 0 = empty
 * @param hintedCells cells filled by a hint; locked like the givens
 */
data class HoneycombBoard(
    val puzzle: HoneycombPuzzle,
    val numbers: List<Int> = puzzle.givens,
    val maybeNotes: List<Int> = List(puzzle.givens.size) { 0 },
    val notHereNotes: List<Int> = List(puzzle.givens.size) { 0 },
    val hintedCells: Set<Int> = emptySet(),
) {
    /** Filled cells that share their number with an area mate or a touching cell. */
    val conflicts: Set<Int> by lazy { findConflicts() }

    val isSolved: Boolean get() = numbers == puzzle.solution

    fun isLocked(cell: Int): Boolean = puzzle.isGiven(cell) || cell in hintedCells

    /** Puts [number] into [cell]; the same number again empties it. */
    fun enterNumber(cell: Int, number: Int): HoneycombBoard {
        if (isLocked(cell) || number !in 1..puzzle.areaSize(cell)) return this
        val newNumber = if (numbers[cell] == number) 0 else number
        return copy(numbers = numbers.replace(cell, newNumber))
    }

    /** Switches [number] as a "maybe" note of [cell]; it leaves the "not here" notes. */
    fun toggleMaybe(cell: Int, number: Int): HoneycombBoard {
        if (isLocked(cell) || number !in 1..puzzle.areaSize(cell)) return this
        val bit = 1 shl number
        return copy(
            maybeNotes = maybeNotes.replace(cell, maybeNotes[cell] xor bit),
            notHereNotes = notHereNotes.replace(cell, notHereNotes[cell] and bit.inv()),
        )
    }

    /** Switches [number] as a "not here" note of [cell]; it leaves the "maybe" notes. */
    fun toggleNotHere(cell: Int, number: Int): HoneycombBoard {
        if (isLocked(cell) || number !in 1..puzzle.areaSize(cell)) return this
        val bit = 1 shl number
        return copy(
            notHereNotes = notHereNotes.replace(cell, notHereNotes[cell] xor bit),
            maybeNotes = maybeNotes.replace(cell, maybeNotes[cell] and bit.inv()),
        )
    }

    /** Empties [cell]: its number and both kinds of notes. */
    fun clearCell(cell: Int): HoneycombBoard {
        if (isLocked(cell)) return this
        return copy(
            numbers = numbers.replace(cell, 0),
            maybeNotes = maybeNotes.replace(cell, 0),
            notHereNotes = notHereNotes.replace(cell, 0),
        )
    }

    /**
     * The cell a hint should fill: [preferred] when it is open or wrong, else the first wrong cell,
     * else the empty cell with the fewest possible numbers (the most obvious next step).
     * Null when nothing is left to fill.
     */
    fun hintCell(preferred: Int?): Int? {
        if (preferred != null && !isLocked(preferred) && numbers[preferred] != puzzle.solution[preferred]) return preferred
        numbers.indices.firstOrNull { numbers[it] != 0 && numbers[it] != puzzle.solution[it] }?.let { return it }
        val solver = HoneycombSolver.of(puzzle)
        val current = numbers.toIntArray()
        return numbers.indices
            .filter { numbers[it] == 0 }
            .minByOrNull { solver.candidates(current, it).countOneBits() }
    }

    /** Fills [cell] with its solution number and locks it. */
    fun revealCell(cell: Int): HoneycombBoard = copy(
        numbers = numbers.replace(cell, puzzle.solution[cell]),
        hintedCells = hintedCells + cell,
    )

    private fun findConflicts(): Set<Int> = numbers.indices.filter { cell ->
        val number = numbers[cell]
        number != 0 && (
            puzzle.areas[puzzle.areaOf[cell]].any { mate -> mate != cell && numbers[mate] == number } ||
                puzzle.board.neighbours[cell].any { neighbour -> numbers[neighbour] == number }
            )
    }.toSet()
}

private fun List<Int>.replace(index: Int, value: Int): List<Int> = toMutableList().also { it[index] = value }
