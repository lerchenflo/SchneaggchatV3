package org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb

import org.lerchenflo.schneaggchatv3mp.games.domain.SplitMix64
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HoneycombSolver.Companion.DEAD_END
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HoneycombSolver.Companion.NO_EMPTY_CELL

/**
 * Backtracking solver for one board split into areas. Values are a number per cell, 0 = empty.
 * Candidates are bitmasks (bit n set = number n still possible).
 */
internal class HoneycombSolver(
    private val board: HexBoard,
    private val areaOf: IntArray,
    private val areas: List<IntArray>,
) {

    /** Numbers [cell] could still take: 1..area size, minus its area mates and its neighbours. */
    fun candidates(values: IntArray, cell: Int): Int {
        var mask = fullMask(areas[areaOf[cell]].size)
        for (mate in areas[areaOf[cell]]) if (mate != cell) mask = mask and (1 shl values[mate]).inv()
        for (neighbour in board.neighbours[cell]) mask = mask and (1 shl values[neighbour]).inv()
        return mask
    }

    /**
     * Counts solutions up to [limit] (2 is enough to tell "exactly one"). [values] is not changed.
     * Gives up after [stepBudget] search steps and then returns [limit], so an unclear case counts
     * as "not unique".
     */
    fun countSolutions(values: IntArray, limit: Int = 2, stepBudget: Int = DEFAULT_STEP_BUDGET): Int {
        val budget = StepBudget(stepBudget)
        val found = search(values.copyOf(), limit, random = null, budget) {}
        return if (budget.exhausted) limit else found
    }

    /** One solution, with the number order shuffled by [random]; null when there is none or the budget ran out. */
    fun solve(values: IntArray, random: SplitMix64? = null, stepBudget: Int = DEFAULT_STEP_BUDGET): IntArray? {
        var solution: IntArray? = null
        search(values.copyOf(), limit = 1, random = random, StepBudget(stepBudget)) { solution = it }
        return solution
    }

    private class StepBudget(var left: Int) {
        val exhausted: Boolean get() = left < 0
    }

    private fun search(
        values: IntArray,
        limit: Int,
        random: SplitMix64?,
        budget: StepBudget,
        onSolution: (IntArray) -> Unit,
    ): Int {
        if (--budget.left < 0) return 0
        val cell = mostConstrainedEmptyCell(values)
        if (cell == NO_EMPTY_CELL) {
            onSolution(values.copyOf())
            return 1
        }
        if (cell == DEAD_END || !everyAreaCanBeFilled(values)) return 0

        val numbers = numbersOf(candidates(values, cell)).toMutableList()
        random?.shuffle(numbers)
        var found = 0
        for (number in numbers) {
            values[cell] = number
            found += search(values, limit - found, random, budget, onSolution)
            values[cell] = 0
            if (found >= limit || budget.exhausted) break
        }
        return found
    }

    /** The empty cell with the fewest candidates, [DEAD_END] when one has none, [NO_EMPTY_CELL] when all are filled. */
    private fun mostConstrainedEmptyCell(values: IntArray): Int {
        var best = NO_EMPTY_CELL
        var bestCount = Int.MAX_VALUE
        for (cell in values.indices) {
            if (values[cell] != 0) continue
            val count = candidates(values, cell).countOneBits()
            if (count == 0) return DEAD_END
            if (count < bestCount) {
                best = cell
                bestCount = count
                if (count == 1) break
            }
        }
        return best
    }

    /** Every number an area still misses must fit in at least one of its empty cells. */
    private fun everyAreaCanBeFilled(values: IntArray): Boolean = areas.all { area ->
        var missing = fullMask(area.size)
        var possible = 0
        for (cell in area) {
            if (values[cell] != 0) missing = missing and (1 shl values[cell]).inv()
            else possible = possible or candidates(values, cell)
        }
        missing and possible == missing
    }

    companion object {
        private const val NO_EMPTY_CELL = -1
        private const val DEAD_END = -2
        private const val DEFAULT_STEP_BUDGET = 50_000

        /** Bits 1..[size] set. */
        fun fullMask(size: Int): Int = ((1 shl (size + 1)) - 1) and 1.inv()

        fun numbersOf(mask: Int): List<Int> = (1..HONEYCOMB_MAX_AREA_SIZE).filter { mask and (1 shl it) != 0 }

        fun of(puzzle: HoneycombPuzzle): HoneycombSolver = HoneycombSolver(
            board = puzzle.board,
            areaOf = puzzle.areaOf.toIntArray(),
            areas = puzzle.areas.map { it.toIntArray() },
        )
    }
}
