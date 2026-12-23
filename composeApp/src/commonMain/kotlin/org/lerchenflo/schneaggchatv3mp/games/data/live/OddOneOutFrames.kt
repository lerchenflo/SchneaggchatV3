package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddOneOutRace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddOneOutTap
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddRoundResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddTap
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.OddOneOutGrid
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.OddTileVariant
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.TilePalette

/** Odd One Out, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface OddOneOutFrame {
    @Serializable
    @SerialName("roundStart")
    data class RoundStart(
        val round: Int,
        val rounds: Int,
        val grid: OddGridDto,
        val startsAt: Long,
        val endsAt: Long,
        val standings: List<OddStandingDto> = emptyList(),
    ) : OddOneOutFrame

    /** Somebody tapped a wrong tile. */
    @Serializable
    @SerialName("out")
    data class Out(val round: Int, val userId: String) : OddOneOutFrame

    @Serializable
    @SerialName("roundEnd")
    data class RoundEnd(
        val round: Int,
        val winnerId: String? = null,
        val taps: List<OddTapDto> = emptyList(),
        val standings: List<OddStandingDto> = emptyList(),
    ) : OddOneOutFrame

    /** The running match for who joins or comes back. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(
        val round: Int,
        val rounds: Int,
        val grid: OddGridDto,
        val startsAt: Long,
        val endsAt: Long,
        val standings: List<OddStandingDto> = emptyList(),
        val outUserIds: Set<String> = emptySet(),
        val myTap: Int? = null,
        val lastRoundEnd: RoundEnd? = null,
    ) : OddOneOutFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(val winnerIds: Set<String> = emptySet(), val standings: List<OddStandingDto> = emptyList()) : OddOneOutFrame
}

/** Odd One Out, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface OddOneOutInput {
    @Serializable
    @SerialName("tap")
    data class Tap(val round: Int, val index: Int, val reactionMillis: Long) : OddOneOutInput
}

@Serializable
data class OddGridDto(
    val size: Int,
    val palette: TilePalette,
    val variant: OddTileVariant,
    val oddIndex: Int,
    val oddLighten: Boolean = true,
    val oddDelta: Float,
)

@Serializable
data class OddTapDto(val userId: String, val isRight: Boolean = false, val reactionMillis: Long = 0)

@Serializable
data class OddStandingDto(val userId: String, val place: Int, val points: Int = 0, val bestReactionMillis: Long? = null)

fun OddOneOutRace?.after(frame: OddOneOutFrame): OddOneOutRace {
    val before = this ?: OddOneOutRace()
    return when (frame) {
        is OddOneOutFrame.RoundStart -> OddOneOutRace(
            round = OddRound(frame.round, frame.rounds, frame.startsAt, frame.endsAt, frame.grid.toGrid()),
            standings = frame.standings.map { it.toStanding() },
        )
        is OddOneOutFrame.Snapshot -> OddOneOutRace(
            round = OddRound(frame.round, frame.rounds, frame.startsAt, frame.endsAt, frame.grid.toGrid()),
            standings = frame.standings.map { it.toStanding() },
            outUserIds = frame.outUserIds,
            ownTapIndex = frame.myTap,
            // An older round's result is over, its follower is already running
            result = frame.lastRoundEnd?.takeIf { it.round == frame.round }?.toResult(),
        )
        is OddOneOutFrame.Out -> if (frame.round == before.round?.number) before.copy(outUserIds = before.outUserIds + frame.userId) else before
        is OddOneOutFrame.RoundEnd -> before.copy(result = frame.toResult(), standings = frame.standings.map { it.toStanding() })
        is OddOneOutFrame.MatchEnd -> before.copy(winnerIds = frame.winnerIds, standings = frame.standings.map { it.toStanding() })
    }
}

fun OddOneOutTap.toInput(): OddOneOutInput = OddOneOutInput.Tap(round = round, index = index, reactionMillis = reactionMillis)

private fun OddGridDto.toGrid() = OddOneOutGrid(size, palette, variant, oddIndex, oddLighten, oddDelta)

private fun OddStandingDto.toStanding() = OddStanding(userId, place, points, bestReactionMillis)

private fun OddOneOutFrame.RoundEnd.toResult() =
    OddRoundResult(round = round, winnerId = winnerId, taps = taps.map { OddTap(it.userId, it.isRight, it.reactionMillis) })
