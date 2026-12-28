package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockAnnouncement
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockBid
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockContract
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockDouble
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockHand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockPlayedCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockScoreLine
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockSuit
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockTarget

/** Tarock, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface TarockFrame {
    @Serializable
    @SerialName("state")
    data class State(
        val step: Int,
        val round: Int = 1,
        val rounds: Int = 1,
        val phase: TarockPhase,
        val phaseEndsAt: Long,
        val seats: List<TarockSeatDto>,
        val currentSeat: Int? = null,
        val forehandSeat: Int? = null,
        val highestBid: TarockContract? = null,
        val highestSeat: Int? = null,
        val passedSeats: Set<Int> = emptySet(),
        val bids: List<TarockBidDto> = emptyList(),
        val contract: TarockContract? = null,
        val declarerSeat: Int? = null,
        val partnerSeat: Int? = null,
        val isAlone: Boolean = false,
        val calledCard: TarockCardDto? = null,
        val isFourthKing: Boolean = false,
        val talon: List<List<TarockCardDto>> = emptyList(),
        val chosenHalf: Int? = null,
        val laidAwayOpen: List<TarockCardDto> = emptyList(),
        val announcements: List<TarockAnnouncementDto> = emptyList(),
        val doubles: List<TarockDoubleDto> = emptyList(),
        val table: List<TarockPlayedCardDto> = emptyList(),
        val lastTrick: TarockTrickDto? = null,
        val talonCard: TarockCardDto? = null,
        val openHands: List<TarockOpenHandDto> = emptyList(),
        val result: TarockResultDto? = null,
        val totals: List<Int> = emptyList(),
    ) : TarockFrame

    /** Only for its owner, after every [State] with the same step. */
    @Serializable
    @SerialName("hand")
    data class Hand(
        val step: Int,
        val cards: List<TarockCardDto> = emptyList(),
        val isPartner: Boolean = false,
        val playable: List<TarockCardDto> = emptyList(),
        val bids: List<TarockContract> = emptyList(),
        val canPass: Boolean = false,
        val callable: List<TarockCardDto> = emptyList(),
        val canChooseHalf: Boolean = false,
        val canGiveUp: Boolean = false,
        val layAwayCount: Int = 0,
        val canLayAway: List<TarockCardDto> = emptyList(),
        val mustLayAway: List<TarockCardDto> = emptyList(),
        val canAnnounce: List<TarockTarget> = emptyList(),
        val canDouble: List<TarockTarget> = emptyList(),
    ) : TarockFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(
        val winnerIds: Set<String> = emptySet(),
        val seats: List<TarockSeatDto> = emptyList(),
        val totals: List<Int> = emptyList(),
        val rounds: Int = 0,
    ) : TarockFrame
}

/** Tarock, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface TarockInput {
    @Serializable
    @SerialName("bid")
    data class Bid(val step: Int, val contract: TarockContract) : TarockInput

    @Serializable
    @SerialName("pass")
    data class Pass(val step: Int) : TarockInput

    @Serializable
    @SerialName("call")
    data class Call(val step: Int, val card: TarockCardDto) : TarockInput

    @Serializable
    @SerialName("half")
    data class Half(val step: Int, val index: Int) : TarockInput

    @Serializable
    @SerialName("giveUp")
    data class GiveUp(val step: Int) : TarockInput

    @Serializable
    @SerialName("layAway")
    data class LayAway(val step: Int, val cards: List<TarockCardDto>) : TarockInput

    @Serializable
    @SerialName("announce")
    data class Announce(val step: Int, val bonuses: Set<TarockTarget>, val doubles: Set<TarockTarget>) : TarockInput

    @Serializable
    @SerialName("play")
    data class Play(val step: Int, val card: TarockCardDto, @EncodeDefault(EncodeDefault.Mode.NEVER) val dropX: Float? = null, @EncodeDefault(EncodeDefault.Mode.NEVER) val dropY: Float? = null) : TarockInput

    @Serializable
    @SerialName("back")
    data object Back : TarockInput
}

@Serializable
data class TarockCardDto(val suit: TarockSuit, val rank: Int)

@Serializable
data class TarockSeatDto(
    val seat: Int,
    val userId: String? = null,
    val cardCount: Int = 0,
    val tricks: Int = 0,
    val goneSince: Long? = null,
    val isAway: Boolean = false,
)

@Serializable
data class TarockBidDto(val seat: Int, val contract: TarockContract? = null)

@Serializable
data class TarockPlayedCardDto(val seat: Int, val card: TarockCardDto, val dropX: Float? = null, val dropY: Float? = null)

@Serializable
data class TarockTrickDto(val winnerSeat: Int)

@Serializable
data class TarockAnnouncementDto(val bonus: TarockTarget, val seat: Int)

@Serializable
data class TarockDoubleDto(val target: TarockTarget, val seat: Int? = null, val factor: Int)

@Serializable
data class TarockOpenHandDto(val seat: Int, val cards: List<TarockCardDto>)

@Serializable
data class TarockResultDto(
    val contract: TarockContract,
    val declarerSeats: Set<Int> = emptySet(),
    val thirds: List<Int> = emptyList(),
    val isWon: Boolean = false,
    val lines: List<TarockScoreLineDto> = emptyList(),
    val changes: List<Int> = emptyList(),
)

@Serializable
data class TarockScoreLineDto(
    val target: TarockTarget,
    val isAnnounced: Boolean = false,
    val factor: Int = 1,
    val value: Int,
    val isForDeclarer: Boolean,
    val seat: Int? = null,
)

fun TarockMatch?.after(frame: TarockFrame): TarockMatch {
    val before = this ?: TarockMatch()
    return when (frame) {
        // The hand of the step before stays until the new one is there, it just can't be played from
        is TarockFrame.State -> before.copy(table = frame.toTable(), end = null)
        is TarockFrame.Hand -> before.copy(hand = frame.toHand())
        is TarockFrame.MatchEnd -> before.copy(end = TarockEnd(frame.winnerIds, frame.seats.map { it.toSeat() }, frame.totals, frame.rounds))
    }
}

fun TarockMove.toInput(): TarockInput = when (this) {
    is TarockMove.Bid -> TarockInput.Bid(step, contract)
    is TarockMove.Pass -> TarockInput.Pass(step)
    is TarockMove.Call -> TarockInput.Call(step, card.toDto())
    is TarockMove.TakeHalf -> TarockInput.Half(step, index)
    is TarockMove.GiveUp -> TarockInput.GiveUp(step)
    is TarockMove.LayAway -> TarockInput.LayAway(step, cards.map { it.toDto() })
    is TarockMove.Announce -> TarockInput.Announce(step, bonuses, doubles)
    is TarockMove.Play -> TarockInput.Play(step, card.toDto(), dropX = spot?.x, dropY = spot?.y)
    TarockMove.ComeBack -> TarockInput.Back
}

private fun TarockFrame.State.toTable() = TarockTable(
    step = step,
    round = round,
    rounds = rounds,
    phase = phase,
    phaseEndsAt = phaseEndsAt,
    seats = seats.map { it.toSeat() },
    currentSeat = currentSeat,
    forehandSeat = forehandSeat,
    highestBid = highestBid,
    highestSeat = highestSeat,
    passedSeats = passedSeats,
    bids = bids.map { TarockBid(it.seat, it.contract) },
    contract = contract,
    declarerSeat = declarerSeat,
    partnerSeat = partnerSeat,
    isDeclarerAlone = isAlone,
    calledCard = calledCard?.toCard(),
    isFourthKingCalled = isFourthKing,
    talon = talon.map { half -> half.map { it.toCard() } },
    chosenHalf = chosenHalf,
    openlyLaidAway = laidAwayOpen.map { it.toCard() },
    announcements = announcements.map { TarockAnnouncement(it.bonus, it.seat) },
    doubles = doubles.map { TarockDouble(it.target, it.seat, it.factor) },
    trick = table.map { TarockPlayedCard(it.seat, it.card.toCard(), cardSpotOf(it.dropX, it.dropY)) },
    lastWinnerSeat = lastTrick?.winnerSeat,
    talonCard = talonCard?.toCard(),
    openHands = openHands.associate { hand -> hand.seat to hand.cards.map { it.toCard() } },
    result = result?.toResult(),
    totals = totals,
)

private fun TarockFrame.Hand.toHand() = TarockHand(
    step = step,
    cards = cards.map { it.toCard() },
    isPartner = isPartner,
    playable = playable.map { it.toCard() }.toSet(),
    bids = bids,
    canPass = canPass,
    callable = callable.map { it.toCard() },
    canChooseHalf = canChooseHalf,
    canGiveUp = canGiveUp,
    layAwayCount = layAwayCount,
    canLayAway = canLayAway.map { it.toCard() }.toSet(),
    mustLayAway = mustLayAway.map { it.toCard() }.toSet(),
    canAnnounce = canAnnounce,
    canDouble = canDouble,
)

private fun TarockResultDto.toResult() = TarockResult(
    contract = contract,
    declarerSeats = declarerSeats,
    thirds = thirds,
    isWon = isWon,
    lines = lines.map { TarockScoreLine(it.target, it.isAnnounced, it.factor, it.value, it.isForDeclarer, it.seat) },
    changes = changes,
)

private fun TarockSeatDto.toSeat() = TarockSeat(seat, userId, cardCount, tricks, isConnected = goneSince == null, isAway = isAway)

private fun TarockCardDto.toCard() = TarockCard(suit, rank)

private fun TarockCard.toDto() = TarockCardDto(suit, rank)
