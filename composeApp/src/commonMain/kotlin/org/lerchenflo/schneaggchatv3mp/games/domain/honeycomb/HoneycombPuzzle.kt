package org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb

import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty

/** Biggest area any level uses: the number rows offer 1..this. */
const val HONEYCOMB_MAX_AREA_SIZE = 5

/** How many colors the areas are painted with; touching areas never share one. */
const val HONEYCOMB_AREA_COLOR_COUNT = 4

/**
 * One honeycomb puzzle: a hexagon board of [radius], split into areas. An area of n cells holds
 * 1..n once each, and two touching cells never hold the same number.
 *
 * Lists are indexed by the cell index of [board] (or the area id for [areaColors]).
 *
 * @param areaOf area id of every cell (0 until the area count)
 * @param solution the one solution, a number per cell
 * @param givens the numbers shown from the start, 0 = empty
 * @param areaColors color slot (0 until [HONEYCOMB_AREA_COLOR_COUNT]) of every area
 */
data class HoneycombPuzzle(
    val radius: Int,
    val areaOf: List<Int>,
    val solution: List<Int>,
    val givens: List<Int>,
    val areaColors: List<Int>,
) {
    val board: HexBoard by lazy { HexBoard.hexagon(radius) }

    /** Cell indices of every area. */
    val areas: List<List<Int>> by lazy {
        List(areaColors.size) { area -> areaOf.indices.filter { areaOf[it] == area } }
    }

    fun areaSize(cell: Int): Int = areas[areaOf[cell]].size

    fun isGiven(cell: Int): Boolean = givens[cell] != 0
}

/** Board size, largest area and the share of numbers given for one difficulty. */
internal data class HoneycombLevel(
    val radius: Int,
    val maxAreaSize: Int,
    val minGivenShare: Double,
) {
    companion object {
        fun of(difficulty: GameDifficulty): HoneycombLevel = when (difficulty) {
            GameDifficulty.LOW -> HoneycombLevel(radius = 2, maxAreaSize = 4, minGivenShare = 0.45)
            GameDifficulty.MEDIUM -> HoneycombLevel(radius = 4, maxAreaSize = HONEYCOMB_MAX_AREA_SIZE, minGivenShare = 0.30)
            GameDifficulty.HIGH -> HoneycombLevel(radius = 5, maxAreaSize = HONEYCOMB_MAX_AREA_SIZE, minGivenShare = 0.0)
        }
    }
}
