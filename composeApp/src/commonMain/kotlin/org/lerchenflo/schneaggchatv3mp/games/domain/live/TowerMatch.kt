package org.lerchenflo.schneaggchatv3mp.games.domain.live

import kotlin.math.floor

/** Width of the field; every x is the left edge in the same units. */
const val TOWER_FIELD_WIDTH = 300f

/** [userId] null: the ground. */
data class TowerBlock(val userId: String?, val x: Float, val width: Float, val isPerfect: Boolean)

/** The bar over the tower that [userId] has to let go. [turn] counts over the whole match. */
data class TowerBar(val turn: Int, val userId: String, val width: Float, val speed: Float, val fromRight: Boolean, val startsAt: Long, val endsAt: Long) {

    /** Where the bar is, [slideMillis] after it started. The server counts the same way. */
    fun xAt(slideMillis: Long): Float {
        val travel = TOWER_FIELD_WIDTH - width
        val way = wayAt(slideMillis).let { if (it <= travel) it else 2 * travel - it }
        return if (fromRight) travel - way else way
    }

    fun isHeadingLeftAt(slideMillis: Long): Boolean = (wayAt(slideMillis) <= TOWER_FIELD_WIDTH - width) == fromRight

    /** When the bar was at [x] the last time before [slideMillis]. Null when it has not been there yet. */
    fun lastTimeAt(x: Float, slideMillis: Long): Long? {
        val travel = TOWER_FIELD_WIDTH - width
        val wayAndBack = 2.0 * travel
        val driven = speed.toDouble() * slideMillis / 1000
        val way = if (fromRight) travel - x else x
        return listOf(way.toDouble(), wayAndBack - way)
            .map { it + floor((driven - it) / wayAndBack) * wayAndBack }
            .filter { it >= 0 }
            .maxOrNull()
            ?.let { (it / speed * 1000).toLong() }
    }

    /** Of the way there and back. */
    private fun wayAt(slideMillis: Long): Float {
        val wayAndBack = 2.0 * (TOWER_FIELD_WIDTH - width)
        return (speed.toDouble() * slideMillis.coerceAtLeast(0) / 1000 % wayAndBack).toFloat()
    }
}

/** A bar that was let go at [x]; what of it hung over is not in the tower. */
data class TowerDropped(val turn: Int, val userId: String, val x: Float, val width: Float)

/** [userId] knocked the tower over, [isTooSlow] by not letting go in time. */
data class TowerFall(val userId: String, val height: Int, val isTooSlow: Boolean, val nextAt: Long?)

data class TowerStanding(val userId: String, val place: Int, val falls: Int, val perfects: Int, val blocks: Int)

/** Let go the bar of [turn], [slideMillis] after it started. */
data class TowerDrop(val turn: Int, val slideMillis: Long) : LiveMove

/** Stack Tower online: all build the same tower, one block each in turn. Whoever misses gets the blame. */
data class TowerMatch(
    val tower: Int = 1,
    /** The match ends when this many have fallen. */
    val towers: Int = 1,
    /** Who builds after whom, the same for the whole match. */
    val order: List<String> = emptyList(),
    /** From the ground up. */
    val blocks: List<TowerBlock> = emptyList(),
    /** Null while everybody looks at the fallen tower. */
    val bar: TowerBar? = null,
    val lastDropped: TowerDropped? = null,
    val fall: TowerFall? = null,
    /** From the first fallen tower on. */
    val standings: List<TowerStanding> = emptyList(),
    /** Set when the match is over. */
    val end: TowerEnd? = null,
) : LiveMatch {
    /** Without the ground. */
    val height: Int get() = (blocks.size - 1).coerceAtLeast(0)
}

/** [towers]: how high each one was and who knocked it over. */
data class TowerEnd(val winnerIds: List<String>, val standings: List<TowerStanding>, val towers: List<FallenTower>)

data class FallenTower(val height: Int, val blamedId: String)
