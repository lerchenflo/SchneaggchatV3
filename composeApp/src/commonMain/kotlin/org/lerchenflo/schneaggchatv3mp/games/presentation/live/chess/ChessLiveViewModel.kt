package org.lerchenflo.schneaggchatv3mp.games.presentation.live.chess

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessPieceKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessSquare
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessStep
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.board.withLastMoveShown
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** Chess against someone else. The server knows the rules and sends every allowed move with the turn. */
class ChessLiveViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ChessLiveState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    private val chessMatch: Flow<ChessMatch?> = repository.match.map { it as? ChessMatch }

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        chessMatch.withLastMoveShown { if (table?.roundOver != null && end != null) copy(end = null) else null }.collectInto { withMatch(it) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? ChessMatch).playerIds() }
            .collectInto { copy(users = it) }
        // A move sent right before the connection was lost may never have arrived
        repository.connection.filter { it == LiveConnectionState.CONNECTED }.collectInto { copy(sentTurn = null) }
        repository.refusals.collectInto { copy(sentTurn = null) }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: ChessLiveAction) {
        when (action) {
            is ChessLiveAction.OnSquareClick -> onSquareClick(action.square)
            is ChessLiveAction.OnPromotionChosen -> _state.value.promotion?.let { move(it, promoteTo = action.kind) }
            ChessLiveAction.OnPromotionDismiss -> _state.update { it.copy(promotion = null) }
            ChessLiveAction.OnOfferDrawClick -> play { ChessMove.OfferDraw(it.round, it.turn) }
            ChessLiveAction.OnAcceptDrawClick -> play { ChessMove.AcceptDraw(it.round, it.turn) }
            ChessLiveAction.OnDeclineDrawClick -> play { ChessMove.DeclineDraw(it.round, it.turn) }
            ChessLiveAction.OnContinueClick -> onContinueClick()
            ChessLiveAction.OnResignClick -> _state.update { it.copy(isResignDialogShown = true) }
            ChessLiveAction.OnResignDismiss -> _state.update { it.copy(isResignDialogShown = false) }
            ChessLiveAction.OnResignConfirm -> {
                _state.update { it.copy(isResignDialogShown = false) }
                play { ChessMove.Resign(it.round) }
            }
            ChessLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            ChessLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: ChessLiveState.(T) -> ChessLiveState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    private fun ChessLiveState.withMatch(newMatch: ChessMatch?): ChessLiveState = when {
        // The next match counts its turns and rounds from the start again
        newMatch == null -> ChessLiveState(ownUserId = ownUserId, lobby = lobby, users = users)
        // Only a draw offer or a lost connection: the own choice stays
        newMatch.table?.turn == table?.turn && newMatch.table?.roundOver == null -> copy(match = newMatch)
        // An open question whether to give up is about this game, not about the next one
        else -> copy(match = newMatch, selected = null, promotion = null, isResignDialogShown = isResignDialogShown && newMatch.table?.roundOver == null)
    }

    private fun onSquareClick(square: ChessSquare) {
        val state = _state.value
        val moves = state.table?.moves.orEmpty()
        if (!state.isOwnTurn) return
        val step = moves.find { it.from == state.selected && it.to == square }
        when {
            step == null -> _state.update { it.copy(selected = square.takeIf { it != state.selected && moves.any { move -> move.from == square } }) }
            step.promotes -> _state.update { it.copy(promotion = step) }
            else -> move(step)
        }
    }

    private fun move(step: ChessStep, promoteTo: ChessPieceKind? = null) {
        val state = _state.value
        val table = state.table ?: return
        if (!state.isOwnTurn) return
        _state.update { it.copy(sentTurn = table.turn, selected = null, promotion = null) }
        viewModelScope.launch {
            val isSent = repository.play(ChessMove.Step(table.round, table.turn, step, promoteTo))
            if (!isSent) _state.update { it.copy(sentTurn = null) }
        }
    }

    private fun play(createMove: (ChessTable) -> ChessMove) {
        val table = _state.value.table ?: return
        viewModelScope.launch { repository.play(createMove(table)) }
    }

    private fun onContinueClick() {
        val round = _state.value.table?.round ?: return
        _state.update { it.copy(continuedRound = round) }
        viewModelScope.launch { repository.continueAfterRound(round) }
    }

    private fun ChessMatch?.playerIds(): List<String> = (this?.table?.seats ?: this?.end?.seats).orEmpty().map { it.userId }
}
