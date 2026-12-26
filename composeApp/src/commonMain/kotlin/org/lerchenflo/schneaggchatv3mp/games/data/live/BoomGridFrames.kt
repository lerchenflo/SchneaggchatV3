package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BOOM_GRID_SMALLEST_SIZE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomBomb
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomChoice
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomGridMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomReveal
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomStep

/** Boom Grid, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface BoomGridFrame {
    @Serializable
    @SerialName("turnStart")
    data class TurnStart(
        val round: Int,
        val rounds: Int = 1,
        val turn: Int,
        val gridSize: Int = BOOM_GRID_SMALLEST_SIZE,
        val rings: Int = 0,
        val fallsAfter: Boolean = false,
        val startsAt: Long,
        val endsAt: Long,
        val players: List<BoomPlayerDto> = emptyList(),
    ) : BoomGridFrame

    /** Somebody has made a choice; what it is stays secret until [Reveal]. */
    @Serializable
    @SerialName("chosen")
    data class Chosen(val round: Int, val turn: Int, val userId: String) : BoomGridFrame

    @Serializable
    @SerialName("reveal")
    data class Reveal(
        val round: Int,
        val turn: Int,
        val moves: List<BoomStepDto> = emptyList(),
        val bombs: List<BoomBombDto> = emptyList(),
        val hitIds: Set<String> = emptySet(),
        val ringFalls: Boolean = false,
        val fallenIds: Set<String> = emptySet(),
        val leftIds: Set<String> = emptySet(),
    ) : BoomGridFrame

    /** The running match for who joins or comes back. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(
        val round: Int,
        val rounds: Int = 1,
        val turn: Int,
        val gridSize: Int = BOOM_GRID_SMALLEST_SIZE,
        val rings: Int = 0,
        val fallsAfter: Boolean = false,
        val startsAt: Long,
        val endsAt: Long,
        val players: List<BoomPlayerDto> = emptyList(),
        val chosenIds: Set<String> = emptySet(),
        val myMove: Int? = null,
        val myBomb: Int? = null,
        val lastReveal: Reveal? = null,
    ) : BoomGridFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(val winnerIds: Set<String> = emptySet(), val standings: List<BoomStandingDto> = emptyList()) : BoomGridFrame
}

/** Boom Grid, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface BoomGridInput {
    @Serializable
    @SerialName("choose")
    data class Choose(val round: Int, val turn: Int, val move: Int?, val bomb: Int?) : BoomGridInput
}

@Serializable
data class BoomPlayerDto(val userId: String, val tile: Int, val isAlive: Boolean = true)

@Serializable
data class BoomStepDto(val userId: String, val from: Int, val target: Int, val to: Int)

@Serializable
data class BoomBombDto(val userId: String, val tile: Int)

@Serializable
data class BoomStandingDto(val userId: String, val place: Int, val points: Int = 0)

fun BoomGridMatch?.after(frame: BoomGridFrame): BoomGridMatch {
    val before = this ?: BoomGridMatch()
    return when (frame) {
        is BoomGridFrame.TurnStart -> BoomGridMatch(
            round = BoomRound(frame.round, frame.rounds, frame.turn, frame.gridSize, frame.rings, frame.fallsAfter, frame.startsAt, frame.endsAt),
            players = frame.players.map { it.toPlayer() },
        )
        is BoomGridFrame.Snapshot -> frame.toMatch()
        is BoomGridFrame.Chosen ->
            if (before.round?.isTurn(frame.round, frame.turn) == true) before.copy(chosenUserIds = before.chosenUserIds + frame.userId) else before
        is BoomGridFrame.Reveal -> before.copy(reveal = frame.toReveal())
        is BoomGridFrame.MatchEnd -> before.copy(
            end = BoomEnd(frame.winnerIds, frame.standings.map { BoomStanding(it.userId, it.place, it.points) }),
        )
    }
}

fun BoomChoice.toInput(): BoomGridInput = BoomGridInput.Choose(round = round, turn = turn, move = move, bomb = bomb)

private fun BoomGridFrame.Snapshot.toMatch(): BoomGridMatch {
    // An older turn's reveal is over, its follower is already running
    val reveal = lastReveal?.takeIf { it.round == round && it.turn == turn }?.toReveal()
    // While a turn is shown the server already sends the grid after it, the screen needs the one before
    val ringsBefore = if (reveal?.isRingFalling == true) rings - 1 else rings
    val playersNow = players.map { it.toPlayer() }
    return BoomGridMatch(
        round = BoomRound(round, rounds, turn, gridSize, ringsBefore, fallsAfter, startsAt, endsAt),
        players = if (reveal == null) playersNow else playersNow.map { it.before(reveal) },
        chosenUserIds = chosenIds,
        ownChoice = BoomChoice(round, turn, myMove, myBomb),
        reveal = reveal,
    )
}

/** Only who was still in made a step. */
private fun BoomPlayer.before(reveal: BoomReveal): BoomPlayer {
    val step = reveal.steps.find { it.userId == userId } ?: return this
    return copy(tile = step.from, isAlive = true)
}

private fun BoomPlayerDto.toPlayer() = BoomPlayer(userId, tile, isAlive)

private fun BoomGridFrame.Reveal.toReveal() = BoomReveal(
    round = round,
    turn = turn,
    steps = moves.map { BoomStep(it.userId, it.from, it.target, it.to) },
    bombs = bombs.map { BoomBomb(it.userId, it.tile) },
    hitUserIds = hitIds,
    isRingFalling = ringFalls,
    fallenUserIds = fallenIds,
    leftUserIds = leftIds,
)
