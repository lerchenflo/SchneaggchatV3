package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tower

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerMatch
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.CenteredProgress
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveBoardLayout
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveGameTitle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerStrip
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveStatusText
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTimer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.Vibration
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.rememberVibrator
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberIsEndDue
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_stack_tower
import schneaggchatv3mp.composeapp.generated.resources.live_tower_blocks
import schneaggchatv3mp.composeapp.generated.resources.live_tower_fallen
import schneaggchatv3mp.composeapp.generated.resources.live_tower_falls
import schneaggchatv3mp.composeapp.generated.resources.live_tower_number
import schneaggchatv3mp.composeapp.generated.resources.live_tower_too_slow
import schneaggchatv3mp.composeapp.generated.resources.live_tower_turn
import schneaggchatv3mp.composeapp.generated.resources.live_tower_your_turn

/** Room for two lines, so the tower stays where it is. */
private const val LAST_FALL_MILLIS = 3_600L

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun TowerLiveRoot(onBackClick: () -> Unit, viewModel: TowerLiveViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TowerLiveScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** One tower for all: whose turn it is, the tower to tap on, and who knocked it over. */
@Composable
internal fun TowerLiveScreen(
    state: TowerLiveState,
    serverNow: () -> Long,
    onAction: (TowerLiveAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val match = state.match
    val colors = rememberTowerColors(order = match?.order.orEmpty(), ownUserId = state.ownUserId)
    val isEndDue = rememberIsEndDue(isOver = match?.end != null, lastMoment = match?.fall, millis = LAST_FALL_MILLIS)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        LiveGameTitle(title = towerTitle(match), onBackClick = onBackClick)
        when {
            match?.end != null && isEndDue -> TowerEndView(state = state, end = match.end, onAction = onAction)
            match != null && match.blocks.isNotEmpty() -> LiveBoardLayout(
                header = {
                    BarTimer(match = match, serverNow = serverNow)
                    LivePlayerStrip(
                        userIds = match.order,
                        users = state.users,
                        isOut = { false },
                        activeUserId = match.bar?.userId ?: match.fall?.userId,
                    ) {
                        FallsBadge(falls = state.fallsOf(it), modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-4).dp))
                        ColorBadge(color = colors.of(it), modifier = Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 2.dp))
                    }
                    Status(state = state, match = match)
                },
                controls = { if (!state.isPlayer) LiveWatchingNote() },
            ) {
                TowerBoard(
                    match = match,
                    ownBar = state.ownBar,
                    sentDrop = state.sentDrop,
                    barDelayMillis = state.barDelayMillis,
                    serverNow = serverNow,
                    colors = colors,
                    onDrop = { onAction(TowerLiveAction.OnDrop(it)) },
                    modifier = Modifier.ownTurnFrame(state.isOwnTurn),
                )
            }
            else -> CenteredProgress()
        }
    }
}

/** Around the board while it is the own turn, with a buzz at its start: nobody has to read whose turn it is. */
@Composable
private fun Modifier.ownTurnFrame(isOwnTurn: Boolean): Modifier {
    val vibrator = rememberVibrator()
    LaunchedEffect(isOwnTurn) { if (isOwnTurn) vibrator.play(Vibration.CONFIRM) }
    val color by animateColorAsState(MaterialTheme.colorScheme.primary.copy(alpha = if (isOwnTurn) 1f else 0f))
    return border(width = 3.dp, color = color, shape = MaterialTheme.shapes.large)
}

/** The color of somebody's blocks. */
@Composable
private fun ColorBadge(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(16.dp).background(MaterialTheme.colorScheme.background, CircleShape).padding(2.dp).background(color, CircleShape))
}

@Composable
private fun towerTitle(match: TowerMatch?): String {
    val name = stringResource(Res.string.games_stack_tower)
    if (match == null || match.end != null || match.towers <= 1) return name
    return name + " · " + stringResource(Res.string.live_tower_number, match.tower, match.towers)
}

/** Keeps its space between two bars. */
@Composable
private fun BarTimer(match: TowerMatch, serverNow: () -> Long) {
    val bar = match.bar
    LiveTimer(
        endsAt = bar?.endsAt ?: 0,
        serverNow = serverNow,
        startsAt = bar?.startsAt,
        canWarn = bar != null,
        values = { Text(text = pluralStringResource(Res.plurals.live_tower_blocks, match.height, match.height), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
    )
}

/** How many towers somebody has on their conscience. */
@Composable
private fun FallsBadge(falls: Int, modifier: Modifier = Modifier) {
    if (falls == 0) return
    Text(
        text = falls.toString(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onError,
        modifier = modifier.background(MaterialTheme.colorScheme.error, CircleShape).padding(horizontal = 6.dp, vertical = 1.dp),
    )
}

@Composable
private fun Status(state: TowerLiveState, match: TowerMatch) {
    val fall = match.fall
    val bar = match.bar
    val text = when {
        fall != null -> stringResource(Res.string.live_tower_fallen, state.users[fall.userId]?.name.text())
        bar == null -> ""
        state.isOwnTurn -> stringResource(Res.string.live_tower_your_turn)
        else -> stringResource(Res.string.live_tower_turn, state.users[bar.userId]?.name.text())
    }
    LiveStatusText(
        title = text,
        color = when {
            fall != null -> MaterialTheme.colorScheme.error
            state.isOwnTurn -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface
        },
        note = if (fall?.isTooSlow == true) stringResource(Res.string.live_tower_too_slow) else null,
    )
}

@Composable
private fun TowerEndView(state: TowerLiveState, end: TowerEnd, onAction: (TowerLiveAction) -> Unit) {
    LiveMatchEnd(
        gameId = LiveGameId.TOWER_LIVE,
        lines = end.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                score = pluralStringResource(Res.plurals.live_tower_falls, standing.falls, standing.falls),
            )
        },
        winnerNames = end.winnerIds.map { state.users[it]?.name.text() },
        isOwnWin = state.ownUserId in end.winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(TowerLiveAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(TowerLiveAction.OnBackToLobbyClick) },
    )
}

@Preview
@Composable
private fun TowerLiveScreenPreview() {
    SchneaggchatTheme { TowerLiveScreen(state = previewTowerState(), serverNow = { 1_200L }, onAction = {}, onBackClick = {}) }
}

@Preview
@Composable
private fun TowerLiveEndPreview() {
    val state = previewTowerState()
    SchneaggchatTheme {
        TowerLiveScreen(state = state.copy(match = state.match?.copy(end = previewTowerEnd)), serverNow = { 0L }, onAction = {}, onBackClick = {})
    }
}
