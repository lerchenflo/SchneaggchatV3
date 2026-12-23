package org.lerchenflo.schneaggchatv3mp.games.domain.live

/** The part of the farm around the bell, the others have the number of their station. */
const val SALT_YARD = 0

private const val BELL = 'B'

/** What the map of the farm is made of. */
class SaltFarm(val map: Maze) {
    /** Every tile somebody can walk on, to the station or the bell that is the nearest one on foot. */
    val areas: Map<Int, Int> = nearestOnFoot()

    /** Every area to the tile of its station or bell. */
    val middles: Map<Int, Int> = map.rows.joinToString("").mapIndexedNotNull { tile, sign -> areaOf(sign)?.let { it to tile } }.toMap()

    private val wallGroups: List<Set<Int>> = map.tilesWith(Maze.WALL).inGroups()

    /** Blocks of wall that stand alone in a room. */
    val furniture: List<Set<Int>> = wallGroups.filter { group -> group.none(::isAtEdge) }

    val walls: Set<Int> = wallGroups.filter { group -> group.any(::isAtEdge) }.flatten().toSet()

    /** The area a piece of [furniture] stands in. */
    fun areaAround(piece: Set<Int>): Int = piece.flatMap(::neighboursOf).firstNotNullOfOrNull(areas::get) ?: SALT_YARD

    private fun areaOf(sign: Char): Int? = if (sign == BELL) SALT_YARD else sign.digitToIntOrNull()

    private fun nearestOnFoot(): Map<Int, Int> {
        val found = map.rows.joinToString("").mapIndexedNotNull { tile, sign -> areaOf(sign)?.let { tile to it } }.toMap(mutableMapOf())
        val open = ArrayDeque(found.keys)
        while (open.isNotEmpty()) {
            val tile = open.removeFirst()
            neighboursOf(tile).filter { it !in found && !isWall(it) }.forEach {
                found[it] = found.getValue(tile)
                open.addLast(it)
            }
        }
        return found
    }

    private fun Set<Int>.inGroups(): List<Set<Int>> {
        val left = toMutableSet()
        return buildList {
            while (left.isNotEmpty()) {
                val group = mutableSetOf<Int>()
                val open = ArrayDeque(listOf(left.first()))
                while (open.isNotEmpty()) {
                    val tile = open.removeFirst()
                    if (!left.remove(tile)) continue
                    group += tile
                    open += neighboursOf(tile).filter { it in left }
                }
                add(group)
            }
        }
    }

    private fun isWall(tile: Int) = map.isWall(column = tile % map.columns, row = tile / map.columns)

    private fun isAtEdge(tile: Int): Boolean = neighboursOf(tile).size < 4

    private fun neighboursOf(tile: Int): List<Int> = buildList {
        if (tile % map.columns > 0) add(tile - 1)
        if (tile % map.columns < map.columns - 1) add(tile + 1)
        if (tile >= map.columns) add(tile - map.columns)
        if (tile + map.columns < map.rows.size * map.columns) add(tile + map.columns)
    }
}
