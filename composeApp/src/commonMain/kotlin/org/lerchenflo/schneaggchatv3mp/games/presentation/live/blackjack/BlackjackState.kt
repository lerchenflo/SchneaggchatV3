package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackMoveKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.moveMillis

/** An amount that belongs to one [round]. */
data class BlackjackBet(val round: Int, val amount: Int)

/** The own hand as it is before a move. Any move changes it, what the others do doesn't. */
data class BlackjackTurn(val round: Int, val hand: Int, val cardCount: Int, val handCount: Int)

data class BlackjackSentMove(val turn: BlackjackTurn, val kind: BlackjackMoveKind)

@Stable
data class BlackjackState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the first round begins. */
    val match: BlackjackMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** Put together from chips, but not bet yet. */
    val draftBet: BlackjackBet? = null,
    /** On its way to the server, 0 for sitting out. */
    val sentBet: BlackjackBet? = null,
    /** Round of the last answer about the insurance. */
    val insuranceSentRound: Int? = null,
    val sentMove: BlackjackSentMove? = null,
    /** Round of the last result that was tapped away. */
    val goOnSentRound: Int? = null,
) {
    val table: BlackjackTable? get() = match?.table

    /** Null for who only watches. */
    val ownSeat: BlackjackSeat? get() = table?.seatOf(ownUserId)

    /** Null while the computer or nobody plays the own seat. */
    private val playingSeat: BlackjackSeat? get() = ownSeat?.takeUnless { it.isOut || it.isAway }

    val canBet: Boolean get() = table?.phase == BlackjackPhase.BETTING && playingSeat != null

    /** What the bet button bets. */
    val shownBet: Int
        get() {
            val seat = ownSeat ?: return 0
            return draftBet?.takeIf { it.round == table?.round }?.amount ?: seat.placedBet?.takeIf { it > 0 } ?: usualBet
        }

    val usualBet: Int get() = ownSeat?.let { match?.usualBet(it) } ?: 0

    /** Else [usualBet] is only a proposal. */
    val hasLastBet: Boolean get() = ownUserId in match?.lastBets.orEmpty()

    /** Nobody may sit out twice in a row. */
    val canSitOut: Boolean get() = ownUserId !in match?.satOutIds.orEmpty()

    /** The bet that waits for the server's answer. */
    val pendingBet: Int? get() = sentBet?.takeIf { canBet && it.round == table?.round && it.amount != ownSeat?.placedBet }?.amount

    fun canAddChip(value: Int): Boolean = canBet && shownBet + value <= (ownSeat?.chips ?: 0)

    val isAskedForInsurance: Boolean
        get() = table?.phase == BlackjackPhase.INSURANCE && insuranceSentRound != table?.round &&
            playingSeat?.let { it.hands.isNotEmpty() && it.insurance == null && it.insurancePrice in 1..it.chips } == true

    /** Null while there is nothing to decide. */
    val ownTurn: BlackjackTurn?
        get() {
            val seat = playingSeat?.takeIf { table?.phase == BlackjackPhase.PLAYING } ?: return null
            val hand = seat.handToPlay ?: return null
            return BlackjackTurn(round = table?.round ?: return null, hand = seat.currentHand ?: return null, cardCount = hand.cards.size, handCount = seat.hands.size)
        }

    val possibleMoves: Set<BlackjackMoveKind> get() = if (ownTurn == null) emptySet() else ownSeat?.handToPlay?.possibleMoves.orEmpty()

    /** The move that waits for the server's answer: until then its button stays down and nothing else can be tapped. */
    val pendingMove: BlackjackMoveKind? get() = sentMove?.takeIf { it.turn == ownTurn }?.kind

    /** Whoever has no chips left is not asked. */
    val canGoOn: Boolean get() = table?.phase == BlackjackPhase.ROUND_DONE && playingSeat != null

    /** Has seen the result, also while the server doesn't know it yet. */
    val hasGoneOn: Boolean get() = ownSeat?.hasSeenResult == true || goOnSentRound != null && goOnSentRound == table?.round

    /** The whole time of the phase, or of one move. */
    val clockMillis: Long get() = table?.phaseMillis ?: lobby.moveMillis

    /** When the own time is up, or for who has nothing to do the time of everybody else. */
    val clockEndsAt: Long?
        get() = when (table?.phase) {
            BlackjackPhase.PLAYING -> ownSeat?.moveEndsAt ?: table?.phaseEndsAt
            BlackjackPhase.BETTING, BlackjackPhase.INSURANCE, BlackjackPhase.ROUND_DONE -> table?.phaseEndsAt
            BlackjackPhase.DEALER, null -> null
        }

    /** Somebody waits for the own answer. */
    val hasToAct: Boolean get() = ownTurn != null || isAskedForInsurance || canBet && ownSeat?.hasBet == false
}

sealed interface BlackjackAction {
    data class OnChipClick(val value: Int) : BlackjackAction
    data object OnClearBetClick : BlackjackAction

    /** The last bet again. */
    data object OnUsualBetClick : BlackjackAction
    data object OnAllInClick : BlackjackAction
    data object OnBetClick : BlackjackAction
    data object OnSitOutClick : BlackjackAction
    data class OnInsuranceClick(val isWanted: Boolean) : BlackjackAction
    data class OnMoveClick(val kind: BlackjackMoveKind) : BlackjackAction
    data object OnGoOnClick : BlackjackAction
    data object OnComeBackClick : BlackjackAction
    data object OnPlayAgainClick : BlackjackAction
    data object OnBackToLobbyClick : BlackjackAction
}
