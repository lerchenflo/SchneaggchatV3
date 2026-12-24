package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCall
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassHand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassPlayedCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassRank
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSaidWeis
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassScore
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassScoreReason
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSteigern
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSuit
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassTable

/** Jass, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface JassFrame {
    @Serializable
    @SerialName("state")
    data class State(
        val step: Int,
        val round: Int = 1,
        val phase: JassPhase,
        val phaseEndsAt: Long,
        val seats: List<JassSeatDto>,
        val currentSeat: Int? = null,
        val starterSeat: Int? = null,
        val isPushed: Boolean = false,
        val canPush: Boolean = false,
        val possibleCalls: List<JassCall> = emptyList(),
        val call: JassCall? = null,
        val table: List<JassPlayedCardDto> = emptyList(),
        val lastTrick: JassTrickDto? = null,
        val tricksOfTeams: List<Int> = emptyList(),
        val weis: List<JassWeisDto> = emptyList(),
        val roundScores: List<JassScoreDto> = emptyList(),
        val multiplier: Int = 1,
        val totals: List<Int>,
        val target: Int,
        val goals: List<Int>? = null,
        val steigern: JassSteigernDto? = null,
    ) : JassFrame

    /** Only for its owner, after every [State] with the same step. */
    @Serializable
    @SerialName("hand")
    data class Hand(
        val step: Int,
        val cards: List<JassCardDto> = emptyList(),
        val playable: List<JassCardDto> = emptyList(),
        val weis: List<JassOwnWeisDto> = emptyList(),
    ) : JassFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(
        val winnerTeam: Int,
        val totals: List<Int> = emptyList(),
        val goals: List<Int> = emptyList(),
        val rounds: Int = 0,
        val seats: List<JassSeatDto> = emptyList(),
    ) : JassFrame
}

/** Jass, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface JassInput {
    @Serializable
    @SerialName("call")
    data class Trump(val step: Int, val call: JassCall) : JassInput

    @Serializable
    @SerialName("push")
    data class Push(val step: Int) : JassInput

    /** [weis]: say the own Weis, only matters in the first trick. */
    @Serializable
    @SerialName("play")
    data class Play(val step: Int, val suit: JassSuit, val rank: JassRank, val weis: Boolean, @EncodeDefault(EncodeDefault.Mode.NEVER) val dropX: Float? = null, @EncodeDefault(EncodeDefault.Mode.NEVER) val dropY: Float? = null) : JassInput

    @Serializable
    @SerialName("bid")
    data class Bid(val step: Int, val points: Int) : JassInput

    @Serializable
    @SerialName("pass")
    data class Pass(val step: Int) : JassInput

    @Serializable
    @SerialName("layAway")
    data class LayAway(val step: Int, val cards: List<JassCardDto>) : JassInput

    @Serializable
    @SerialName("swap")
    data class Swap(val step: Int, val wish: JassCardDto, val give: JassCardDto) : JassInput

    @Serializable
    @SerialName("callPartner")
    data class CallPartner(val step: Int, val suit: JassSuit, val rank: JassRank) : JassInput

    @Serializable
    @SerialName("back")
    data object Back : JassInput
}

@Serializable
data class JassCardDto(val suit: JassSuit, val rank: JassRank)

@Serializable
data class JassSeatDto(
    val seat: Int,
    val team: Int? = null,
    val userId: String? = null,
    val cardCount: Int = 0,
    val goneSince: Long? = null,
    val isAway: Boolean = false,
)

@Serializable
data class JassSteigernDto(
    val nextBid: Int? = null,
    val highestBid: Int? = null,
    val highestSeat: Int? = null,
    val passedSeats: List<Int> = emptyList(),
    val middle: List<JassCardDto> = emptyList(),
    val hiddenCards: Int = 0,
    val houseSuit: JassSuit? = null,
    val wishedCard: JassCardDto? = null,
    val giverSeat: Int? = null,
    val calledCard: JassCardDto? = null,
    val movedSeats: List<Int> = emptyList(),
)

@Serializable
data class JassPlayedCardDto(val seat: Int, val card: JassCardDto, val dropX: Float? = null, val dropY: Float? = null)

@Serializable
data class JassTrickDto(val winnerSeat: Int)

@Serializable
data class JassWeisDto(val seat: Int, val points: Int, val cards: List<List<JassCardDto>>? = null)

@Serializable
data class JassOwnWeisDto(val points: Int)

@Serializable
data class JassScoreDto(val team: Int, val points: Int, val reason: JassScoreReason)

fun JassMatch?.after(frame: JassFrame): JassMatch {
    val before = this ?: JassMatch()
    return when (frame) {
        // The hand of the step before stays until the new one is there, it just can't be played from
        is JassFrame.State -> before.copy(table = frame.toTable(), end = null)
        is JassFrame.Hand -> before.copy(hand = frame.toHand())
        is JassFrame.MatchEnd -> before.copy(
            end = JassEnd(
                winnerTeam = frame.winnerTeam,
                totals = frame.totals,
                goals = frame.goals.takeIf { it.distinct().size > 1 }.orEmpty(),
                rounds = frame.rounds,
                seats = frame.seats.map { it.toSeat() },
            ),
        )
    }
}

fun JassMove.toInput(): JassInput = when (this) {
    is JassMove.Call -> JassInput.Trump(step, call)
    is JassMove.Push -> JassInput.Push(step)
    is JassMove.Play -> JassInput.Play(step, card.suit, card.rank, weis = saysWeis, dropX = spot?.x, dropY = spot?.y)
    is JassMove.Bid -> JassInput.Bid(step, points)
    is JassMove.Pass -> JassInput.Pass(step)
    is JassMove.LayAway -> JassInput.LayAway(step, cards.map { it.toDto() })
    is JassMove.Swap -> JassInput.Swap(step, wish = wish.toDto(), give = give.toDto())
    is JassMove.CallPartner -> JassInput.CallPartner(step, card.suit, card.rank)
    JassMove.ComeBack -> JassInput.Back
}

private fun JassFrame.State.toTable() = JassTable(
    step = step,
    round = round,
    phase = phase,
    phaseEndsAt = phaseEndsAt,
    seats = seats.map { it.toSeat() },
    currentSeat = currentSeat,
    starterSeat = starterSeat,
    isPushed = isPushed,
    canPush = canPush,
    possibleCalls = possibleCalls,
    call = call,
    trick = table.map { JassPlayedCard(it.seat, it.card.toCard(), cardSpotOf(it.dropX, it.dropY)) },
    lastWinnerSeat = lastTrick?.winnerSeat,
    tricksOfTeams = tricksOfTeams,
    weis = weis.map { said -> JassSaidWeis(said.seat, said.points, said.cards.orEmpty().map { cards -> cards.map { it.toCard() } }) },
    roundScores = roundScores.map { JassScore(it.team, it.points, it.reason) },
    multiplier = multiplier,
    totals = totals,
    // A server without Steigern has only the one target
    goals = goals ?: if (steigern == null) listOf(target, target) else emptyList(),
    steigern = steigern?.toSteigern(),
)

private fun JassSteigernDto.toSteigern() = JassSteigern(
    nextBid = nextBid,
    highestBid = highestBid,
    highestSeat = highestSeat,
    passedSeats = passedSeats.toSet(),
    middle = middle.map { it.toCard() },
    hiddenCards = hiddenCards,
    houseSuit = houseSuit,
    wishedCard = wishedCard?.toCard(),
    giverSeat = giverSeat,
    calledCard = calledCard?.toCard(),
    movedSeats = movedSeats,
)

private fun JassFrame.Hand.toHand() = JassHand(
    step = step,
    cards = cards.map { it.toCard() },
    playable = playable.map { it.toCard() }.toSet(),
    weisPoints = weis.sumOf { it.points },
)

private fun JassSeatDto.toSeat() =
    JassSeat(seat, team, userId, cardCount, isConnected = goneSince == null, isAway = isAway)

private fun JassCardDto.toCard() = JassCard(suit, rank)

private fun JassCard.toDto() = JassCardDto(suit, rank)
