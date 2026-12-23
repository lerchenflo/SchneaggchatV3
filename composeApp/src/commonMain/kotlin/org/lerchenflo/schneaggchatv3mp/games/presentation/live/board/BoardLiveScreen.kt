package org.lerchenflo.schneaggchatv3mp.games.presentation.live.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardRoundOver
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveBoard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.title
import org.lerchenflo.schneaggchatv3mp.games.presentation.fourinarow.FourInARowBoard
import org.lerchenflo.schneaggchatv3mp.games.presentation.fourinarow.FourInARowTool
import org.lerchenflo.schneaggchatv3mp.games.presentation.fourinarow.TwistText
import org.lerchenflo.schneaggchatv3mp.games.presentation.fourinarow.TwistTools
import org.lerchenflo.schneaggchatv3mp.games.presentation.fourinarow.armedHint
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveBoardLayout
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMoveTimer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveNextRoundButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.playerColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.tictactoe.ChaosText
import org.lerchenflo.schneaggchatv3mp.games.presentation.tictactoe.TicTacToeBoard
import org.lerchenflo.schneaggchatv3mp.games.presentation.tictactoe.TicTacToeBombButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.fourinarow_round
import schneaggchatv3mp.composeapp.generated.resources.fourinarow_round_best_of
import schneaggchatv3mp.composeapp.generated.resources.fourinarow_time_up
import schneaggchatv3mp.composeapp.generated.resources.live_resign
import schneaggchatv3mp.composeapp.generated.resources.live_resign_message
import schneaggchatv3mp.composeapp.generated.resources.live_resign_title
import schneaggchatv3mp.composeapp.generated.resources.live_round_won
import schneaggchatv3mp.composeapp.generated.resources.live_your_turn
import schneaggchatv3mp.composeapp.generated.resources.tictactoe_bomb_armed
import schneaggchatv3mp.composeapp.generated.resources.tictactoe_draw
import schneaggchatv3mp.composeapp.generated.resources.tictactoe_turn
import schneaggchatv3mp.composeapp.generated.resources.tictactoe_winner

/** Tools and buttons below the board; keeps its height, so the board doesn't jump between two turns. */
private val CONTROLS_MIN_HEIGHT = 64.dp

/** Room for a hint of two lines and the news below it, for the same reason. */
private val STATUS_MIN_HEIGHT = 84.dp

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun BoardLiveRoot(onBackClick: () -> Unit, viewModel: BoardLiveViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BoardLiveScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** Tic Tac Toe or Four in a Row: both players, whose turn it is, the board, and the winner at the end. */
@Composable
internal fun BoardLiveScreen(
    state: BoardLiveState,
    serverNow: () -> Long,
    onAction: (BoardLiveAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val table = state.table
    val end = state.match?.end
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        ActivityTitle(
            title = stringResource(state.lobby?.gameId.title),
            onBackClick = onBackClick,
            actions = { if (end == null && state.ownSeat != null) ResignButton(onClick = { onAction(BoardLiveAction.OnResignClick) }) },
        )
        when {
            end != null -> BoardLiveEnd(state = state, end = end, onAction = onAction)
            table != null -> PlayingContent(state = state, table = table, serverNow = serverNow, onAction = onAction)
            else -> Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) { CircularProgressIndicator() }
        }
    }
    if (state.isResignDialogShown && end == null) {
        ResignDialog(
            title = stringResource(Res.string.live_resign_title),
            onDismiss = { onAction(BoardLiveAction.OnResignDismiss) },
            onConfirm = { onAction(BoardLiveAction.OnResignConfirm) },
        )
    }
}

@Composable
internal fun ResignButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(imageVector = Icons.Default.Flag, contentDescription = stringResource(Res.string.live_resign))
    }
}

@Composable
private fun PlayingContent(state: BoardLiveState, table: BoardTable, serverNow: () -> Long, onAction: (BoardLiveAction) -> Unit) {
    LiveBoardLayout(
        header = {
            LiveMoveTimer(turnEndsAt = table.turnEndsAt.takeIf { table.currentSeat != null }, lobby = state.lobby, serverNow = serverNow)
            BoardPlayers(state = state, table = table, serverNow = serverNow)
            RoundNumber(round = table.round, bestOf = table.bestOf)
            StatusLine(state = state, table = table)
        },
        controls = {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().heightIn(min = CONTROLS_MIN_HEIGHT)) {
                Controls(state = state, table = table, serverNow = serverNow, onAction = onAction)
            }
        },
    ) {
        // A new round is a new board: nothing slides over from the last one
        key(table.round) { Board(state = state, board = table.board, onAction = onAction) }
    }
}

@Composable
internal fun RoundNumber(round: Int, bestOf: Int) {
    Text(
        text = if (bestOf == 1) stringResource(Res.string.fourinarow_round, round) else stringResource(Res.string.fourinarow_round_best_of, round, bestOf),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Whose turn it is or who won the round, and below it what the board does by itself. */
@Composable
private fun StatusLine(state: BoardLiveState, table: BoardTable) {
    val shownSeat = if (table.roundOver == null) table.currentSeat else table.roundOver.winnerSeat
    val name = state.users[table.seats.find { it.seat == shownSeat }?.userId]?.name.text()
    val isOwn = shownSeat != null && shownSeat == state.ownSeat?.seat
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().heightIn(min = STATUS_MIN_HEIGHT)) {
        Text(
            text = when {
                table.roundOver != null -> roundOverText(table.roundOver, name, isOwn)
                isOwn -> ownTurnText(state)
                else -> stringResource(Res.string.tictactoe_turn, name)
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = shownSeat?.let { playerColor(it) } ?: MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        if (table.roundOver == null) BoardNews(state = state, table = table)
    }
}

@Composable
private fun roundOverText(roundOver: BoardRoundOver, winnerName: String, isOwnWin: Boolean): String = when {
    roundOver.winnerSeat == null -> stringResource(Res.string.tictactoe_draw)
    isOwnWin -> stringResource(Res.string.live_round_won)
    else -> stringResource(Res.string.tictactoe_winner, winnerName)
}

@Composable
private fun ownTurnText(state: BoardLiveState): String = when {
    state.isBombArmed -> stringResource(Res.string.tictactoe_bomb_armed)
    state.armedTool != null -> stringResource(armedHint(state.armedTool))
    else -> stringResource(Res.string.live_your_turn)
}

/** What happened without a move: a twist, or a turn nobody used. */
@Composable
private fun BoardNews(state: BoardLiveState, table: BoardTable) {
    when (val board = table.board) {
        is LiveBoard.TicTacToe -> ChaosText(shift = board.round.lastShift, turnsUntilShift = board.turnsUntilShift)
        is LiveBoard.FourInARow -> {
            val skipped = table.seats.find { it.seat == board.round.lastSkippedPlayer }
            if (skipped != null) {
                Text(
                    text = stringResource(Res.string.fourinarow_time_up, state.users[skipped.userId]?.name.text()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            TwistText(twist = board.round.lastTwist, turnsUntilTwist = board.turnsUntilTwist)
        }
    }
}

@Composable
private fun Board(state: BoardLiveState, board: LiveBoard, onAction: (BoardLiveAction) -> Unit) {
    when (board) {
        is LiveBoard.TicTacToe -> TicTacToeBoard(
            round = board.round,
            bombArmed = state.isBombArmed,
            onCellClick = { onAction(BoardLiveAction.OnCellClick(it)) },
            isEnabled = state.isOwnTurn,
        )
        is LiveBoard.FourInARow -> FourInARowBoard(
            round = board.round,
            popOutArmed = state.armedTool == FourInARowTool.PopOut,
            onColumnClick = { onAction(BoardLiveAction.OnColumnClick(it)) },
            isEnabled = state.isOwnTurn,
        )
    }
}

/** The twists' tools during a round, the way to the next one after it. */
@Composable
private fun Controls(state: BoardLiveState, table: BoardTable, serverNow: () -> Long, onAction: (BoardLiveAction) -> Unit) {
    val ownSeat = state.ownSeat
    if (table.roundOver != null) {
        val nextAt = table.roundOver.nextAt ?: return
        LiveNextRoundButton(
            nextAt = nextAt,
            hasContinued = ownSeat == null || state.continuedRound == table.round,
            serverNow = serverNow,
            onClick = { onAction(BoardLiveAction.OnContinueClick) },
        )
        return
    }
    if (ownSeat == null) {
        LiveWatchingNote()
        return
    }
    when (val board = table.board) {
        is LiveBoard.TicTacToe -> if (board.round.config.bombs) {
            TicTacToeBombButton(
                round = board.round,
                player = ownSeat.seat,
                isArmed = state.isBombArmed,
                onClick = { onAction(BoardLiveAction.OnBombClick) },
                isEnabled = state.isOwnTurn,
            )
        }
        is LiveBoard.FourInARow -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            TwistTools(
                round = board.round,
                player = ownSeat.seat,
                armedTool = state.armedTool,
                onToolClick = { onAction(BoardLiveAction.OnToolClick(it)) },
                isEnabled = state.isOwnTurn,
            )
        }
    }
}

@Composable
internal fun ResignDialog(title: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(stringResource(Res.string.live_resign_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(Res.string.live_resign)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
        },
    )
}

@Preview
@Composable
private fun BoardLiveScreenTicTacToePreview() {
    SchneaggchatTheme { BoardLiveScreen(state = previewTicTacToeState(), serverNow = { 0L }, onAction = {}, onBackClick = {}) }
}

@Preview
@Composable
private fun BoardLiveScreenFourInARowPreview() {
    SchneaggchatTheme { BoardLiveScreen(state = previewFourInARowState(), serverNow = { 0L }, onAction = {}, onBackClick = {}) }
}

@Preview
@Composable
private fun ResignDialogPreview() {
    SchneaggchatTheme { ResignDialog(title = stringResource(Res.string.live_resign_title), onDismiss = {}, onConfirm = {}) }
}
