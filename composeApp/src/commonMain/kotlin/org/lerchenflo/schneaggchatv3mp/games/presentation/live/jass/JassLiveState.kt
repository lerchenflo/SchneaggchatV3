package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CardSpot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCall
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassHand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassRank
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSuit
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardPlace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.cardPlaceOf

private val WELI = JassCard(JassSuit.SCHELLEN, JassRank.SIX)

@Stable
data class JassLiveState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the server has dealt. */
    val match: JassMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** Lifted out of the hand; the next tap plays it. */
    val selectedCard: JassCard? = null,
    /** Has to be said before the first card, else it is lost. */
    val saysWeis: Boolean = false,
    /** Steigern: what the solo player has put on the table, at first the cards from the middle. */
    val laidAway: List<JassCard> = emptyList(),
    /** Steigern: the card the highest bidder wants from somebody, to swap or to find a partner. */
    val wishedCard: JassCard? = null,
    /** Step of the last move sent: until the table moves on there is nothing more to do. */
    val sentStep: Int? = null,
) {
    val table: JassTable? get() = match?.table

    val seats: List<JassSeat> get() = (table?.seats ?: match?.end?.seats).orEmpty()

    val hand: JassHand? get() = match?.hand

    /** Null for who only watches. */
    val ownSeat: JassSeat? get() = table?.seatOf(ownUserId)

    /** Who watches sees the table from the first seat. */
    private val bottomSeat: Int get() = ownSeat?.seat ?: 0

    /** The team on the left of the score, for a player the own one. */
    val nearTeam: Int get() = ownSeat?.team ?: 0

    val isOwnTurn: Boolean get() = table?.let { it.currentSeat != null && it.currentSeat == ownSeat?.seat && it.step != sentStep } == true

    val canCall: Boolean get() = isOwnTurn && table?.phase == JassPhase.CALLING

    val canBid: Boolean get() = isOwnTurn && table?.phase == JassPhase.BIDDING

    val canLayAway: Boolean get() = isOwnTurn && table?.phase == JassPhase.LAYING_AWAY

    /** Empty while no card can be played. Whoever won the trick may lead the next one while it still lies on the table. */
    val playableCards: Set<JassCard> get() = hand?.takeIf { it.step == table?.step && it.step != sentStep }?.playable.orEmpty()

    /**
     * The only card the rules allow in the own turn, it is played automatically. Null with a choice, during the pause after
     * a trick, while the computer plays for the user, and as long as a Weis could still be said, because it would be lost.
     * Keywords: only card, last card, auto play, forced, weis, turn
     */
    val onlyCard: JassCard?
        get() = hand
            ?.takeIf { it.step == table?.step && table?.currentSeat == ownSeat?.seat && ownSeat?.isAway == false }
            ?.takeIf { it.weisPoints == 0 || saysWeis }
            ?.playable?.singleOrNull()

    /** The own turn, or a card can already be played during the pause after a trick. */
    val canMove: Boolean get() = isOwnTurn || playableCards.isNotEmpty()

    val ownWeisPoints: Int get() = if (playableCards.isEmpty()) 0 else hand?.weisPoints ?: 0

    val canSwap: Boolean get() = isOwnTurn && table?.phase == JassPhase.SWAPPING

    val canCallPartner: Boolean get() = isOwnTurn && table?.phase == JassPhase.CALLING_PARTNER

    /** What a tap in the hand does something with. */
    val usableCards: Set<JassCard> get() = if (canLayAway || canSwap) ownCards.toSet() else playableCards

    /** Steigern for five: every card in the game but the own ones, by suit. The Weli is out. */
    val wishableCards: List<List<JassCard>>
        get() = JassSuit.entries.map { suit ->
            JassRank.entries.map { JassCard(suit, it) }.filter { it != WELI && it !in hand?.cards.orEmpty() }
        }

    /** Sorted by suit; a card that already lies on the table is gone from the hand. */
    val ownCards: List<JassCard>
        get() {
            val played = table?.trick.orEmpty().map { it.card }.toSet() + laidAway
            return hand?.cards.orEmpty().filter { it !in played }.sortedWith(compareBy({ it.suit }, { it.rank }))
        }

    fun placeOf(seat: Int): CardPlace = cardPlaceOf(clockwiseFromOwn = seat - bottomSeat, seatCount = table?.seats?.size ?: 0)
}

sealed interface JassLiveAction {
    data class OnCallClick(val call: JassCall) : JassLiveAction
    data object OnPushClick : JassLiveAction
    data class OnBidClick(val points: Int) : JassLiveAction
    data object OnPassClick : JassLiveAction

    /** A card on the table: takes it into the hand, or changes it for the one lifted there. */
    data class OnLaidAwayCardClick(val card: JassCard) : JassLiveAction
    data object OnLayAwayClick : JassLiveAction
    data class OnWishClick(val card: JassCard) : JassLiveAction
    data object OnSwapClick : JassLiveAction
    data object OnCallPartnerClick : JassLiveAction

    /** Lifts a card, or plays the one already lifted. */
    data class OnCardClick(val card: JassCard) : JassLiveAction

    /** Plays the card right away, without lifting it first. */
    data class OnCardPullOut(val card: JassCard, val spot: CardSpot?) : JassLiveAction
    data object OnSayWeisClick : JassLiveAction
    data object OnComeBackClick : JassLiveAction
    data object OnPlayAgainClick : JassLiveAction
    data object OnBackToLobbyClick : JassLiveAction
}
