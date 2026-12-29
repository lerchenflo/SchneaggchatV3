package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggo

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CardSpot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoColor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoHand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoTable

/** What is still to be picked before [card] can be played. */
data class SchneaggoPick(val card: SchneaggoCard, val color: SchneaggoColor? = null, val spot: CardSpot? = null)

@Stable
data class SchneaggoState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the server has dealt. */
    val match: SchneaggoMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** Lifted out of the hand; the next tap plays it. */
    val selectedCard: SchneaggoCard? = null,
    /** A black card waits for its color, and a jump then for its target. */
    val startedPick: SchneaggoPick? = null,
    /** Step of the last move sent: until the table moves on there is nothing more to do. */
    val sentStep: Int? = null,
) {
    val table: SchneaggoTable? get() = match?.table

    /** Null for who only watches. */
    val ownSeat: SchneaggoSeat? get() = table?.seatOf(ownUserId)

    /** Everything the rules allow, null while the table has already moved on or a move is on its way. */
    val options: SchneaggoHand? get() = match?.hand?.takeIf { it.step == table?.step && it.step != sentStep }

    val isOwnTurn: Boolean get() = options != null && table?.currentSeat != null && table?.currentSeat == ownSeat?.seat

    val playableCards: Set<SchneaggoCard> get() = options?.playable.orEmpty()

    /**
     * The last card in the hand when it fits in the own turn, it is played automatically. Null with more cards, because the
     * player may also draw instead, for a card that needs a color, and while the computer plays for the user.
     * Keywords: only card, last card, auto play, single, turn, schneaggo
     */
    val lastCard: SchneaggoCard?
        get() = match?.hand
            ?.takeIf { it.step == table?.step && table?.currentSeat == ownSeat?.seat && ownSeat?.isAway == false }
            ?.takeIf { it.cards.size == 1 }
            ?.playable?.singleOrNull()?.takeIf { !it.needsColor }

    val throwableCards: Set<SchneaggoCard> get() = options?.throwable.orEmpty()

    /** What a tap in the hand does something with. */
    val usableCards: Set<SchneaggoCard> get() = playableCards + throwableCards

    /** Nothing fits: the pile is the only way on. */
    val hasToDraw: Boolean get() = options?.canDraw == true && playableCards.isEmpty()

    val ownCards: List<SchneaggoCard> get() = match?.hand?.sortedCards.orEmpty()

    val pick: SchneaggoPick? get() = startedPick?.takeIf { it.card in playableCards }

    /** Who else forgot to call out. */
    val catchableSeats: List<SchneaggoSeat> get() = if (ownSeat == null) emptyList() else table?.seats.orEmpty().filter { it.isCatchable && it.userId != ownUserId }
}

sealed interface SchneaggoAction {
    /** Lifts a card, or plays the one already lifted. */
    data class OnCardClick(val card: SchneaggoCard) : SchneaggoAction

    /** Plays the card right away, without lifting it first. */
    data class OnCardPullOut(val card: SchneaggoCard, val spot: CardSpot?) : SchneaggoAction
    data class OnColorClick(val color: SchneaggoColor) : SchneaggoAction
    data class OnTargetClick(val seat: Int) : SchneaggoAction
    data object OnCancelPickClick : SchneaggoAction
    data object OnDrawClick : SchneaggoAction

    /** Keeps the card just drawn. */
    data object OnPassClick : SchneaggoAction
    data object OnCallClick : SchneaggoAction
    data class OnCatchClick(val seat: Int) : SchneaggoAction
    data object OnComeBackClick : SchneaggoAction
    data object OnPlayAgainClick : SchneaggoAction
    data object OnBackToLobbyClick : SchneaggoAction
}
