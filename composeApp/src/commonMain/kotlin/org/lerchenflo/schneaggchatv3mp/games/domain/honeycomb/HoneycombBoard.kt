package org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb

/** Every hint adds this much to the final time. */
const val HONEYCOMB_HINT_PENALTY_MILLIS = 30_000L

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

    /** The [cells] that take [number] as a note: empty ones whose area is large enough. */
    fun cellsForNote(cells: Set<Int>, number: Int): Set<Int> =
        cells.filterTo(mutableSetOf()) { numbers[it] == 0 && number in 1..puzzle.areaSize(it) }

    /** Switches [number] as a "maybe" note of [cells]; it leaves their "not here" notes. */
    fun toggleMaybe(cells: Set<Int>, number: Int): HoneycombBoard {
        val targets = cellsForNote(cells, number)
        return copy(
            maybeNotes = maybeNotes.toggleNote(targets, number),
            notHereNotes = notHereNotes.withoutNote(targets, number),
        )
    }

    /** Switches [number] as a "not here" note of [cells]; it leaves their "maybe" notes. */
    fun toggleNotHere(cells: Set<Int>, number: Int): HoneycombBoard {
        val targets = cellsForNote(cells, number)
        return copy(
            notHereNotes = notHereNotes.toggleNote(targets, number),
            maybeNotes = maybeNotes.withoutNote(targets, number),
        )
    }

    /** Empties [cells]: their numbers and both kinds of notes. Locked cells stay. */
    fun clearCells(cells: Set<Int>): HoneycombBoard {
        val targets = cells.filterNotTo(mutableSetOf()) { isLocked(it) }
        return copy(
            numbers = numbers.mapCells(targets) { 0 },
            maybeNotes = maybeNotes.mapCells(targets) { 0 },
            notHereNotes = notHereNotes.mapCells(targets) { 0 },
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

private fun List<Int>.mapCells(cells: Set<Int>, change: (Int) -> Int): List<Int> =
    mapIndexed { cell, value -> if (cell in cells) change(value) else value }

/** Whether every one of [cells] has the note [number]; false without cells. */
fun List<Int>.allHaveNote(cells: Set<Int>, number: Int): Boolean =
    cells.isNotEmpty() && cells.all { this[it] and (1 shl number) != 0 }

/** Sets the note in all [cells], also when only some have it; removes it once all of them have it. */
private fun List<Int>.toggleNote(cells: Set<Int>, number: Int): List<Int> =
    if (allHaveNote(cells, number)) withoutNote(cells, number) else mapCells(cells) { it or (1 shl number) }

private fun List<Int>.withoutNote(cells: Set<Int>, number: Int): List<Int> =
    mapCells(cells) { it and (1 shl number).inv() }
