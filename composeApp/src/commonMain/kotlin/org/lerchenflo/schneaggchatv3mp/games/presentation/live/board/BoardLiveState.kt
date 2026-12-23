package org.lerchenflo.schneaggchatv3mp.games.presentation.live.board

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.tictactoe.Cell
import org.lerchenflo.schneaggchatv3mp.games.presentation.fourinarow.FourInARowTool

@Stable
data class BoardLiveState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the first round has started. */
    val match: BoardMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** Four in a Row: what the next tap on a column does instead of dropping a normal disc. */
    val armedTool: FourInARowTool? = null,
    /** Tic Tac Toe: the next tap on an enemy mark blows it up. */
    val isBombArmed: Boolean = false,
    /** Turn of the last move sent: until the server answers there is nothing more to do. */
    val sentTurn: Int? = null,
    /** Round after which the player already wants to go on. */
    val continuedRound: Int? = null,
    val isResignDialogShown: Boolean = false,
) {
    val table: BoardTable? get() = match?.table

    /** Null for who only watches. */
    val ownSeat: BoardSeat? get() = table?.seatOf(ownUserId)

    /** The own seat on the left; who watches sees them as they are. */
    val seatsInOrder: List<BoardSeat> get() = table?.seats.orEmpty().sortedByDescending { it.userId == ownUserId }

    val isOwnTurn: Boolean get() = table?.let { it.currentSeat != null && it.currentSeat == ownSeat?.seat && it.turn != sentTurn } == true
}

sealed interface BoardLiveAction {
    data class OnCellClick(val cell: Cell) : BoardLiveAction
    data class OnColumnClick(val column: Int) : BoardLiveAction

    /** Arms the bomb for the next tap, or puts it away again. */
    data object OnBombClick : BoardLiveAction

    /** Arms [tool] for the next tap, or puts it away again. */
    data class OnToolClick(val tool: FourInARowTool) : BoardLiveAction
    data object OnContinueClick : BoardLiveAction
    data object OnResignClick : BoardLiveAction
    data object OnResignDismiss : BoardLiveAction
    data object OnResignConfirm : BoardLiveAction
    data object OnPlayAgainClick : BoardLiveAction
    data object OnBackToLobbyClick : BoardLiveAction
}
