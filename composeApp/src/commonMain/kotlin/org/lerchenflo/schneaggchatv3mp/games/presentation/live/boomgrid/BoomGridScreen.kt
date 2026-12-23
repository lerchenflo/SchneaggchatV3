package org.lerchenflo.schneaggchatv3mp.games.presentation.live.boomgrid

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomGridMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomReveal
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveBoardLayout
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveRoundCountdown
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTimer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_boom_bomb
import schneaggchatv3mp.composeapp.generated.resources.live_boom_ghost
import schneaggchatv3mp.composeapp.generated.resources.live_boom_move
import schneaggchatv3mp.composeapp.generated.resources.live_boom_nobody_out
import schneaggchatv3mp.composeapp.generated.resources.live_boom_out
import schneaggchatv3mp.composeapp.generated.resources.live_boom_pick_bomb
import schneaggchatv3mp.composeapp.generated.resources.live_boom_pick_move
import schneaggchatv3mp.composeapp.generated.resources.live_boom_ready
import schneaggchatv3mp.composeapp.generated.resources.live_boom_ring_falls
import schneaggchatv3mp.composeapp.generated.resources.live_boom_rounds
import schneaggchatv3mp.composeapp.generated.resources.live_boom_you_are_out
import schneaggchatv3mp.composeapp.generated.resources.live_game_boom_title
import schneaggchatv3mp.composeapp.generated.resources.live_guess_waiting
import schneaggchatv3mp.composeapp.generated.resources.live_round

/** Room for two lines, so the grid stays where it is. */
private val STATUS_MIN_HEIGHT = 52.dp
private const val GHOST_ALPHA = 0.35f

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun BoomGridRoot(onBackClick: () -> Unit, viewModel: BoomGridViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BoomGridScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** The grid between the players and the two things to choose, and the last one standing at the end. */
@Composable
internal fun BoomGridScreen(
    state: BoomGridState,
    serverNow: () -> Long,
    onAction: (BoomGridAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val match = state.match
    val round = match?.round
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        ActivityTitle(title = boomTitle(match), onBackClick = onBackClick)
        when {
            match?.end != null -> BoomGridEnd(state = state, end = match.end, onAction = onAction)
            match != null && round != null -> RunningRound(state, match, round, serverNow, onAction)
            else -> Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) { CircularProgressIndicator() }
        }
    }
}

@Composable
private fun boomTitle(match: BoomGridMatch?): String {
    val round = match?.round?.takeIf { match.end == null }
    return listOfNotNull(stringResource(Res.string.live_game_boom_title), round?.let { stringResource(Res.string.live_round, it.number) }).joinToString(" · ")
}

@Composable
private fun RunningRound(state: BoomGridState, match: BoomGridMatch, round: BoomRound, serverNow: () -> Long, onAction: (BoomGridAction) -> Unit) {
    val stage = rememberBoomStage(match.reveal)
    Box(modifier = Modifier.fillMaxSize()) {
        LiveBoardLayout(
            header = {
                LiveTimer(
                    endsAt = round.endsAt,
                    serverNow = serverNow,
                    startsAt = round.startsAt,
                    canWarn = state.canChoose,
                    modifier = Modifier.alpha(if (match.reveal == null) 1f else 0f),
                )
                PlayerStrip(match = match, stage = stage, users = state.users)
                Status(state = state, round = round, stage = stage)
            },
            controls = {
                if (state.ownPlayer == null) LiveWatchingNote() else TapModeChips(state = state, onAction = onAction)
            },
        ) {
            BoomGridBoard(state = state, round = round, stage = stage, onTileClick = { onAction(BoomGridAction.OnTileClick(it)) })
        }
        // Later rounds follow right after the reveal
        if (round.number == 1) LiveRoundCountdown(startsAt = round.startsAt, serverNow = serverNow)
    }
}

/** Everybody with their name, who has chosen, and the ghosts faded. */
@Composable
private fun PlayerStrip(match: BoomGridMatch, stage: BoomStage?, users: Map<String, UserIdentity>) {
    val outNow = match.reveal?.outUserIds?.takeIf { stage == BoomStage.DONE }.orEmpty()
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
        items(match.players, key = { it.userId }) { player ->
            val isGhost = !player.isAlive || player.userId in outNow
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(48.dp)) {
                Box {
                    LiveAvatar(user = users[player.userId], size = 32.dp, modifier = Modifier.alpha(if (isGhost) GHOST_ALPHA else 1f).clip(CircleShape))
                    if (player.userId in match.chosenUserIds && match.reveal == null) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = stringResource(Res.string.live_boom_ready),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 2.dp).size(16.dp),
                        )
                    }
                }
                Text(
                    text = users[player.userId]?.name.text(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun Status(state: BoomGridState, round: BoomRound, stage: BoomStage?) {
    val reveal = state.match?.reveal
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.heightIn(min = STATUS_MIN_HEIGHT),
    ) {
        Text(
            text = if (reveal == null) choosingText(state) else revealText(state, reveal, stage),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        if (round.isRingFalling && reveal == null) {
            Text(
                text = stringResource(Res.string.live_boom_ring_falls),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun choosingText(state: BoomGridState): String {
    val player = state.ownPlayer
    return when {
        player == null -> stringResource(Res.string.live_guess_waiting)
        state.choice?.bomb != null -> stringResource(Res.string.live_boom_ready)
        !player.isAlive -> stringResource(Res.string.live_boom_ghost)
        state.tapMode == BoomTapMode.MOVE -> stringResource(Res.string.live_boom_pick_move)
        else -> stringResource(Res.string.live_boom_pick_bomb)
    }
}

/** Says nothing before everybody could see it on the grid. */
@Composable
private fun revealText(state: BoomGridState, reveal: BoomReveal, stage: BoomStage?): String = when {
    stage != BoomStage.DONE -> ""
    state.ownUserId in reveal.outUserIds -> stringResource(Res.string.live_boom_you_are_out)
    reveal.outUserIds.isEmpty() -> stringResource(Res.string.live_boom_nobody_out)
    else -> {
        val names = reveal.outUserIds.map { state.users[it]?.name.text() }
        pluralStringResource(Res.plurals.live_boom_out, names.size, names.joinToString())
    }
}

/** Shows what the next tap chooses, and changes it. */
@Composable
private fun TapModeChips(state: BoomGridState, onAction: (BoomGridAction) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        if (state.ownPlayer?.isAlive == true) {
            FilterChip(
                selected = state.tapMode == BoomTapMode.MOVE,
                onClick = { onAction(BoomGridAction.OnModeClick(BoomTapMode.MOVE)) },
                enabled = state.canChoose,
                label = { Text(stringResource(Res.string.live_boom_move)) },
                leadingIcon = { Icon(imageVector = Icons.Default.OpenWith, contentDescription = null) },
            )
        }
        FilterChip(
            selected = state.tapMode == BoomTapMode.BOMB,
            onClick = { onAction(BoomGridAction.OnModeClick(BoomTapMode.BOMB)) },
            enabled = state.canChoose,
            label = { Text(stringResource(Res.string.live_boom_bomb)) },
            leadingIcon = { BombPicture(modifier = Modifier.size(24.dp)) },
        )
    }
}

@Composable
private fun BoomGridEnd(state: BoomGridState, end: BoomEnd, onAction: (BoomGridAction) -> Unit) {
    LiveMatchEnd(
        gameId = LiveGameId.BOOM_GRID_LIVE,
        lines = end.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                score = pluralStringResource(Res.plurals.live_boom_rounds, standing.rounds, standing.rounds),
            )
        },
        winnerNames = listOfNotNull(end.winnerId).map { state.users[it]?.name.text() },
        isOwnWin = end.winnerId == state.ownUserId,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(BoomGridAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(BoomGridAction.OnBackToLobbyClick) },
    )
}

@Preview
@Composable
private fun BoomGridScreenPreview() {
    SchneaggchatTheme { BoomGridScreen(state = previewBoomGridState(), serverNow = { 1_000L }, onAction = {}, onBackClick = {}) }
}

@Preview
@Composable
private fun BoomGridEndPreview() {
    val state = previewBoomGridState()
    SchneaggchatTheme {
        BoomGridScreen(state = state.copy(match = state.match?.copy(end = previewBoomEnd)), serverNow = { 0L }, onAction = {}, onBackClick = {})
    }
}
