package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tarock

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Stable
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CardSpot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockContract
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockHand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockTarget
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardPlace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.cardPlaceOf

@Stable
data class TarockState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the server has dealt. */
    val match: TarockMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** Lifted out of the hand; the next tap plays it. */
    val selectedCard: TarockCard? = null,
    val selectedContract: TarockContract? = null,
    val selectedKing: TarockCard? = null,
    val selectedHalf: Int? = null,
    /** On the table to be laid away. */
    val laidAway: List<TarockCard> = emptyList(),
    val selectedBonuses: Set<TarockTarget> = emptySet(),
    val selectedDoubles: Set<TarockTarget> = emptySet(),
    /** Step of the last move sent: until the table moves on there is nothing more to do. */
    val sentStep: Int? = null,
) {
    val table: TarockTable? get() = match?.table

    val seats: List<TarockSeat> get() = (table?.seats ?: match?.end?.seats).orEmpty()

    /** Null for who only watches. */
    val ownSeat: TarockSeat? get() = table?.seatOf(ownUserId)

    /** Who watches sees the table from the first seat. */
    private val bottomSeat: Int get() = ownSeat?.seat ?: 0

    /** The own cards with what is allowed now, null while the table has already moved on or a move is on its way. */
    private val currentHand: TarockHand? get() = match?.hand?.takeIf { it.step == table?.step && it.step != sentStep }

    val isOwnTurn: Boolean get() = table?.let { it.currentSeat != null && it.currentSeat == ownSeat?.seat && it.step != sentStep } == true

    /** Everything the rules allow in the own turn, null in the turn of somebody else. */
    val options: TarockHand? get() = currentHand?.takeIf { isOwnTurn }

    /** Whoever won the trick may lead the next one while it still lies on the table. */
    val playableCards: Set<TarockCard> get() = currentHand?.playable.orEmpty()

    /**
     * The only card the rules allow in the own turn, it is played automatically. Null with a choice, during the pause after
     * a trick, and while the computer plays for the user.
     * Keywords: only card, last card, auto play, forced, turn, tarock
     */
    val onlyCard: TarockCard?
        get() = match?.hand
            ?.takeIf { it.step == table?.step && table?.currentSeat == ownSeat?.seat && ownSeat?.isAway == false }
            ?.playable?.singleOrNull()

    val canLayAway: Boolean get() = isOwnTurn && table?.phase == TarockPhase.LAYING_AWAY

    val canMove: Boolean get() = isOwnTurn || playableCards.isNotEmpty()

    /** What a tap in the hand does something with. */
    val usableCards: Set<TarockCard> get() = if (canLayAway) cardsToLayAway else playableCards

    /** Those that have to go come first, so they always find a spot. */
    private val cardsToLayAway: Set<TarockCard>
        get() = (options?.mustLayAway.orEmpty() - laidAway.toSet()).ifEmpty { options?.canLayAway.orEmpty() }

    /** Null as long as not everybody knows; the partner sees it in the own hand. */
    val partnerSeat: Int? get() = table?.partnerSeat ?: ownSeat?.seat?.takeIf { table?.contract != null && match?.hand?.isPartner == true }

    /** Sorted by suit, the tarocks at the end; a card that already lies on the table is gone from the hand. */
    val ownCards: List<TarockCard>
        get() {
            val gone = table?.trick.orEmpty().map { it.card }.toSet() + laidAway
            return match?.hand?.cards.orEmpty().filter { it !in gone }.sortedWith(compareBy({ it.suit }, { it.rank }))
        }

    /** The game goes counter-clockwise: the next one sits on the right. */
    fun placeOf(seat: Int): CardPlace = cardPlaceOf(clockwiseFromOwn = bottomSeat - seat, seatCount = table?.seats?.size ?: 0)
}

sealed interface TarockAction {
    data class OnContractClick(val contract: TarockContract) : TarockAction
    data object OnBidClick : TarockAction
    data object OnPassClick : TarockAction
    data class OnKingClick(val card: TarockCard) : TarockAction
    data object OnCallClick : TarockAction
    data class OnHalfClick(val index: Int) : TarockAction
    data object OnTakeHalfClick : TarockAction
    data object OnGiveUpClick : TarockAction

    /** A card on the table: takes it back into the hand. */
    data class OnLaidAwayCardClick(val card: TarockCard) : TarockAction
    data object OnLayAwayClick : TarockAction
    data class OnBonusClick(val target: TarockTarget) : TarockAction
    data class OnDoubleClick(val target: TarockTarget) : TarockAction
    data object OnAnnounceClick : TarockAction

    /** Lifts a card, or plays the one already lifted; puts it down while cards are laid away. */
    data class OnCardClick(val card: TarockCard) : TarockAction

    /** Plays the card right away, without lifting it first. */
    data class OnCardPullOut(val card: TarockCard, val spot: CardSpot?) : TarockAction
    data object OnComeBackClick : TarockAction
    data object OnPlayAgainClick : TarockAction
    data object OnBackToLobbyClick : TarockAction
}
