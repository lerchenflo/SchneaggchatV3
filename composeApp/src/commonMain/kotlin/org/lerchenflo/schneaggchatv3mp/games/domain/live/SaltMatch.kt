package org.lerchenflo.schneaggchatv3mp.games.domain.live

private const val REPORT_REACH = 2f

enum class SaltPhase { PLAY, MEETING, RESULT }

/** What the impostor can do to everybody: hardly any light, steering the wrong way round, all look the same. */
enum class SaltSabotage { DARK, MIRROR, SAME }

data class SaltPlayer(val id: Int, val userId: String, val startTile: Int)

/** [station]: its number on the map and what there is to do. */
data class SaltTask(val station: Int, val isDone: Boolean)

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
    /** Until the next one; null to stop. */
    data class Walk(val direction: MazeDirection?) : SaltMove
    data class StartTask(val station: Int) : SaltMove
    data class FinishTask(val station: Int) : SaltMove
    data class Salt(val id: Int) : SaltMove
    data object Report : SaltMove
    data object RingBell : SaltMove
    data class Sabotage(val kind: SaltSabotage) : SaltMove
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
    val bellsLeft: Int = 0,
    val steps: Map<Int, List<MazeStep>> = emptyMap(),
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
    /** Where [player] is or will be in a moment. */
    fun tileOf(player: SaltPlayer): Int = steps[player.id]?.lastOrNull()?.to ?: player.startTile

    fun positionOf(player: SaltPlayer, now: Long): MazePosition? {
        val known = steps[player.id].orEmpty()
        val step = known.lastOrNull { it.at <= now } ?: known.firstOrNull()
            ?: MazeStep(player.startTile, player.startTile, at = 0, millis = 1, isWrap = false)
        return map?.positionAt(step, now)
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
