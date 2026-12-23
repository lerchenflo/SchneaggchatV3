package org.lerchenflo.schneaggchatv3mp.games.presentation.live.chess

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessColor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessPieceKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessSquare
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessStep
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby

@Stable
data class ChessLiveState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the first game has started. */
    val match: ChessMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** Square of the own piece the next tap moves. */
    val selected: ChessSquare? = null,
    /** The pawn's move that waits for the choice of its new piece. */
    val promotion: ChessStep? = null,
    /** Turn of the last move sent: until the server answers there is nothing more to do. */
    val sentTurn: Int? = null,
    /** Game after which the player already wants to go on. */
    val continuedRound: Int? = null,
    val isResignDialogShown: Boolean = false,
) {
    val table: ChessTable? get() = match?.table

    /** Null for who only watches. */
    val ownSeat: ChessSeat? get() = table?.seatOf(ownUserId)

    val bottomColor: ChessColor get() = ownSeat?.color ?: ChessColor.WHITE

    val isOwnTurn: Boolean get() = table?.let { it.currentSeat != null && it.currentSeat == ownSeat?.seat && it.turn != sentTurn } == true

    /** Where the selected piece may go. */
    val targets: Set<ChessSquare> get() = table?.moves.orEmpty().filter { it.from == selected }.map { it.to }.toSet()
}

sealed interface ChessLiveAction {
    /** Selects an own piece, or moves the selected one. */
    data class OnSquareClick(val square: ChessSquare) : ChessLiveAction
    data class OnPromotionChosen(val kind: ChessPieceKind) : ChessLiveAction
    data object OnPromotionDismiss : ChessLiveAction
    data object OnOfferDrawClick : ChessLiveAction
    data object OnAcceptDrawClick : ChessLiveAction
    data object OnDeclineDrawClick : ChessLiveAction
    data object OnContinueClick : ChessLiveAction
    data object OnResignClick : ChessLiveAction
    data object OnResignDismiss : ChessLiveAction
    data object OnResignConfirm : ChessLiveAction
    data object OnPlayAgainClick : ChessLiveAction
    data object OnBackToLobbyClick : ChessLiveAction
}
