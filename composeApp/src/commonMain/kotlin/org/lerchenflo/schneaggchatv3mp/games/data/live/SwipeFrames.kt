package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeAnswer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeArrow
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeRoundEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeRule
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeStanding

/** Swipe, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface SwipeFrame {
    @Serializable
    @SerialName("roundStart")
    data class RoundStart(
        val round: Int,
        val arrows: List<SwipeArrowDto>,
        val startsAt: Long,
        val endsAt: Long,
        val aliveIds: List<String> = emptyList(),
    ) : SwipeFrame

    /** Somebody has swiped; whether it was right stays secret until [RoundEnd]. */
    @Serializable
    @SerialName("answered")
    data class Answered(val round: Int, val userId: String) : SwipeFrame

    @Serializable
    @SerialName("roundEnd")
    data class RoundEnd(
        val round: Int,
        val outIds: Set<String> = emptySet(),
        val wasEverybodyWrong: Boolean = false,
        val fastestId: String? = null,
        val fastestMillis: Long? = null,
    ) : SwipeFrame

    /** The running match for who joins or comes back. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(
        val round: Int,
        val arrows: List<SwipeArrowDto>,
        val startsAt: Long,
        val endsAt: Long,
        val aliveIds: List<String> = emptyList(),
        val answeredIds: Set<String> = emptySet(),
        val lastRoundEnd: RoundEnd? = null,
    ) : SwipeFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(val winnerIds: Set<String> = emptySet(), val standings: List<SwipeStandingDto> = emptyList()) : SwipeFrame
}

/** Swipe, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface SwipeInput {
    @Serializable
    @SerialName("swipe")
    data class Swipe(val round: Int, val directions: List<MazeDirection>, val reactionMillis: Long) : SwipeInput
}

@Serializable
data class SwipeArrowDto(val points: MazeDirection, val rule: SwipeRule, val turnsFrom: MazeDirection? = null)

@Serializable
data class SwipeStandingDto(val userId: String, val place: Int, val rounds: Int = 0, val bestReactionMillis: Long? = null)

fun SwipeMatch?.after(frame: SwipeFrame): SwipeMatch {
    val before = this ?: SwipeMatch()
    return when (frame) {
        is SwipeFrame.RoundStart -> before.withRound(
            round = SwipeRound(frame.round, frame.arrows.map { it.toArrow() }, frame.startsAt, frame.endsAt),
            aliveIds = frame.aliveIds,
        )
        is SwipeFrame.Snapshot -> before.withRound(
            round = SwipeRound(frame.round, frame.arrows.map { it.toArrow() }, frame.startsAt, frame.endsAt),
            aliveIds = frame.aliveIds,
        ).copy(
            answeredIds = frame.answeredIds,
            // An older round's end is over, its follower is already running
            roundEnd = frame.lastRoundEnd?.takeIf { it.round == frame.round }?.toRoundEnd(),
        )
        is SwipeFrame.Answered -> if (frame.round == before.round?.number) before.copy(answeredIds = before.answeredIds + frame.userId) else before
        is SwipeFrame.RoundEnd -> before.copy(roundEnd = frame.toRoundEnd(), aliveIds = before.aliveIds - frame.outIds)
        is SwipeFrame.MatchEnd -> before.copy(
            end = SwipeEnd(frame.winnerIds, frame.standings.map { SwipeStanding(it.userId, it.place, it.rounds, it.bestReactionMillis) }),
        )
    }
}

fun SwipeAnswer.toInput(): SwipeInput = SwipeInput.Swipe(round = round, directions = directions, reactionMillis = reactionMillis)

private fun SwipeMatch.withRound(round: SwipeRound, aliveIds: List<String>) = SwipeMatch(
    round = round,
    // Who is out stays on the screen; a first round belongs to a new match
    playerIds = if (round.number == 1) aliveIds else (playerIds + aliveIds).distinct(),
    aliveIds = aliveIds.toSet(),
)

private fun SwipeArrowDto.toArrow() = SwipeArrow(points = points, rule = rule, turnsFrom = turnsFrom)

private fun SwipeFrame.RoundEnd.toRoundEnd() = SwipeRoundEnd(round, outIds, wasEverybodyWrong, fastestId, fastestMillis)
