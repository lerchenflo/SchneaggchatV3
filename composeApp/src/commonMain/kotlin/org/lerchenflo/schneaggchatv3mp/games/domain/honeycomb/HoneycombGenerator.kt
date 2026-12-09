package org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb

import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.SplitMix64
import kotlin.math.ceil

/**
 * Builds random honeycomb puzzles with exactly one solution. Pure and deterministic for one seed;
 * slow enough on the hard level that callers run it off the main thread.
 */
class HoneycombGenerator(private val random: SplitMix64) {

    fun generate(difficulty: GameDifficulty): HoneycombPuzzle {
        val level = HoneycombLevel.of(difficulty)
        val board = HexBoard.hexagon(level.radius)
        repeat(MAX_ATTEMPTS) {
            tryGenerate(board, level)?.let { return it }
        }
        error("No honeycomb puzzle after $MAX_ATTEMPTS attempts (radius ${level.radius})")
    }

    /** One split, fill and dig; null when the split can't be colored or filled. */
    private fun tryGenerate(board: HexBoard, level: HoneycombLevel): HoneycombPuzzle? {
        val areaOf = splitIntoAreas(board, level.maxAreaSize)
        val areas = areaCells(areaOf)
        val colors = colorAreas(board, areaOf, areas.size) ?: return null
        val solver = HoneycombSolver(board, areaOf, areas)
        // A split that can't be filled is usually found fast; a small budget skips the slow ones
        val solution = solver.solve(IntArray(board.size), random, FILL_STEP_BUDGET) ?: return null
        val givens = removeGivens(solver, solution, level.minGivenShare)
        return HoneycombPuzzle(
            radius = level.radius,
            areaOf = areaOf.toList(),
            solution = solution.toList(),
            givens = givens.toList(),
            areaColors = colors.toList(),
        )
    }

    /** Grows areas from random start cells, then folds single cells into a touching area with room. */
    private fun splitIntoAreas(board: HexBoard, maxAreaSize: Int): IntArray {
        val areaOf = IntArray(board.size) { NO_AREA }
        var areaCount = 0
        for (start in shuffledIndices(board.size)) {
            if (areaOf[start] != NO_AREA) continue
            growArea(board, areaOf, start, areaCount, targetAreaSize(maxAreaSize))
            areaCount++
        }
        mergeSingleCells(board, areaOf, maxAreaSize)
        return compactAreaIds(areaOf)
    }

    private fun growArea(board: HexBoard, areaOf: IntArray, start: Int, area: Int, targetSize: Int) {
        val members = mutableListOf(start)
        areaOf[start] = area
        while (members.size < targetSize) {
            val frontier = members.flatMap { board.neighbours[it].asList() }.filter { areaOf[it] == NO_AREA }.distinct()
            if (frontier.isEmpty()) return
            val next = frontier[random.nextInt(frontier.size)]
            areaOf[next] = area
            members += next
        }
    }

    /**
     * 1..[maxAreaSize], the largest of three draws: many small areas make most splits impossible to
     * fill, so big areas are common and single cells rare.
     */
    private fun targetAreaSize(maxAreaSize: Int): Int =
        maxOf(randomAreaSize(maxAreaSize), randomAreaSize(maxAreaSize), randomAreaSize(maxAreaSize))

    private fun randomAreaSize(maxAreaSize: Int): Int = random.nextInt(1, maxAreaSize + 1)

    private fun mergeSingleCells(board: HexBoard, areaOf: IntArray, maxAreaSize: Int) {
        val sizes = areaOf.toList().groupingBy { it }.eachCount().toMutableMap()
        for (cell in areaOf.indices) {
            if (sizes[areaOf[cell]] != 1) continue
            val target = board.neighbours[cell]
                .map { areaOf[it] }
                .filter { sizes.getValue(it) < maxAreaSize }
                .minByOrNull { sizes.getValue(it) }
                ?: continue
            sizes.remove(areaOf[cell])
            areaOf[cell] = target
            sizes[target] = sizes.getValue(target) + 1
        }
    }

    /** Renumbers the area ids to 0 until the area count, in cell order. */
    private fun compactAreaIds(areaOf: IntArray): IntArray {
        val newIds = mutableMapOf<Int, Int>()
        return IntArray(areaOf.size) { cell -> newIds.getOrPut(areaOf[cell]) { newIds.size } }
    }

    private fun areaCells(areaOf: IntArray): List<IntArray> {
        val areaCount = (areaOf.maxOrNull() ?: -1) + 1
        return List(areaCount) { area -> areaOf.indices.filter { areaOf[it] == area }.toIntArray() }
    }

    /**
     * Colors the areas so touching ones differ (DSatur: the area with the most differently colored
     * neighbours goes next). Null when [HONEYCOMB_AREA_COLOR_COUNT] colors are not enough.
     */
    private fun colorAreas(board: HexBoard, areaOf: IntArray, areaCount: Int): IntArray? {
        val touching = List(areaCount) { mutableSetOf<Int>() }
        for (cell in areaOf.indices) {
            for (neighbour in board.neighbours[cell]) {
                if (areaOf[neighbour] != areaOf[cell]) touching[areaOf[cell]] += areaOf[neighbour]
            }
        }
        val colors = IntArray(areaCount) { NO_COLOR }
        repeat(areaCount) {
            val area = (0 until areaCount)
                .filter { colors[it] == NO_COLOR }
                .maxWith(compareBy<Int>({ a -> touching[a].map { colors[it] }.filter { it != NO_COLOR }.toSet().size }, { touching[it].size }))
            val used = touching[area].map { colors[it] }.toSet()
            colors[area] = (0 until HONEYCOMB_AREA_COLOR_COUNT).firstOrNull { it !in used } ?: return null
        }
        return colors
    }

    /** Empties cells in random order while the puzzle keeps exactly one solution and enough numbers stay. */
    private fun removeGivens(solver: HoneycombSolver, solution: IntArray, minGivenShare: Double): IntArray {
        val givens = solution.copyOf()
        val minGivens = ceil(solution.size * minGivenShare).toInt()
        var givenCount = solution.size
        for (cell in shuffledIndices(solution.size)) {
            if (givenCount <= minGivens) break
            givens[cell] = 0
            if (solver.countSolutions(givens) == 1) givenCount-- else givens[cell] = solution[cell]
        }
        return givens
    }

    private fun shuffledIndices(size: Int): List<Int> = (0 until size).toMutableList().also { random.shuffle(it) }

    private companion object {
        const val MAX_ATTEMPTS = 200
        const val FILL_STEP_BUDGET = 5_000
        const val NO_AREA = -1
        const val NO_COLOR = -1
    }
}
