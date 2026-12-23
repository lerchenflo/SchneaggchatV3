package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziLastTurn
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziLiveMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziTable
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziCategory
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziDie

private const val REASON_LAST_PLAYER = "LAST_PLAYER"

/** Yatzi, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface YatziFrame {
    /** The whole match, after every change and for who joins or comes back. */
    @Serializable
    @SerialName("state")
    data class State(
        val turn: Int,
        val currentPlayerId: String,
        val turnEndsAt: Long,
        val rollsLeft: Int,
        val dice: List<YatziDieDto> = emptyList(),
        val players: List<YatziPlayerDto> = emptyList(),
        val lastTurn: YatziLastTurnDto? = null,
    ) : YatziFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(
        val reason: String = "",
        val winnerIds: Set<String> = emptySet(),
        val standings: List<YatziStandingDto> = emptyList(),
    ) : YatziFrame
}

/** Yatzi, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface YatziInput {
    @Serializable
    @SerialName("roll")
    data class Roll(val turn: Int, val keep: List<Int>) : YatziInput

    @Serializable
    @SerialName("score")
    data class Score(val turn: Int, val category: YatziCategory) : YatziInput
}

@Serializable
data class YatziDieDto(val value: Int, val isKept: Boolean = false)

@Serializable
data class YatziPlayerDto(
    val userId: String,
    val scores: Map<YatziCategory, Int> = emptyMap(),
    val totalScore: Int = 0,
    val goneSince: Long? = null,
    val isSkipped: Boolean = false,
)

@Serializable
data class YatziLastTurnDto(val userId: String, val category: YatziCategory, val points: Int = 0, val byTimer: Boolean = false)

@Serializable
data class YatziStandingDto(val userId: String, val place: Int, val totalScore: Int = 0)

fun YatziMatch?.after(frame: YatziFrame): YatziMatch = when (frame) {
    is YatziFrame.State -> YatziMatch(table = frame.toTable())
    is YatziFrame.MatchEnd -> YatziMatch(table = this?.table, end = frame.toEnd())
}

fun YatziLiveMove.toInput(): YatziInput = when (this) {
    is YatziLiveMove.Roll -> YatziInput.Roll(turn = turn, keep = keptDice.sorted())
    is YatziLiveMove.Score -> YatziInput.Score(turn = turn, category = category)
}

private fun YatziFrame.State.toTable() = YatziTable(
    turn = turn,
    currentPlayerId = currentPlayerId,
    turnEndsAt = turnEndsAt,
    rollsLeft = rollsLeft,
    dice = dice.map { YatziDie(value = it.value, isKept = it.isKept) },
    seats = players.map { YatziSeat(it.userId, it.scores, it.totalScore, isGone = it.goneSince != null, isSkipped = it.isSkipped) },
    lastTurn = lastTurn?.let { YatziLastTurn(it.userId, it.category, it.points, isByTimer = it.byTimer) },
)

private fun YatziFrame.MatchEnd.toEnd() = YatziEnd(
    winnerIds = winnerIds,
    standings = standings.map { YatziStanding(it.userId, it.place, it.totalScore) },
    isByLastPlayer = reason == REASON_LAST_PLAYER,
)
