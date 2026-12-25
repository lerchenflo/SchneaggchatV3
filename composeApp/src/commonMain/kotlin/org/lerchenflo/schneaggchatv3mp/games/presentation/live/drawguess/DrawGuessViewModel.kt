package org.lerchenflo.schneaggchatv3mp.games.presentation.live.drawguess

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.presentation.drawing.DrawingTool
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers

/** Draw & Guess with everyone in the lobby. The server picks the words and checks the guesses. */
class DrawGuessViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(DrawGuessState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    /** One after the other: the pieces of a stroke must not overtake each other. */
    private val moves = Channel<DrawGuessMove>(Channel.UNLIMITED)

    init {
        repository.lobby.collectInto { copy(lobby = it) }
        repository.match.map { it as? DrawGuessMatch }.collectInto { withMatch(it) }
        repository.observePlayers(userIdentityRepository) { match -> (match as? DrawGuessMatch).playerIds() }.collectInto { copy(users = it) }
        viewModelScope.launch { for (move in moves) repository.play(move) }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: DrawGuessAction) {
        when (action) {
            is DrawGuessAction.OnWordClick -> play { DrawGuessMove.ChooseWord(it, action.index) }
            is DrawGuessAction.OnPieceDrawn -> play { DrawGuessMove.Draw(it, action.piece) }
            is DrawGuessAction.OnToolChange -> _state.update { it.copy(chosenTool = action.tool) }
            DrawGuessAction.OnPaperClick -> play { DrawGuessMove.PaintPaper(it, _state.value.tool.color) }
            DrawGuessAction.OnUndoClick -> play { DrawGuessMove.Undo(it) }
            DrawGuessAction.OnClearClick -> _state.update { it.copy(isAskingToClear = true) }
            DrawGuessAction.OnClearDismiss -> _state.update { it.copy(isAskingToClear = false) }
            DrawGuessAction.OnClearConfirm -> play { DrawGuessMove.Clear(it) }
            is DrawGuessAction.OnTextChange -> _state.update { it.copy(typed = action.text.take(DRAW_GUESS_MAX_LENGTH)) }
            DrawGuessAction.OnGuessClick -> sendGuess()
            DrawGuessAction.OnLikeClick -> play { DrawGuessMove.Like(it) }
            DrawGuessAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            DrawGuessAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: DrawGuessState.(T) -> DrawGuessState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    private fun DrawGuessMatch?.playerIds(): List<String> {
        if (this == null) return emptyList()
        return (scores.map { it.userId } + drawerId + news.map { it.userId } + end?.standings.orEmpty().map { it.userId }).filter { it.isNotEmpty() }.distinct()
    }

    /** Everybody starts a turn with a fresh pen and an empty line. */
    private fun DrawGuessState.withMatch(newMatch: DrawGuessMatch?): DrawGuessState =
        if (newMatch?.turn == match?.turn) copy(match = newMatch) else copy(match = newMatch, typed = "", chosenTool = DrawingTool(), isAskingToClear = false)

    private fun play(move: (turn: Int) -> DrawGuessMove) {
        val match = _state.value.match ?: return
        moves.trySend(move(match.turn))
    }

    private fun sendGuess() {
        val state = _state.value
        val text = state.typed.trim()
        if (!state.canGuess || text.isEmpty()) return
        _state.update { it.copy(typed = "") }
        play { DrawGuessMove.Guess(it, text) }
    }
}
