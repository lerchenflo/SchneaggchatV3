package org.lerchenflo.schneaggchatv3mp.games.domain.live

import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.OddOneOutGrid

/** A round everyone sees at the same time: [grid] is shown from [startsAt] on, in server time. */
data class OddRound(val number: Int, val count: Int, val startsAt: Long, val endsAt: Long, val grid: OddOneOutGrid)

data class OddStanding(val userId: String, val place: Int, val points: Int, val bestReactionMillis: Long?)

/** One player's tap with the reaction that counted. */
data class OddTap(val userId: String, val isRight: Boolean, val reactionMillis: Long)

/** [winnerId] null: nobody found the tile. */
data class OddRoundResult(val round: Int, val winnerId: String?, val taps: List<OddTap>)

/** Odd One Out with everyone in the lobby: the fastest right tap gets the point. */
data class OddOneOutRace(
    /** Null only when the user came back into a lobby whose match is already over. */
    val round: OddRound? = null,
    val standings: List<OddStanding> = emptyList(),
    /** Who tapped a wrong tile in this round. */
    val outUserIds: Set<String> = emptySet(),
    /** The own tap as the server knows it, only after coming back into a running round. */
    val ownTapIndex: Int? = null,
    /** Set while the round is over. */
    val result: OddRoundResult? = null,
    /** Set when the match is over; empty when nobody has a point. */
    val winnerIds: Set<String>? = null,
) : LiveMatch

/** One per round and final. [reactionMillis] counts from the moment this device showed the grid. */
data class OddOneOutTap(val round: Int, val index: Int, val reactionMillis: Long) : LiveMove
