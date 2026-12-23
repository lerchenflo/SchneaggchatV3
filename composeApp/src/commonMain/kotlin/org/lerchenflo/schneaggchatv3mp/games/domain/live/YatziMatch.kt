package org.lerchenflo.schneaggchatv3mp.games.domain.live

import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziCategory
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziDie

/** [isSkipped]: missed too many turns and gets no more, the points stay. */
data class YatziSeat(
    val userId: String,
    val scores: Map<YatziCategory, Int> = emptyMap(),
    val totalScore: Int = 0,
    val isGone: Boolean = false,
    val isSkipped: Boolean = false,
)

/** What the player before scored. [isByTimer]: the time was up and the server chose. */
data class YatziLastTurn(val userId: String, val category: YatziCategory, val points: Int, val isByTimer: Boolean)

data class YatziTable(
    /** Grows with every roll and every score. */
    val turn: Int,
    val currentPlayerId: String,
    /** In server time. */
    val turnEndsAt: Long,
    val rollsLeft: Int,
    /** Empty before the first roll of a turn. */
    val dice: List<YatziDie>,
    /** In turn order. */
    val seats: List<YatziSeat>,
    val lastTurn: YatziLastTurn?,
)

data class YatziStanding(val userId: String, val place: Int, val totalScore: Int)

/** [isByLastPlayer]: everyone else was gone, whatever the points say. */
data class YatziEnd(val winnerIds: Set<String>, val standings: List<YatziStanding>, val isByLastPlayer: Boolean)

/** Yatzi with everyone at their own device; the server rolls and counts. */
data class YatziMatch(val table: YatziTable? = null, val end: YatziEnd? = null) : LiveMatch

sealed interface YatziLiveMove : LiveMove {
    /** [turn] is the one of the newest table, so a double tap counts once. */
    val turn: Int

    data class Roll(override val turn: Int, val keptDice: Set<Int>) : YatziLiveMove
    data class Score(override val turn: Int, val category: YatziCategory) : YatziLiveMove
}
