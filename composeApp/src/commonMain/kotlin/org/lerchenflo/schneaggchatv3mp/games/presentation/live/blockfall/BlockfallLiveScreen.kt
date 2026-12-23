package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blockfall

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallBattle
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TETRIS_COLUMNS
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TETRIS_ROWS
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisGame
import org.lerchenflo.schneaggchatv3mp.games.presentation.formatGameTime
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveBoardLayout
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveRoundCountdown
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveStatusValue
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.games.presentation.tetris.NextPiecePreview
import org.lerchenflo.schneaggchatv3mp.games.presentation.tetris.TetrisGameBoard
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_tetris_title
import schneaggchatv3mp.composeapp.generated.resources.live_blockfall_end_detail
import schneaggchatv3mp.composeapp.generated.resources.live_blockfall_left_count
import schneaggchatv3mp.composeapp.generated.resources.live_blockfall_you_are_out
import schneaggchatv3mp.composeapp.generated.resources.live_guess_time_left
import schneaggchatv3mp.composeapp.generated.resources.live_points
import schneaggchatv3mp.composeapp.generated.resources.live_watching

private const val LOW_TIME_SECONDS = 30

private val METER_WIDTH = 10.dp
private val NEXT_PIECE_SIZE = 48.dp
private val FIELD_SPACING = 6.dp

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun BlockfallLiveRoot(onBackClick: () -> Unit, viewModel: BlockfallLiveViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BlockfallLiveScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** The own field below the ones of the others, all fields for who is out, and the winners at the end. */
@Composable
internal fun BlockfallLiveScreen(
    state: BlockfallLiveState,
    serverNow: () -> Long,
    onAction: (BlockfallLiveAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        ActivityTitle(title = stringResource(Res.string.games_tetris_title), onBackClick = onBackClick)
        val match = state.match
        when {
            match == null -> Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) { CircularProgressIndicator() }
            match.end != null -> BattleEnd(state = state, end = match.end, onAction = onAction)
            else -> Box(modifier = Modifier.fillMaxSize()) {
                RunningBattle(state = state, match = match, serverNow = serverNow, onAction = onAction)
                LiveRoundCountdown(startsAt = match.startsAt, serverNow = serverNow)
            }
        }
    }
}

@Composable
private fun RunningBattle(
    state: BlockfallLiveState,
    match: BlockfallBattle,
    serverNow: () -> Long,
    onAction: (BlockfallLiveAction) -> Unit,
) {
    val game = state.ownField?.game
    if (game != null && state.isPlaying) {
        LiveBoardLayout(
            header = {
                BattleStatus(match = match, ownScore = game.score, serverNow = serverNow)
                BlockfallOpponentStrip(fighters = state.opponents, users = state.users, modifier = Modifier.padding(vertical = 8.dp))
            },
            controls = {},
            contentPadding = PaddingValues(),
            spacing = 0.dp,
        ) { OwnField(game = game, onAction = onAction, modifier = Modifier.fillMaxSize()) }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
            BattleStatus(match = match, ownScore = game?.score, serverNow = serverNow)
            Text(
                text = stringResource(if (state.ownFighter == null) Res.string.live_watching else Res.string.live_blockfall_you_are_out),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            BlockfallFighterGrid(fighters = state.opponents, users = state.users)
        }
    }
}

/** Time left, how many are still in, and the own points. */
@Composable
private fun BattleStatus(match: BlockfallBattle, ownScore: Int?, serverNow: () -> Long) {
    val seconds by rememberSecondsUntil(match.endsAt, serverNow)
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        LiveStatusValue(
            icon = Icons.Default.Timer,
            description = stringResource(Res.string.live_guess_time_left),
            text = formatGameTime(seconds * 1000L),
            isWarning = seconds <= LOW_TIME_SECONDS,
        )
        LiveStatusValue(
            icon = Icons.Default.Groups,
            description = stringResource(Res.string.live_blockfall_left_count, match.fightersLeft, match.fighters.size),
            text = "${match.fightersLeft}/${match.fighters.size}",
        )
        if (ownScore != null) {
            Text(
                text = pluralStringResource(Res.plurals.live_points, ownScore, ownScore),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

/** The board between the garbage on its way and the next piece. */
@Composable
private fun OwnField(game: TetrisGame, onAction: (BlockfallLiveAction) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 16.dp)) {
        val besideBoard = METER_WIDTH + NEXT_PIECE_SIZE + FIELD_SPACING * 2
        val boardWidth = minOf(maxWidth - besideBoard, maxHeight * TETRIS_COLUMNS / TETRIS_ROWS)
        Row(
            horizontalArrangement = Arrangement.spacedBy(FIELD_SPACING),
            modifier = Modifier.height(boardWidth * TETRIS_ROWS / TETRIS_COLUMNS),
        ) {
            GarbageMeter(rows = game.garbage.sumOf { it.rows })
            Box(modifier = Modifier.width(boardWidth)) {
                TetrisGameBoard(game = game, onMove = { onAction(BlockfallLiveAction.OnMove(it)) })
            }
            Box(modifier = Modifier.width(NEXT_PIECE_SIZE)) {
                game.nextPiece?.let { NextPiecePreview(piece = it, size = NEXT_PIECE_SIZE) }
            }
        }
    }
}

/** Grows from below, as high as the rows that will push the board up. */
@Composable
private fun GarbageMeter(rows: Int, modifier: Modifier = Modifier) {
    val share by animateFloatAsState(rows.coerceAtMost(TETRIS_ROWS) / TETRIS_ROWS.toFloat())
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .width(METER_WIDTH)
            .fillMaxHeight()
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(share).background(MaterialTheme.colorScheme.error))
    }
}

@Composable
private fun BattleEnd(state: BlockfallLiveState, end: BlockfallEnd, onAction: (BlockfallLiveAction) -> Unit) {
    LiveMatchEnd(
        gameId = LiveGameId.BLOCKFALL_LIVE,
        lines = end.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                score = pluralStringResource(Res.plurals.live_points, standing.score, standing.score),
                detail = stringResource(Res.string.live_blockfall_end_detail, standing.lines, formatGameTime(standing.survivedMillis)),
            )
        },
        winnerNames = end.winnerIds.map { state.users[it]?.name.text() },
        isOwnWin = state.ownUserId in end.winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(BlockfallLiveAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(BlockfallLiveAction.OnBackToLobbyClick) },
    )
}

@Preview
@Composable
private fun BlockfallLiveScreenPreview() {
    SchneaggchatTheme { BlockfallLiveScreen(state = previewBlockfallState(), serverNow = { 1L }, onAction = {}, onBackClick = {}) }
}

@Preview
@Composable
private fun BlockfallLiveScreenWatchingPreview() {
    SchneaggchatTheme {
        BlockfallLiveScreen(state = previewBlockfallState(ownUserId = "emma"), serverNow = { 1L }, onAction = {}, onBackClick = {})
    }
}

@Preview
@Composable
private fun BlockfallLiveScreenEndPreview() {
    val state = previewBlockfallState()
    SchneaggchatTheme {
        BlockfallLiveScreen(state.copy(match = state.match?.copy(end = previewBlockfallEnd)), serverNow = { 1L }, onAction = {}, onBackClick = {})
    }
}
