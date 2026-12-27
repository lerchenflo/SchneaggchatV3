package org.lerchenflo.schneaggchatv3mp.games.domain.live

import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.BlockArea
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.SlideAxis
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.TOWER_FIELD_SIZE
import kotlin.math.floor

/** [userId] null: the ground. */
data class TowerBlock(val userId: String?, val area: BlockArea, val isPerfect: Boolean)

/**
 * The bar over the tower that [userId] has to let go. [turn] counts over the whole match. [size]: on the [axis] it
 * slides on, on the other one it is exactly over the block below. [fromEnd]: it starts at the end of the axis.
 */
data class TowerBar(
    val turn: Int,
    val userId: String,
    val axis: SlideAxis,
    val size: Float,
    val speed: Float,
    val fromEnd: Boolean,
    val startsAt: Long,
    val endsAt: Long,
) {
    private val travel: Float get() = TOWER_FIELD_SIZE - size

    /** Where the bar is on its axis, [slideMillis] after it started. The server counts the same way. */
    fun positionAt(slideMillis: Long): Float {
        val way = wayAt(slideMillis).let { if (it <= travel) it else 2 * travel - it }
        return if (fromEnd) travel - way else way
    }

    fun isHeadingBackAt(slideMillis: Long): Boolean = (wayAt(slideMillis) <= travel) == fromEnd

    /** When the bar was at [position] the last time before [slideMillis]. Null when it has not been there yet. */
    fun lastTimeAt(position: Float, slideMillis: Long): Long? {
        val wayAndBack = 2.0 * travel
        val driven = speed.toDouble() * slideMillis / 1000
        val way = if (fromEnd) travel - position else position
        return listOf(way.toDouble(), wayAndBack - way)
            .map { it + floor((driven - it) / wayAndBack) * wayAndBack }
            .filter { it >= 0 }
            .maxOrNull()
            ?.let { (it / speed * 1000).toLong() }
    }

    /** Of the way there and back. */
    private fun wayAt(slideMillis: Long): Float {
        val wayAndBack = 2.0 * travel
        return (speed.toDouble() * slideMillis.coerceAtLeast(0) / 1000 % wayAndBack).toFloat()
    }
}

/** A bar that was let go over [area]; what of it hung over is not in the tower. */
data class TowerDropped(val turn: Int, val userId: String, val axis: SlideAxis, val area: BlockArea)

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
