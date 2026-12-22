package org.lerchenflo.schneaggchatv3mp.games.domain.game2048

import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.engine.ScoredGameRules
import kotlin.random.Random

const val DEFAULT_GRID_SIZE = 4

private const val TARGET_TILE = 2048

enum class MoveDirection {
    UP,
    DOWN,
    LEFT,
    RIGHT,
}

data class Game2048Game(
    /** [gridSize] rows of [gridSize] tiles, one after the other; 0 = empty. */
    val grid: List<Int> = List(DEFAULT_GRID_SIZE * DEFAULT_GRID_SIZE) { 0 },
    val gridSize: Int = DEFAULT_GRID_SIZE,
    val score: Int = 0,
    val bestTile: Int = 0,
    val hasReached2048: Boolean = false,
    val difficulty: GameDifficulty = GameDifficulty.MEDIUM,
    val isOver: Boolean = false,
)

class Game2048Engine(
    private val random: Random = Random.Default,
) : ScoredGameRules<Game2048Game, MoveDirection> {

    fun newGame(difficulty: GameDifficulty): Game2048Game {
        val size = gridSizeFor(difficulty)
        val emptyGrid = List(size * size) { 0 }
        val grid = withRandomTile(withRandomTile(emptyGrid, difficulty), difficulty)
        return Game2048Game(
            grid = grid,
            gridSize = size,
            bestTile = grid.max(),
            difficulty = difficulty,
        )
    }

    override fun apply(state: Game2048Game, move: MoveDirection): Game2048Game {
        if (state.isOver) return state
        val (movedGrid, addedScore) = slide(state.grid, state.gridSize, move)
        if (movedGrid == state.grid) return state

        val grid = withRandomTile(movedGrid, state.difficulty)
        val bestTile = grid.max()
        return state.copy(
            grid = grid,
            score = state.score + addedScore,
            bestTile = bestTile,
            hasReached2048 = state.hasReached2048 || bestTile >= TARGET_TILE,
            isOver = !hasMove(grid, state.gridSize),
        )
    }

    override fun isOver(state: Game2048Game): Boolean = state.isOver

    override fun score(state: Game2048Game): Long = state.score.toLong()

    /** Board size by difficulty: harder means a smaller, less forgiving board. */
    private fun gridSizeFor(difficulty: GameDifficulty): Int = when (difficulty) {
        GameDifficulty.LOW -> 4
        GameDifficulty.MEDIUM -> 3
        GameDifficulty.HIGH -> 2
    }

    private fun fourProbability(difficulty: GameDifficulty): Double = when (difficulty) {
        GameDifficulty.LOW -> 0.05
        GameDifficulty.MEDIUM -> 0.10
        GameDifficulty.HIGH -> 0.25
    }

    /** [grid] with a new tile on a random empty cell; unchanged when the grid is full. */
    private fun withRandomTile(grid: List<Int>, difficulty: GameDifficulty): List<Int> {
        val cell = grid.indices.filter { grid[it] == 0 }.randomOrNull(random) ?: return grid
        val tile = if (random.nextDouble() < fourProbability(difficulty)) 4 else 2
        return grid.toMutableList().also { it[cell] = tile }
    }

    /** The grid after sliding and merging every line towards [direction], and the points of the merges. */
    private fun slide(grid: List<Int>, size: Int, direction: MoveDirection): Pair<List<Int>, Int> {
        val result = MutableList(size * size) { 0 }
        var score = 0
        linesTowards(direction, size).forEach { cells ->
            val (merged, lineScore) = slideAndMergeLine(cells.map { grid[it] })
            cells.forEachIndexed { index, cell -> result[cell] = merged[index] }
            score += lineScore
        }
        return result to score
    }

    /** Cell indices of every row or column, each starting at the edge the tiles slide to. */
    private fun linesTowards(direction: MoveDirection, size: Int): List<List<Int>> {
        val rows = List(size) { row -> List(size) { col -> row * size + col } }
        val columns = List(size) { col -> List(size) { row -> row * size + col } }
        return when (direction) {
            MoveDirection.LEFT -> rows
            MoveDirection.RIGHT -> rows.map { it.reversed() }
            MoveDirection.UP -> columns
            MoveDirection.DOWN -> columns.map { it.reversed() }
        }
    }

    private fun slideAndMergeLine(line: List<Int>): Pair<List<Int>, Int> {
        val tiles = line.filter { it != 0 }
        val merged = mutableListOf<Int>()
        var score = 0
        var i = 0

        while (i < tiles.size) {
            if (i + 1 < tiles.size && tiles[i] == tiles[i + 1]) {
                val mergedTile = tiles[i] * 2
                merged.add(mergedTile)
                score += mergedTile
                i += 2
            } else {
                merged.add(tiles[i])
                i += 1
            }
        }

        return Pair(merged + List(line.size - merged.size) { 0 }, score)
    }

    /** An empty cell or two equal neighbours are left. */
    private fun hasMove(grid: List<Int>, size: Int): Boolean =
        grid.any { it == 0 } || grid.indices.any { cell ->
            val hasEqualRight = cell % size < size - 1 && grid[cell] == grid[cell + 1]
            val hasEqualBelow = cell + size < grid.size && grid[cell] == grid[cell + size]
            hasEqualRight || hasEqualBelow
        }
}
