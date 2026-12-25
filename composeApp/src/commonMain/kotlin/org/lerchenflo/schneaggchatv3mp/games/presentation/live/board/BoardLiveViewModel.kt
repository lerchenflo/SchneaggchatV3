package org.lerchenflo.schneaggchatv3mp.games.presentation.live.board

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.FourInARowEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.FourInARowMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveBoard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.tictactoe.Cell
import org.lerchenflo.schneaggchatv3mp.games.domain.tictactoe.TicTacToeEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.tictactoe.TicTacToeMove
import org.lerchenflo.schneaggchatv3mp.games.presentation.fourinarow.FourInARowTool
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** How long the last line of a match stays on the board before the end takes over. */
private val LAST_MOVE_SHOWN = 3.seconds

/**
 * Tic Tac Toe and Four in a Row against someone else. The server plays the rules; the engines of the
 * offline games are only asked whether a tap is a move at all.
 */
class BoardLiveViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(BoardLiveState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    private val ticTacToe = TicTacToeEngine()
    private val fourInARow = FourInARowEngine()

    private val boardMatch: Flow<BoardMatch?> = repository.match.map { it as? BoardMatch }

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        boardMatch.withLastMoveShown { if (table?.roundOver != null && end != null) copy(end = null) else null }.collectInto { withMatch(it) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? BoardMatch).playerIds() }
            .collectInto { copy(users = it) }
        // A move sent right before the connection was lost may never have arrived
        repository.connection.filter { it == LiveConnectionState.CONNECTED }.collectInto { copy(sentTurn = null) }
        repository.refusals.collectInto { copy(sentTurn = null) }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: BoardLiveAction) {
        when (action) {
            is BoardLiveAction.OnCellClick -> onCellClick(action.cell)
            is BoardLiveAction.OnColumnClick -> onColumnClick(action.column)
            BoardLiveAction.OnBombClick -> _state.update { it.copy(isBombArmed = !it.isBombArmed) }
            is BoardLiveAction.OnToolClick -> _state.update { it.copy(armedTool = action.tool.takeIf { tool -> tool != it.armedTool }) }
            BoardLiveAction.OnContinueClick -> onContinueClick()
            BoardLiveAction.OnResignClick -> _state.update { it.copy(isResignDialogShown = true) }
            BoardLiveAction.OnResignDismiss -> _state.update { it.copy(isResignDialogShown = false) }
            BoardLiveAction.OnResignConfirm -> onResignConfirm()
            BoardLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            BoardLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: BoardLiveState.(T) -> BoardLiveState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    private fun BoardLiveState.withMatch(newMatch: BoardMatch?): BoardLiveState = when {
        // The next match counts its turns and rounds from the start again
        newMatch == null -> BoardLiveState(ownUserId = ownUserId, lobby = lobby, users = users)
        newMatch.table?.turn == table?.turn && newMatch.table?.roundOver == null -> copy(match = newMatch)
        // An open question whether to give up is about this game, not about the next one
        else -> copy(match = newMatch, armedTool = null, isBombArmed = false, isResignDialogShown = isResignDialogShown && newMatch.table?.roundOver == null)
    }

    private fun onCellClick(cell: Cell) {
        val round = (_state.value.table?.board as? LiveBoard.TicTacToe)?.round ?: return
        val move = if (_state.value.isBombArmed) TicTacToeMove.Bomb(cell) else TicTacToeMove.Place(cell)
        if (ticTacToe.apply(round, move) == round) return
        move { table -> BoardMove.TicTacToe(table.round, table.turn, move) }
    }

    private fun onColumnClick(column: Int) {
        val round = (_state.value.table?.board as? LiveBoard.FourInARow)?.round ?: return
        val move = when (val tool = _state.value.armedTool) {
            FourInARowTool.PopOut -> FourInARowMove.PopOut(column)
            is FourInARowTool.Power -> FourInARowMove.Drop(column, tool.power)
            null -> FourInARowMove.Drop(column)
        }
        if (fourInARow.apply(round, move) == round) return
        move { table -> BoardMove.FourInARow(table.round, table.turn, move) }
    }

    private fun move(createMove: (BoardTable) -> BoardMove) {
        val state = _state.value
        val table = state.table ?: return
        if (!state.isOwnTurn) return
        _state.update { it.copy(sentTurn = table.turn) }
        viewModelScope.launch {
            val isSent = repository.play(createMove(table))
            if (!isSent) _state.update { it.copy(sentTurn = null) }
        }
    }

    private fun onContinueClick() {
        val round = _state.value.table?.round ?: return
        _state.update { it.copy(continuedRound = round) }
        viewModelScope.launch { repository.continueAfterRound(round) }
    }

    private fun onResignConfirm() {
        _state.update { it.copy(isResignDialogShown = false) }
        viewModelScope.launch { repository.play(BoardMove.Resign) }
    }

    private fun BoardMatch?.playerIds(): List<String> = (this?.table?.seats ?: this?.end?.seats).orEmpty().map { it.userId }
}

/** The end comes right behind the last move, which nobody would see otherwise. [beforeEnd] null: nothing to show first. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun <T : Any> Flow<T?>.withLastMoveShown(beforeEnd: T.() -> T?): Flow<T?> = transformLatest { match ->
    match?.beforeEnd()?.let {
        emit(it)
        delay(LAST_MOVE_SHOWN)
    }
    emit(match)
}
