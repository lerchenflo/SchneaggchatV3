package org.lerchenflo.schneaggchatv3mp.games.domain.live

/** The vents of one sign are connected. */
private val VENT_SIGNS = listOf('V', 'W')

/** The own impostor is inside the vent on [tile]; at [until] a random other one of its group lets them out. */
data class SaltHiding(val tile: Int, val until: Long)

fun Maze.vents(): Set<Int> = VENT_SIGNS.flatMap { tilesWith(it) }.toSet()

fun Maze.placeOf(tile: Int) = MazePosition((tile % columns).toFloat(), (tile / columns).toFloat())

/** Every vent somebody can come out of who went in at [tile], that one too. */
fun Maze.ventsConnectedTo(tile: Int): Set<Int> = VENT_SIGNS.map { tilesWith(it) }.firstOrNull { tile in it }.orEmpty().toSet()
