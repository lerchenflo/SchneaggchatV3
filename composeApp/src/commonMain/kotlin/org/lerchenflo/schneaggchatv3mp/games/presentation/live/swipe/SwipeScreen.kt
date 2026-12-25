package org.lerchenflo.schneaggchatv3mp.games.presentation.live.swipe

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.atan2
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeRoundEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeRule
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.CenteredProgress
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveBoardLayout
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveGameTitle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerStrip
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveRoundCountdown
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveStatusText
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTimer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.maze.directionOf
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberHasStarted
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio.steerWithKeys
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import org.lerchenflo.schneaggchatv3mp.utilities.format.toFixed
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_game_swipe_title
import schneaggchatv3mp.composeapp.generated.resources.live_round
import schneaggchatv3mp.composeapp.generated.resources.live_seconds
import schneaggchatv3mp.composeapp.generated.resources.live_swipe_against
import schneaggchatv3mp.composeapp.generated.resources.live_swipe_all_wrong
import schneaggchatv3mp.composeapp.generated.resources.live_swipe_along
import schneaggchatv3mp.composeapp.generated.resources.live_swipe_dont
import schneaggchatv3mp.composeapp.generated.resources.live_swipe_go
import schneaggchatv3mp.composeapp.generated.resources.live_swipe_left
import schneaggchatv3mp.composeapp.generated.resources.live_swipe_nobody_out
import schneaggchatv3mp.composeapp.generated.resources.live_swipe_out
import schneaggchatv3mp.composeapp.generated.resources.live_swipe_right
import schneaggchatv3mp.composeapp.generated.resources.live_swipe_rounds
import schneaggchatv3mp.composeapp.generated.resources.live_swipe_too_late
import schneaggchatv3mp.composeapp.generated.resources.live_swipe_waiting
import schneaggchatv3mp.composeapp.generated.resources.live_swipe_watching
import schneaggchatv3mp.composeapp.generated.resources.live_swipe_wrong

private val MAX_ARROW_SIZE = 260.dp
private val LEGEND_ARROW_SIZE = 28.dp

/** So far the finger has to move until its direction counts. */
private val SWIPE_DISTANCE = 24.dp

private const val WAITING_ALPHA = 0.35f

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun SwipeRoot(onBackClick: () -> Unit, viewModel: SwipeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SwipeScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** One arrow on an empty screen to swipe on, and the winner at the end. */
@Composable
internal fun SwipeScreen(state: SwipeState, serverNow: () -> Long, onAction: (SwipeAction) -> Unit, onBackClick: () -> Unit, modifier: Modifier = Modifier) {
    val match = state.match
    val round = match?.round
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        LiveGameTitle(title = swipeTitle(match), onBackClick = onBackClick)
        when {
            match?.end != null -> SwipeEndView(state = state, end = match.end, onAction = onAction)
            match != null && round != null -> RunningRound(state = state, match = match, round = round, serverNow = serverNow, onAction = onAction)
            else -> CenteredProgress()
        }
    }
}

@Composable
private fun swipeTitle(match: SwipeMatch?): String {
    val round = match?.round?.takeIf { match.end == null }
    return listOfNotNull(stringResource(Res.string.live_game_swipe_title), round?.let { stringResource(Res.string.live_round, it.number) }).joinToString(" · ")
}

@Composable
private fun RunningRound(state: SwipeState, match: SwipeMatch, round: SwipeRound, serverNow: () -> Long, onAction: (SwipeAction) -> Unit) {
    val hasStarted by rememberHasStarted(startsAt = round.startsAt, serverNow = serverNow)
    val isRunning = hasStarted && match.roundEnd == null
    // The whole screen is there to swipe on
    Box(modifier = Modifier.fillMaxSize().swipeable(isEnabled = isRunning && state.canSwipe) { onAction(SwipeAction.OnSwipe(it)) }) {
        LiveBoardLayout(
            header = {
                LivePlayerStrip(userIds = match.playerIds, users = state.users, isOut = { it !in match.aliveIds }) { userId ->
                    if (userId in match.answeredIds && match.roundEnd == null) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.BottomEnd))
                    }
                }
                LiveTimer(endsAt = round.endsAt, serverNow = serverNow, startsAt = round.startsAt, canWarn = false, modifier = Modifier.alpha(if (isRunning) 1f else 0f))
                LiveStatusText(title = statusText(state, match, round), note = stringResource(Res.string.live_swipe_left, match.aliveIds.size))
            },
            controls = {
                Legend()
                if (!state.isPlayer) {
                    LiveWatchingNote()
                } else if (!state.isAlive) {
                    Text(text = stringResource(Res.string.live_swipe_watching), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            },
            contentPadding = PaddingValues(16.dp),
            // Scrolling would take the swipes away
            isScrollable = false,
        ) {
            if (hasStarted) {
                LaunchedEffect(round.number) { withFrameMillis { onAction(SwipeAction.OnArrowShown(round.number)) } }
                Arrows(round = round, swipesDone = state.ownSwipes.size, serverNow = serverNow)
            }
        }
        // Later rounds follow within a second
        if (round.number == 1) LiveRoundCountdown(startsAt = round.startsAt, serverNow = serverNow)
    }
}

@Composable
private fun Arrows(round: SwipeRound, swipesDone: Int, serverNow: () -> Long) {
    BoxWithConstraints(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        val size = minOf(maxWidth / round.arrows.size, maxHeight, MAX_ARROW_SIZE)
        Row {
            round.arrows.forEachIndexed { index, arrow ->
                val isDone = index < arrowsDone(round, swipesDone)
                RunningSwipeArrow(arrow = arrow, round = round, serverNow = serverNow, size = size, modifier = Modifier.alpha(if (isDone) WAITING_ALPHA else 1f))
            }
        }
    }
}

/** How many of the arrows are over after [swipes]; one not to swipe is over together with the one before it. */
private fun arrowsDone(round: SwipeRound, swipes: Int): Int {
    if (swipes == 0) return 0
    if (swipes >= round.swipesNeeded) return round.arrows.size
    return round.arrows.withIndex().filter { it.value.rule != SwipeRule.DONT }[swipes].index
}

@Composable
private fun statusText(state: SwipeState, match: SwipeMatch, round: SwipeRound): String {
    val roundEnd = match.roundEnd
    return when {
        roundEnd != null -> resultText(state, roundEnd)
        state.isAlive && state.hasAnswered -> stringResource(Res.string.live_swipe_waiting)
        state.isAlive && !round.isOnlyWaiting -> stringResource(Res.string.live_swipe_go)
        else -> ""
    }
}

@Composable
private fun resultText(state: SwipeState, roundEnd: SwipeRoundEnd): String = when {
    roundEnd.wasEverybodyWrong -> stringResource(Res.string.live_swipe_all_wrong)
    state.ownUserId in roundEnd.outIds -> stringResource(if (state.hasAnswered) Res.string.live_swipe_wrong else Res.string.live_swipe_too_late)
    state.isAlive -> stringResource(Res.string.live_swipe_right)
    roundEnd.outIds.isEmpty() -> stringResource(Res.string.live_swipe_nobody_out)
    else -> stringResource(Res.string.live_swipe_out, roundEnd.outIds.map { state.users[it]?.name.text() }.joinToString())
}

/** What the three looks of an arrow mean. */
@Composable
private fun Legend() {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        listOf(
            SwipeRule.ALONG to Res.string.live_swipe_along,
            SwipeRule.AGAINST to Res.string.live_swipe_against,
            SwipeRule.DONT to Res.string.live_swipe_dont,
        ).forEach { (rule, title) ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                SwipeArrowPicture(degrees = 0f, rule = rule, size = LEGEND_ARROW_SIZE)
                Text(text = stringResource(title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Every stroke of the finger or press of an arrow key is one swipe. */
@Composable
private fun Modifier.swipeable(isEnabled: Boolean, onSwipe: (MazeDirection) -> Unit): Modifier {
    val currentOnSwipe by rememberUpdatedState(onSwipe)
    val isCurrentlyEnabled by rememberUpdatedState(isEnabled)
    var isKeyDown by remember { mutableStateOf(false) }
    fun swipe(angle: Double) {
        if (isCurrentlyEnabled) currentOnSwipe(directionOf(angle))
    }
    return steerWithKeys(
        onSteer = { angle ->
            // A key held down repeats itself
            if (!isKeyDown) swipe(angle)
            isKeyDown = true
        },
        onRelease = { isKeyDown = false },
    ).pointerInput(Unit) {
        val distance = SWIPE_DISTANCE.toPx()
        var moved = Offset.Zero
        var hasCounted = false
        detectDragGestures(
            onDragStart = {
                moved = Offset.Zero
                hasCounted = false
            },
        ) { change, amount ->
            change.consume()
            moved += amount
            // At once, not when the finger is lifted: every moment counts
            if (!hasCounted && moved.getDistance() >= distance) {
                hasCounted = true
                swipe(atan2(moved.y.toDouble(), moved.x.toDouble()))
            }
        }
    }
}

@Composable
private fun SwipeEndView(state: SwipeState, end: SwipeEnd, onAction: (SwipeAction) -> Unit) {
    LiveMatchEnd(
        gameId = LiveGameId.SWIPE_LIVE,
        lines = end.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                score = stringResource(Res.string.live_swipe_rounds, standing.rounds),
                detail = standing.bestReactionMillis?.let { stringResource(Res.string.live_seconds, (it / 1000.0).toFixed(2)) },
            )
        },
        winnerNames = end.winnerIds.map { state.users[it]?.name.text() },
        isOwnWin = state.ownUserId in end.winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(SwipeAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(SwipeAction.OnBackToLobbyClick) },
    )
}

@Preview
@Composable
private fun SwipeScreenPreview() {
    SchneaggchatTheme { SwipeScreen(state = previewSwipeState(), serverNow = { 1_000L }, onAction = {}, onBackClick = {}) }
}

@Preview
@Composable
private fun SwipeTwoArrowsPreview() {
    SchneaggchatTheme { SwipeScreen(state = previewSwipeState(isDouble = true), serverNow = { 1_000L }, onAction = {}, onBackClick = {}) }
}

@Preview
@Composable
private fun SwipeEndPreview() {
    val state = previewSwipeState()
    SchneaggchatTheme { SwipeScreen(state = state.copy(match = state.match?.copy(end = previewSwipeEnd)), serverNow = { 0L }, onAction = {}, onBackClick = {}) }
}
