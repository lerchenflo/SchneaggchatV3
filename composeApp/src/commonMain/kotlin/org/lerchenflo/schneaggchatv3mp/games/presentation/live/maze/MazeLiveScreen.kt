package org.lerchenflo.schneaggchatv3mp.games.presentation.live.maze

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.PI
import kotlin.math.abs
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.Maze
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeRoundEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.CenteredProgress
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveBoardLayout
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerStrip
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveRoundCountdown
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTimer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberIsEndDue
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio.steerWithKeys
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio.steerWithTouch
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_game_maze_title
import schneaggchatv3mp.composeapp.generated.resources.live_guess_waiting_next
import schneaggchatv3mp.composeapp.generated.resources.live_maze_catches
import schneaggchatv3mp.composeapp.generated.resources.live_maze_dots
import schneaggchatv3mp.composeapp.generated.resources.live_maze_ghost_task
import schneaggchatv3mp.composeapp.generated.resources.live_maze_ghosts_win
import schneaggchatv3mp.composeapp.generated.resources.live_maze_runner
import schneaggchatv3mp.composeapp.generated.resources.live_maze_runner_task
import schneaggchatv3mp.composeapp.generated.resources.live_maze_runners_win
import schneaggchatv3mp.composeapp.generated.resources.live_points
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_round

/** The last moment of a round before its result. */
private const val ROUND_END_MILLIS = 1_500L

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun MazeLiveRoot(onBackClick: () -> Unit, viewModel: MazeLiveViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MazeLiveScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** The maze, steered from anywhere on the screen; after a round who won it. */
@Composable
internal fun MazeLiveScreen(
    state: MazeLiveState,
    serverNow: () -> Long,
    onAction: (MazeLiveAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val match = state.match
    val maze = match?.maze
    val roundEnd = match?.roundEnd
    val isResultDue = rememberIsEndDue(isOver = roundEnd != null || match?.end != null, lastMoment = roundEnd, millis = ROUND_END_MILLIS)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        ActivityTitle(isTitleScrollable = false, title = mazeTitle(match), onBackClick = onBackClick)
        when {
            isResultDue && match?.end != null -> MazeEndView(state = state, end = match.end, onAction = onAction)
            isResultDue && match != null && roundEnd != null -> RoundResult(state = state, match = match, roundEnd = roundEnd, serverNow = serverNow)
            match != null && maze != null -> RunningRound(state = state, match = match, maze = maze, serverNow = serverNow, onAction = onAction)
            else -> CenteredProgress()
        }
    }
}

@Composable
private fun mazeTitle(match: MazeMatch?): String {
    val name = stringResource(Res.string.live_game_maze_title)
    if (match?.maze == null || match.end != null || match.rounds <= 1) return name
    return name + " · " + stringResource(Res.string.schneaggguess_round, match.round, match.rounds)
}

@Composable
private fun RunningRound(state: MazeLiveState, match: MazeMatch, maze: Maze, serverNow: () -> Long, onAction: (MazeLiveAction) -> Unit) {
    Box(modifier = Modifier.fillMaxSize().steerable(isEnabled = state.ownActor != null, round = match.round, onAction = onAction)) {
        LiveBoardLayout(
            header = {
                LiveTimer(endsAt = match.endsAt, serverNow = serverNow, startsAt = match.startsAt) {
                    Text(text = pluralStringResource(Res.plurals.live_maze_dots, match.dotsLeft, match.dotsLeft), style = MaterialTheme.typography.titleMedium)
                    Lives(lives = state.runners.sumOf { match.lives[it.id] ?: 0 })
                }
                Players(state = state, match = match)
            },
            controls = { if (state.ownActor == null) LiveWatchingNote() },
        ) {
            MazeBoard(state = state, match = match, maze = maze, serverNow = serverNow)
        }
        LiveRoundCountdown(startsAt = match.startsAt, serverNow = serverNow) { Task(state = state) }
    }
}

/** Sends a direction once, not with every move of the finger. */
@Composable
private fun Modifier.steerable(isEnabled: Boolean, round: Int, onAction: (MazeLiveAction) -> Unit): Modifier {
    var last by remember(round) { mutableStateOf<MazeDirection?>(null) }
    val onSteer = remember(round, onAction) {
        { angle: Double ->
            val direction = directionOf(angle)
            if (direction != last) {
                last = direction
                onAction(MazeLiveAction.OnSteer(direction))
            }
        }
    }
    return if (isEnabled) steerWithTouch(onSteer).steerWithKeys(onSteer) else this
}

/** The nearest of the four, 0 is to the right and it goes on clockwise. */
internal fun directionOf(angle: Double): MazeDirection = when {
    abs(angle) <= PI / 4 -> MazeDirection.RIGHT
    abs(angle) >= PI * 3 / 4 -> MazeDirection.LEFT
    angle > 0 -> MazeDirection.DOWN
    else -> MazeDirection.UP
}

@Composable
private fun Lives(lives: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = Icons.Default.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
        Text(text = lives.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

/** Who runs has a mark. */
@Composable
private fun Players(state: MazeLiveState, match: MazeMatch) {
    val actors = match.actors.filter { it.userId != null }.associateBy { it.userId.orEmpty() }
    LivePlayerStrip(userIds = actors.keys.toList(), users = state.users, isOut = { actors[it]?.id in match.outIds }) { userId ->
        if (actors[userId]?.isRunner == true) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                contentDescription = stringResource(Res.string.live_maze_runner),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-4).dp).size(20.dp),
            )
        }
    }
}

/** What the own side has to do; for who watches whom to look at. */
@Composable
private fun Task(state: MazeLiveState) {
    val names = state.runners.map { state.users[it.userId]?.name.text() }.joinToString()
    Text(
        text = if (state.ownActor?.isRunner == true) stringResource(Res.string.live_maze_runner_task) else stringResource(Res.string.live_maze_ghost_task, names),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 24.dp),
    )
}

@Composable
private fun RoundResult(state: MazeLiveState, match: MazeMatch, roundEnd: MazeRoundEnd, serverNow: () -> Long) {
    val seconds by rememberSecondsUntil(roundEnd.nextAt ?: 0, serverNow)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(if (roundEnd.hasRunnersWon) Res.string.live_maze_runners_win else Res.string.live_maze_ghosts_win),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        if (roundEnd.nextAt != null) Text(text = stringResource(Res.string.live_guess_waiting_next, seconds), color = MaterialTheme.colorScheme.onSurfaceVariant)
        RoundScores(state = state, match = match)
    }
}

/** Everybody so far, with what this round brought them. */
@Composable
private fun RoundScores(state: MazeLiveState, match: MazeMatch) {
    val scores = match.scores.sortedByDescending { it.points }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), contentPadding = PaddingValues(16.dp), modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH)) {
        items(scores, key = { it.userId }) { score ->
            val user = state.users[score.userId]
            LivePlayerLine(
                place = scores.count { it.points > score.points } + 1,
                user = user,
                name = user?.name.text(),
                isOwn = score.userId == state.ownUserId,
                detail = "+${score.gained}",
            ) { Text(text = pluralStringResource(Res.plurals.live_points, score.points, score.points), fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun MazeEndView(state: MazeLiveState, end: MazeEnd, onAction: (MazeLiveAction) -> Unit) {
    LiveMatchEnd(
        gameId = LiveGameId.MAZE_LIVE,
        lines = end.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                score = pluralStringResource(Res.plurals.live_points, standing.points, standing.points),
                detail = pluralStringResource(Res.plurals.live_maze_catches, standing.catches, standing.catches),
            )
        },
        winnerNames = end.winnerIds.map { state.users[it]?.name.text() },
        isOwnWin = state.ownUserId in end.winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(MazeLiveAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(MazeLiveAction.OnBackToLobbyClick) },
    )
}

@Preview
@Composable
private fun MazeLiveScreenPreview() {
    SchneaggchatTheme { MazeLiveScreen(state = previewMazeState(), serverNow = { 1_500L }, onAction = {}, onBackClick = {}) }
}

@Preview
@Composable
private fun MazeRoundResultPreview() {
    val state = previewMazeState()
    val match = state.match ?: return
    SchneaggchatTheme { RoundResult(state = state, match = match, roundEnd = previewMazeRoundEnd, serverNow = { 0L }) }
}

@Preview
@Composable
private fun MazeLiveEndPreview() {
    val state = previewMazeState()
    SchneaggchatTheme {
        MazeLiveScreen(state = state.copy(match = state.match?.copy(end = previewMazeEnd)), serverNow = { 0L }, onAction = {}, onBackClick = {})
    }
}
