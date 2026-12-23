package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JASS_SEATS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCall
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassHand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby

/** Where a seat is on the screen, clockwise from the own one. */
enum class JassPlace { BOTTOM, LEFT, TOP, RIGHT }

@Stable
data class JassLiveState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the server has dealt. */
    val match: JassMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** Lifted out of the hand; the next tap plays it. */
    val selectedCard: JassCard? = null,
    val saysWeis: Boolean = true,
    /** Step of the last move sent: until the table moves on there is nothing more to do. */
    val sentStep: Int? = null,
) {
    val table: JassTable? get() = match?.table

    val hand: JassHand? get() = match?.hand

    val isHost: Boolean get() = lobby != null && lobby.hostId == ownUserId

    /** Null for who only watches. */
    val ownSeat: JassSeat? get() = table?.seatOf(ownUserId)

    /** Who watches sees the table from the first seat. */
    private val bottomSeat: Int get() = ownSeat?.seat ?: 0

    /** The team on the left of the score, for a player the own one. */
    val nearTeam: Int get() = bottomSeat % 2

    val isOwnTurn: Boolean get() = table?.let { it.currentSeat != null && it.currentSeat == ownSeat?.seat && it.step != sentStep } == true

    val canCall: Boolean get() = isOwnTurn && table?.phase == JassPhase.CALLING

    /** Empty while it is not the own turn to play a card. */
    val playableCards: Set<JassCard> get() = hand?.takeIf { isOwnTurn && it.step == table?.step }?.playable.orEmpty()

    val ownWeisPoints: Int get() = if (playableCards.isEmpty()) 0 else hand?.weisPoints ?: 0

    /** Sorted by suit; a card that already lies on the table is gone from the hand. */
    val ownCards: List<JassCard>
        get() {
            val played = table?.trick.orEmpty().map { it.card }.toSet()
            return hand?.cards.orEmpty().filter { it !in played }.sortedWith(compareBy({ it.suit }, { it.rank }))
        }

    fun placeOf(seat: Int): JassPlace = JassPlace.entries[(seat - bottomSeat + JASS_SEATS) % JASS_SEATS]
}

sealed interface JassLiveAction {
    data class OnCallClick(val call: JassCall) : JassLiveAction
    data object OnPushClick : JassLiveAction

    /** Lifts a card, or plays the one already lifted. */
    data class OnCardClick(val card: JassCard) : JassLiveAction
    data class OnSayWeisChange(val saysWeis: Boolean) : JassLiveAction
    data object OnComeBackClick : JassLiveAction
    data object OnBackToLobbyClick : JassLiveAction
}
