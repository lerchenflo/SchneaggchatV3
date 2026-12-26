package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackBank
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackHand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackHandState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackMoveKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackRank
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackSuit
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackTable

/** What a match began with before it could be chosen. */
private const val USUAL_START_CHIPS = 1_000
private const val USUAL_BET_STEP = 10

/** Blackjack, server to app. Phases, states and cards are texts, so one the app doesn't know costs no whole frame. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface BlackjackFrame {
    @Serializable
    @SerialName("state")
    data class State(
        val step: Int = 0,
        val round: Int = 1,
        val rounds: Int = 1,
        val phase: String = "",
        val phaseEndsAt: Long? = null,
        val lasts: Long? = null,
        val startChips: Int = USUAL_START_CHIPS,
        val betStep: Int = USUAL_BET_STEP,
        val dealer: BlackjackDealerDto? = null,
        val seats: List<BlackjackSeatDto> = emptyList(),
        val shoeShare: Double = 1.0,
        val isShuffled: Boolean = false,
    ) : BlackjackFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(val winnerIds: Set<String> = emptySet(), val places: List<BlackjackPlaceDto> = emptyList()) : BlackjackFrame
}

/** Blackjack, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface BlackjackInput {
    @Serializable
    @SerialName("bet")
    data class Bet(val round: Int, val amount: Int) : BlackjackInput

    @Serializable
    @SerialName("insure")
    data class Insure(val round: Int, val isWanted: Boolean) : BlackjackInput

    @Serializable
    @SerialName("move")
    data class Move(val round: Int, val hand: Int, val number: Int, val kind: BlackjackMoveKind) : BlackjackInput

    @Serializable
    @SerialName("next")
    data class Next(val round: Int) : BlackjackInput

    @Serializable
    @SerialName("back")
    data object Back : BlackjackInput
}

/** The value also comes along, but the app counts the cards itself. */
@Serializable
data class BlackjackDealerDto(
    val cards: List<BlackjackCardDto?> = emptyList(),
    val isBlackjack: Boolean = false,
    val isBust: Boolean = false,
)

@Serializable
data class BlackjackSeatDto(
    val seat: Int = 0,
    val userId: String = "",
    val chips: Int = 0,
    val hasBet: Boolean = false,
    val bet: Int? = null,
    val isSittingOut: Boolean = false,
    val insurance: Int? = null,
    val hands: List<BlackjackHandDto> = emptyList(),
    val moveEndsAt: Long? = null,
    val currentHand: Int? = null,
    val gained: Int? = null,
    val place: Int = 1,
    val isOut: Boolean = false,
    val goneSince: Long? = null,
    val isAway: Boolean = false,
    val hasSeenResult: Boolean = false,
)

@Serializable
data class BlackjackHandDto(
    val cards: List<BlackjackCardDto> = emptyList(),
    val bet: Int = 0,
    val state: String = "",
    val gained: Int? = null,
    val canHit: Boolean = false,
    val canDouble: Boolean = false,
    val canSplit: Boolean = false,
)

@Serializable
data class BlackjackCardDto(val id: Int = 0, val suit: String = "", val rank: String = "")

@Serializable
data class BlackjackPlaceDto(val userId: String = "", val place: Int = 1, val chips: Int = 0, val balance: Int? = null, val best: Int = 0, val blackjacks: Int = 0)

fun BlackjackMatch?.after(frame: BlackjackFrame): BlackjackMatch {
    val before = this ?: BlackjackMatch()
    return when (frame) {
        is BlackjackFrame.State -> before.withTable(frame.toTable())
        is BlackjackFrame.MatchEnd -> before.copy(
            end = BlackjackEnd(
                winnerIds = frame.winnerIds,
                standings = frame.places.map { BlackjackStanding(it.userId, it.place, it.chips, it.balance, it.best, it.blackjacks) }.sortedBy { it.place },
            ),
        )
    }
}

fun BlackjackMove.toInput(): BlackjackInput = when (this) {
    is BlackjackMove.Bet -> BlackjackInput.Bet(round, amount)
    is BlackjackMove.Insure -> BlackjackInput.Insure(round, isWanted)
    is BlackjackMove.Play -> BlackjackInput.Move(round, hand, number = cardCount, kind)
    is BlackjackMove.GoOn -> BlackjackInput.Next(round)
    BlackjackMove.ComeBack -> BlackjackInput.Back
}

private fun BlackjackFrame.State.toTable() = BlackjackTable(
    step = step,
    round = round,
    rounds = rounds,
    // Then there is nothing to do but to watch
    phase = BlackjackPhase.entries.find { it.name == phase } ?: BlackjackPhase.DEALER,
    phaseEndsAt = phaseEndsAt,
    phaseMillis = lasts,
    startChips = startChips,
    betStep = betStep.coerceAtLeast(1),
    bank = dealer?.toBank() ?: BlackjackBank(),
    seats = seats.map { it.toSeat() }.sortedBy { it.seat },
    shoeShare = shoeShare.toFloat().coerceIn(0f, 1f),
    isShuffled = isShuffled,
)

private fun BlackjackDealerDto.toBank() = BlackjackBank(cards = cards.map { it?.toCard() }, isBlackjack = isBlackjack, isBust = isBust)

private fun BlackjackSeatDto.toSeat() = BlackjackSeat(
    seat = seat,
    userId = userId,
    chips = chips,
    hasBet = hasBet,
    bet = bet,
    isSittingOut = isSittingOut,
    insurance = insurance,
    hands = hands.map { it.toHand() },
    moveEndsAt = moveEndsAt,
    currentHand = currentHand,
    gained = gained,
    place = place,
    isOut = isOut,
    isConnected = goneSince == null,
    isAway = isAway,
    hasSeenResult = hasSeenResult,
)

private fun BlackjackHandDto.toHand(): BlackjackHand {
    val shownState = BlackjackHandState.entries.find { it.name == state } ?: BlackjackHandState.STANDING
    return BlackjackHand(
        cards = cards.mapNotNull { it.toCard() },
        bet = bet,
        state = shownState,
        gained = gained,
        possibleMoves = if (shownState == BlackjackHandState.PLAYING) possibleMoves() else emptySet(),
    )
}

/** Standing is always possible. */
private fun BlackjackHandDto.possibleMoves(): Set<BlackjackMoveKind> = setOfNotNull(
    BlackjackMoveKind.HIT.takeIf { canHit },
    BlackjackMoveKind.STAND,
    BlackjackMoveKind.DOUBLE.takeIf { canDouble },
    BlackjackMoveKind.SPLIT.takeIf { canSplit },
)

/** Null for a card the app doesn't know. */
private fun BlackjackCardDto.toCard(): BlackjackCard? {
    val knownSuit = BlackjackSuit.entries.find { it.name == suit } ?: return null
    val knownRank = BlackjackRank.entries.find { it.sign == rank } ?: return null
    return BlackjackCard(id, knownSuit, knownRank)
}
