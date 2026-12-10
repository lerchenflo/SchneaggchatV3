package org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb

/** One honeycomb cell in axial coordinates (pointy-top hexes: q runs right, r runs down-right). */
data class HexCell(val q: Int, val r: Int) {
    /** Third cube coordinate; q + r + s is always 0. */
    val s: Int get() = -q - r
}

/** The six axial directions, clockwise from the right. */
private val HEX_DIRECTIONS = listOf(
    HexCell(1, 0), HexCell(1, -1), HexCell(0, -1),
    HexCell(-1, 0), HexCell(-1, 1), HexCell(0, 1),
)

/** The six touching positions, clockwise from the right; may lie off the board. */
fun HexCell.neighbourPositions(): List<HexCell> = HEX_DIRECTIONS.map { HexCell(q + it.q, r + it.r) }

/**
 * A hexagon-shaped honeycomb board. Cells are addressed by their index in [cells]; [neighbours]
 * holds the indices of the touching cells of every cell.
 */
class HexBoard private constructor(val radius: Int, val cells: List<HexCell>) {

    private val indexByCell: Map<HexCell, Int> = cells.withIndex().associate { (index, cell) -> cell to index }

    val neighbours: List<IntArray> = cells.map { cell ->
        cell.neighbourPositions().mapNotNull { indexOf(it) }.toIntArray()
    }

    val size: Int get() = cells.size

    fun indexOf(cell: HexCell): Int? = indexByCell[cell]

    fun touches(first: Int, second: Int): Boolean = second in neighbours[first]

    companion object {
        /** All cells within [radius] steps of the centre, row by row from the top. */
        fun hexagon(radius: Int): HexBoard {
            val cells = buildList {
                for (r in -radius..radius) {
                    for (q in -radius..radius) {
                        val cell = HexCell(q, r)
                        if (maxOf(kotlin.math.abs(q), kotlin.math.abs(r), kotlin.math.abs(cell.s)) <= radius) add(cell)
                    }
                }
            }
            return HexBoard(radius, cells)
        }
    }
}
