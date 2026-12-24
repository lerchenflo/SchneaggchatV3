package org.lerchenflo.schneaggchatv3mp.games.domain.live

import kotlin.math.PI

private const val REPORT_REACH = 2f

enum class SaltPhase { PLAY, MEETING, RESULT }

/** What the impostor can do to everybody: hardly any light, steering the wrong way round, all look the same. */
enum class SaltSabotage { DARK, MIRROR, SAME }

data class SaltPlayer(val id: Int, val userId: String)

/** [station]: its number on the map and what there is to do. */
data class SaltTask(val station: Int, val isDone: Boolean)

const val SALT_TILE_MILLIS = 210L

/** So long the slime can be seen. */
const val SALT_TRAIL_MILLIS = 15_000L

/** A piece of the slime a snail leaves behind: from the tile it left at [at] to the next one. */
data class SaltTrail(val id: Int, val tile: Int, val to: Int, val at: Long)

data class SaltSaid(val id: Int, val text: String)

/** [forId] null: for nobody. */
data class SaltVote(val id: Int, val forId: Int?)

/** [outId] null: nobody had the most votes. */
data class SaltVoteEnd(val votes: List<SaltVote>, val outId: Int?, val wasImpostor: Boolean, val nextAt: Long)

/** [puddleOfId] null: somebody rang the bell. */
data class SaltMeeting(
    val byId: Int,
    val puddleOfId: Int?,
    val endsAt: Long,
    val said: List<SaltSaid> = emptyList(),
    val votedIds: Set<Int> = emptySet(),
    val voteEnd: SaltVoteEnd? = null,
)

data class SaltStanding(val userId: String, val place: Int, val tasks: Int, val salted: Int, val isImpostor: Boolean)

sealed interface SaltMove : LiveMove {
    data class StartTask(val station: Int) : SaltMove
    data class FinishTask(val station: Int) : SaltMove
    data class Salt(val id: Int) : SaltMove
    data object Report : SaltMove
    data object RingBell : SaltMove
    data class Sabotage(val kind: SaltSabotage) : SaltMove
    data object EnterVent : SaltMove
    data class LeaveVent(val tile: Int) : SaltMove
    data class Say(val text: String) : SaltMove
    data class Vote(val id: Int?) : SaltMove
}

/** Salt!: the snails do their strange tasks on the farm, an impostor among them salts them one by one. */
data class SaltMatch(
    val phase: SaltPhase = SaltPhase.PLAY,
    val startsAt: Long = 0,
    /** Null only when the user came back into a lobby whose match is already over. */
    val map: Maze? = null,
    val players: List<SaltPlayer> = emptyList(),
    /** The own role, nobody else's. */
    val isImpostor: Boolean = false,
    val partnerIds: Set<Int> = emptySet(),
    val tasks: List<SaltTask> = emptyList(),
    val done: Int = 0,
    val total: Int = 0,
    /** From then on the impostor can salt again. */
    val saltAt: Long = 0,
    val sabotageAt: Long = 0,
    /** From then on the impostor can use a vent again. Null: not at all. */
    val ventAt: Long? = null,
    /** Only the own stay in a vent, nobody else learns of it. */
    val hiding: SaltHiding? = null,
    /** Vent to how often its lid has moved in sight. */
    val lidMoves: Map<Int, Int> = emptyMap(),
    val bellsLeft: Int = 0,
    /** By player; only those who have been in sight. */
    val tracks: Map<Int, SnailTrack> = emptyMap(),
    /** Null for who watches. */
    val ownPut: SnailPut? = null,
    /** The clue of the game: who crept along here a moment ago. */
    val trails: List<SaltTrail> = emptyList(),
    /** Too far away to be seen. */
    val hiddenIds: Set<Int> = emptySet(),
    /** Player to the station they are busy at. */
    val busyAt: Map<Int, Int> = emptyMap(),
    /** Salted player to the tile with what is left of them. */
    val puddles: Map<Int, Int> = emptyMap(),
    val outIds: Set<Int> = emptySet(),
    val sabotage: SaltSabotage? = null,
    val sabotageUntil: Long = 0,
    val meeting: SaltMeeting? = null,
    /** Set when the match is over. */
    val end: SaltEnd? = null,
) : LiveMatch {
    fun positionOf(player: SaltPlayer, now: Long): MazePosition? = tracks[player.id]?.at(now)

    fun tileOf(player: SaltPlayer): Int? = tracks[player.id]?.let { map?.tileAt(it.newest) }

    /** How the own snail walks now, at any angle. Null: nobody may walk. */
    fun ownWalking(now: Long): Walking<Double>? {
        if (map == null || phase != SaltPhase.PLAY || end != null || hiding != null) return null
        // Steering the wrong way round is the impostor's joke on everybody else
        val turn = if (activeSabotage(now) == SaltSabotage.MIRROR && !isImpostor) PI else 0.0
        return Walking { place, angle, millis -> map.walkFreely(place, angle + turn, millis.toFloat() / SALT_TILE_MILLIS) }
    }

    fun activeSabotage(now: Long): SaltSabotage? = sabotage?.takeIf { now < sabotageUntil }

    /** Close enough to report a puddle, with no wall in between. */
    fun canReportFrom(tile: Int): Boolean =
        puddles.values.any { distance(tile, it) <= REPORT_REACH && map?.canSee(tile, it) == true }

    fun distance(tile: Int, other: Int): Float {
        val columns = map?.columns ?: return Float.MAX_VALUE
        val byColumns = (tile % columns - other % columns).toFloat()
        val byRows = (tile / columns - other / columns).toFloat()
        return kotlin.math.sqrt(byColumns * byColumns + byRows * byRows)
    }
}

data class SaltEnd(val haveSnailsWon: Boolean, val impostorIds: List<String>, val winnerIds: List<String>, val standings: List<SaltStanding>)
