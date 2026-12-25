package org.lerchenflo.schneaggchatv3mp.games.domain.live

import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty

const val MAX_RODEO_CHARGES = 3
const val RODEO_HITS_TO_END = 4

/** What a rider is on when it is no vehicle. */
const val RODEO_ON_HORSE = "HORSE"
const val RODEO_ON_FOOT = "FOOT"

private const val UNITS_PER_METER = 10

enum class RodeoRaceMode { LAST_RIDER, POINTS }

/** A rider as the server knows them, a moment behind. [distance] and [height] in the units of the game's engine. */
data class RodeoRider(
    val userId: String,
    val score: Int = 0,
    val distance: Int = 0,
    val height: Int = 0,
    val ride: String = RODEO_ON_HORSE,
    val wounds: Int = 0,
    val isOut: Boolean = false,
    val outAt: Long? = null,
) {
    val hitsLeft: Int get() = (RODEO_HITS_TO_END - wounds).coerceAtLeast(0)
}

/** [fromId] sent ravens: those behind [toId] come [strength] units closer. */
data class RodeoAttack(val id: Int, val fromId: String, val toId: String, val strength: Int)

data class RodeoStanding(val userId: String, val place: Int, val score: Int, val seconds: Int, val sent: Int, val received: Int)

data class RodeoEnd(val winnerIds: Set<String>, val standings: List<RodeoStanding>)

/** Everybody rides an own run on their own phone, the server only passes on how it goes. Times are server time. */
data class RodeoMatch(
    val startsAt: Long = 0L,
    val endsAt: Long = 0L,
    val mode: RodeoRaceMode = RodeoRaceMode.LAST_RIDER,
    val level: GameDifficulty = GameDifficulty.MEDIUM,
    val isAttackOn: Boolean = true,
    val riders: List<RodeoRider> = emptyList(),
    /** Flocks the own player can send. */
    val charges: Int = 0,
    /** On their way to the own player. */
    val pending: List<RodeoAttack> = emptyList(),
    val end: RodeoEnd? = null,
) : LiveMatch {

    /** Who is still in first, then by points or by how long they lasted. */
    val ranking: List<RodeoRider>
        get() = when (mode) {
            RodeoRaceMode.POINTS -> riders.sortedByDescending { it.score }
            RodeoRaceMode.LAST_RIDER -> riders.sortedWith(compareBy<RodeoRider> { it.isOut }.thenByDescending { it.outAt ?: 0L }.thenByDescending { it.score })
        }

    fun rider(userId: String): RodeoRider? = riders.find { it.userId == userId }

    /** Positive when [rider] is ahead of [other]. */
    fun leadInMeters(rider: RodeoRider, other: RodeoRider): Int = (rider.distance - other.distance) / UNITS_PER_METER

    /** What is known at once, without waiting for the server. */
    fun withOwnMove(move: RodeoMove): RodeoMatch = when (move) {
        is RodeoMove.Struck -> copy(pending = pending.filter { it.id != move.attackId })
        else -> this
    }
}

sealed interface RodeoMove : LiveMove {
    data class Ride(val score: Int, val distance: Int, val height: Int, val ride: String, val wounds: Int, val ravenGap: Int) : RodeoMove

    /** The [number]th flock of the own run, from 1. */
    data class EarnCharge(val number: Int) : RodeoMove

    /** [targetId] null: the server picks who is best. */
    data class SendRavens(val targetId: String?) : RodeoMove

    data class Struck(val attackId: Int) : RodeoMove

    data class FallOut(val score: Int, val seconds: Int) : RodeoMove
}
