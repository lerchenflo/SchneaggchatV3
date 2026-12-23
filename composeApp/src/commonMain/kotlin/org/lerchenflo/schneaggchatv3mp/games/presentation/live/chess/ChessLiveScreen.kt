package org.lerchenflo.schneaggchatv3mp.games.presentation.live.chess

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessColor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessEndReason
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessGameEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessPieceKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveBoardLayout
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveNextRoundButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.board.ResignButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.board.ResignDialog
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.board.RoundNumber
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.chess_check
import schneaggchatv3mp.composeapp.generated.resources.chess_draw_offered
import schneaggchatv3mp.composeapp.generated.resources.chess_end_agreed
import schneaggchatv3mp.composeapp.generated.resources.chess_end_checkmate
import schneaggchatv3mp.composeapp.generated.resources.chess_end_fifty_moves
import schneaggchatv3mp.composeapp.generated.resources.chess_end_material
import schneaggchatv3mp.composeapp.generated.resources.chess_end_repetition
import schneaggchatv3mp.composeapp.generated.resources.chess_end_resigned
import schneaggchatv3mp.composeapp.generated.resources.chess_end_stalemate
import schneaggchatv3mp.composeapp.generated.resources.chess_end_time
import schneaggchatv3mp.composeapp.generated.resources.chess_offer_draw
import schneaggchatv3mp.composeapp.generated.resources.chess_promotion_title
import schneaggchatv3mp.composeapp.generated.resources.chess_resign_title
import schneaggchatv3mp.composeapp.generated.resources.chess_wants_draw
import schneaggchatv3mp.composeapp.generated.resources.friend_request_accept
import schneaggchatv3mp.composeapp.generated.resources.live_end_forfeit
import schneaggchatv3mp.composeapp.generated.resources.live_game_chess_title
import schneaggchatv3mp.composeapp.generated.resources.live_invite_decline
import schneaggchatv3mp.composeapp.generated.resources.live_round_won
import schneaggchatv3mp.composeapp.generated.resources.live_your_turn
import schneaggchatv3mp.composeapp.generated.resources.tictactoe_draw
import schneaggchatv3mp.composeapp.generated.resources.tictactoe_turn
import schneaggchatv3mp.composeapp.generated.resources.tictactoe_winner

/** Keeps its height, so the board doesn't jump between two turns. */
private val CONTROLS_MIN_HEIGHT = 56.dp
private val PROMOTION_PIECE_SIZE = 56.dp
private val promotionKinds = listOf(ChessPieceKind.QUEEN, ChessPieceKind.ROOK, ChessPieceKind.BISHOP, ChessPieceKind.KNIGHT)

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun ChessLiveRoot(onBackClick: () -> Unit, viewModel: ChessLiveViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ChessLiveScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** The board between the two players and their clocks, and the winner at the end. */
@Composable
internal fun ChessLiveScreen(
    state: ChessLiveState,
    serverNow: () -> Long,
    onAction: (ChessLiveAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val table = state.table
    val end = state.match?.end
    val canResign = end == null && state.ownSeat != null && table?.roundOver == null
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        ActivityTitle(
            title = stringResource(Res.string.live_game_chess_title),
            onBackClick = onBackClick,
            actions = {
                if (canResign) {
                    // Not below the board: there a late tap on "Next round" would offer a draw
                    if (table?.drawOfferedBy == null) OfferDrawButton(onClick = { onAction(ChessLiveAction.OnOfferDrawClick) })
                    ResignButton(onClick = { onAction(ChessLiveAction.OnResignClick) })
                }
            },
        )
        when {
            end != null -> ChessLiveEnd(state = state, end = end, onAction = onAction)
            table != null -> PlayingContent(state = state, table = table, serverNow = serverNow, onAction = onAction)
            else -> Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) { CircularProgressIndicator() }
        }
    }
    if (state.isResignDialogShown && canResign) {
        ResignDialog(
            title = stringResource(Res.string.chess_resign_title),
            onDismiss = { onAction(ChessLiveAction.OnResignDismiss) },
            onConfirm = { onAction(ChessLiveAction.OnResignConfirm) },
        )
    }
    if (state.promotion != null) PromotionDialog(color = state.bottomColor, onAction = onAction)
}

@Composable
private fun OfferDrawButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(imageVector = Icons.Default.Handshake, contentDescription = stringResource(Res.string.chess_offer_draw))
    }
}

@Composable
private fun PlayingContent(state: ChessLiveState, table: ChessTable, serverNow: () -> Long, onAction: (ChessLiveAction) -> Unit) {
    val (ownSide, otherSide) = table.seats.partition { it.color == state.bottomColor }
    LiveBoardLayout(
        header = {
            if (table.bestOf > 1) RoundNumber(round = table.round, bestOf = table.bestOf)
            StatusLine(state = state, table = table)
            otherSide.forEach { ChessPlayerRow(state = state, table = table, seat = it, serverNow = serverNow) }
        },
        controls = {
            ownSide.forEach { ChessPlayerRow(state = state, table = table, seat = it, serverNow = serverNow) }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().heightIn(min = CONTROLS_MIN_HEIGHT)) {
                Controls(state = state, table = table, serverNow = serverNow, onAction = onAction)
            }
        },
    ) {
        // A new game is a new board: nothing slides over from the last one
        key(table.round) {
            ChessBoard(
                table = table,
                bottomColor = state.bottomColor,
                selected = state.selected,
                targets = state.targets,
                onSquareClick = { onAction(ChessLiveAction.OnSquareClick(it)) },
            )
        }
    }
}

/** Whose turn it is and whether the king is attacked, or who won the game and how. */
@Composable
private fun StatusLine(state: ChessLiveState, table: ChessTable) {
    val roundOver = table.roundOver
    val shownSeat = table.seats.find { it.seat == if (roundOver == null) table.currentSeat else roundOver.winnerSeat }
    val name = state.users[shownSeat?.userId]?.name.text()
    val isOwn = shownSeat != null && shownSeat.userId == state.ownUserId
    val title = when {
        roundOver != null && shownSeat == null -> stringResource(Res.string.tictactoe_draw)
        roundOver != null -> if (isOwn) stringResource(Res.string.live_round_won) else stringResource(Res.string.tictactoe_winner, name)
        isOwn -> stringResource(Res.string.live_your_turn)
        else -> stringResource(Res.string.tictactoe_turn, name)
    }
    val note = roundOver?.let { stringResource(it.reason.title) } ?: stringResource(Res.string.chess_check).takeIf { table.checkedSeat != null }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        // An empty line keeps the space
        Text(
            text = note.orEmpty(),
            style = MaterialTheme.typography.titleSmall,
            color = if (roundOver == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

private val ChessGameEnd.title: StringResource
    get() = when (this) {
        ChessGameEnd.CHECKMATE -> Res.string.chess_end_checkmate
        ChessGameEnd.TIME -> Res.string.chess_end_time
        ChessGameEnd.RESIGNED -> Res.string.chess_end_resigned
        ChessGameEnd.STALEMATE -> Res.string.chess_end_stalemate
        ChessGameEnd.REPETITION -> Res.string.chess_end_repetition
        ChessGameEnd.FIFTY_MOVES -> Res.string.chess_end_fifty_moves
        ChessGameEnd.MATERIAL -> Res.string.chess_end_material
        ChessGameEnd.AGREED -> Res.string.chess_end_agreed
    }

/** A draw offer during a game, the way to the next one after it. */
@Composable
private fun Controls(state: ChessLiveState, table: ChessTable, serverNow: () -> Long, onAction: (ChessLiveAction) -> Unit) {
    val ownSeat = state.ownSeat
    val nextAt = table.roundOver?.nextAt
    when {
        nextAt != null -> LiveNextRoundButton(
            nextAt = nextAt,
            hasContinued = ownSeat == null || state.continuedRound == table.round,
            serverNow = serverNow,
            onClick = { onAction(ChessLiveAction.OnContinueClick) },
        )
        table.roundOver != null -> Unit
        ownSeat == null -> LiveWatchingNote()
        table.drawOfferedBy == null -> Unit
        table.drawOfferedBy == ownSeat.seat -> Text(text = stringResource(Res.string.chess_draw_offered), color = MaterialTheme.colorScheme.onSurfaceVariant)
        else -> DrawOffer(name = state.users[table.seats.find { it.seat == table.drawOfferedBy }?.userId]?.name.text(), onAction = onAction)
    }
}

@Composable
private fun DrawOffer(name: String, onAction: (ChessLiveAction) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = stringResource(Res.string.chess_wants_draw, name), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NormalButton(text = stringResource(Res.string.live_invite_decline), onClick = { onAction(ChessLiveAction.OnDeclineDrawClick) }, primary = false)
            NormalButton(text = stringResource(Res.string.friend_request_accept), onClick = { onAction(ChessLiveAction.OnAcceptDrawClick) })
        }
    }
}

@Composable
private fun PromotionDialog(color: ChessColor, onAction: (ChessLiveAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(ChessLiveAction.OnPromotionDismiss) },
        title = { Text(stringResource(Res.string.chess_promotion_title)) },
        text = {
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                promotionKinds.forEach { kind ->
                    val name = stringResource(kind.title)
                    ChessPieceImage(
                        kind = kind,
                        color = color,
                        size = PROMOTION_PIECE_SIZE,
                        modifier = Modifier.clickable { onAction(ChessLiveAction.OnPromotionChosen(kind)) }.semantics { contentDescription = name },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { onAction(ChessLiveAction.OnPromotionDismiss) }) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun ChessLiveEnd(state: ChessLiveState, end: ChessEnd, onAction: (ChessLiveAction) -> Unit) {
    val loserName = end.seats.find { it.userId != end.winnerId }?.let { state.users[it.userId] }?.name.text()
    LiveMatchEnd(
        gameId = LiveGameId.CHESS_LIVE,
        lines = end.seats.sortedByDescending { it.userId == end.winnerId }.map { seat ->
            val user = state.users[seat.userId]
            LiveEndLine(
                place = if (end.winnerId == null || seat.userId == end.winnerId) 1 else 2,
                user = user,
                name = user?.name.text(),
                isOwn = seat.userId == state.ownUserId,
                score = seat.wins.toString(),
            )
        },
        winnerNames = listOfNotNull(end.winnerId).map { state.users[it]?.name.text() },
        isOwnWin = end.winnerId == state.ownUserId,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(ChessLiveAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(ChessLiveAction.OnBackToLobbyClick) },
        note = if (end.reason == ChessEndReason.FORFEIT) stringResource(Res.string.live_end_forfeit, loserName) else end.lastGameEnd?.let { stringResource(it.title) },
    )
}

@Preview
@Composable
private fun ChessLiveScreenPreview() {
    SchneaggchatTheme { ChessLiveScreen(state = previewChessState(), serverNow = { 0L }, onAction = {}, onBackClick = {}) }
}

@Preview
@Composable
private fun ChessLiveScreenDrawOfferPreview() {
    SchneaggchatTheme { ChessLiveScreen(state = previewChessState(drawOfferedBy = 1), serverNow = { 0L }, onAction = {}, onBackClick = {}) }
}

@Preview
@Composable
private fun PromotionDialogPreview() {
    SchneaggchatTheme { PromotionDialog(color = ChessColor.WHITE, onAction = {}) }
}

@Preview
@Composable
private fun ChessLiveEndPreview() {
    SchneaggchatTheme { ChessLiveEnd(state = previewChessState(), end = previewChessEnd, onAction = {}) }
}
