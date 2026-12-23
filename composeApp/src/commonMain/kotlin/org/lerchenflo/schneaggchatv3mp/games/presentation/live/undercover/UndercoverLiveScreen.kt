package org.lerchenflo.schneaggchatv3mp.games.presentation.live.undercover

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverLivePhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverSecret
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveStatusValue
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_undercover_title
import schneaggchatv3mp.composeapp.generated.resources.live_guess_time_left
import schneaggchatv3mp.composeapp.generated.resources.live_seconds
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_mr_white_hint
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_read_hint
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_round
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_your_word
import schneaggchatv3mp.composeapp.generated.resources.live_watching
import schneaggchatv3mp.composeapp.generated.resources.undercover_mr_white_tip_format
import schneaggchatv3mp.composeapp.generated.resources.undercover_reveal_mr_white

private const val LOW_TIME_SECONDS = 10

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun UndercoverLiveRoot(onBackClick: () -> Unit, viewModel: UndercoverLiveViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    UndercoverLiveScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** The secret word first, then every round all clues in one list with the turn or the vote below, and who was who at the end. */
@Composable
internal fun UndercoverLiveScreen(
    state: UndercoverLiveState,
    serverNow: () -> Long,
    onAction: (UndercoverLiveAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val match = state.match
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        ActivityTitle(title = matchTitle(match), onBackClick = onBackClick)
        when {
            match == null -> Loading()
            match.end != null -> UndercoverLiveEnd(state = state, end = match.end, onAction = onAction)
            match.players.isEmpty() -> Loading()
            match.phase == UndercoverLivePhase.READ_WORD -> ReadWord(match = match, serverNow = serverNow)
            else -> RunningRound(state = state, match = match, serverNow = serverNow, onAction = onAction)
        }
    }
}

@Composable
private fun matchTitle(match: UndercoverMatch?): String {
    val round = match?.round?.takeIf { it > 0 && match.end == null }
    val roundText = round?.let { stringResource(Res.string.live_undercover_round, it) }
    return listOfNotNull(stringResource(Res.string.games_undercover_title), roundText).joinToString(" · ")
}

@Composable
private fun Loading() {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) { CircularProgressIndicator() }
}

/** Only the word, big, before the first clue. */
@Composable
private fun ReadWord(match: UndercoverMatch, serverNow: () -> Long) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxSize().padding(24.dp),
    ) {
        TimeLeft(match, serverNow)
        val secret = match.secret
        if (secret == null) {
            Text(text = stringResource(Res.string.live_watching), style = MaterialTheme.typography.titleLarge)
            return@Column
        }
        if (secret.word != null) {
            Text(
                text = stringResource(Res.string.live_undercover_your_word),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = secret.word ?: stringResource(Res.string.undercover_reveal_mr_white),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        MrWhiteTip(secret)
        Text(
            text = stringResource(if (secret.word == null) Res.string.live_undercover_mr_white_hint else Res.string.live_undercover_read_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun MrWhiteTip(secret: UndercoverSecret) {
    if (secret.tip == null) return
    Text(
        text = stringResource(Res.string.undercover_mr_white_tip_format, secret.tip),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun RunningRound(
    state: UndercoverLiveState,
    match: UndercoverMatch,
    serverNow: () -> Long,
    onAction: (UndercoverLiveAction) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(match.currentPlayerId) {
        val turn = match.players.indexOfFirst { it.userId == match.currentPlayerId }
        if (turn >= 0) listState.animateScrollToItem(turn)
    }
    Column(modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxSize()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            OwnWord(match.secret)
            TimeLeft(match, serverNow)
        }
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(match.players, key = { it.userId }) { player ->
                UndercoverPlayerRow(state = state, match = match, player = player, onClick = { onAction(UndercoverLiveAction.OnPlayerClick(player.userId)) })
            }
        }
        UndercoverTurn(state = state, match = match, onAction = onAction)
    }
}

/** Always there to look at again. */
@Composable
private fun OwnWord(secret: UndercoverSecret?) {
    if (secret == null) {
        Text(text = stringResource(Res.string.live_watching), style = MaterialTheme.typography.titleMedium)
        return
    }
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.medium) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            if (secret.word != null) Text(text = stringResource(Res.string.live_undercover_your_word), style = MaterialTheme.typography.labelMedium)
            Text(
                text = secret.word ?: stringResource(Res.string.undercover_reveal_mr_white),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            MrWhiteTip(secret)
        }
    }
}

@Composable
private fun TimeLeft(match: UndercoverMatch, serverNow: () -> Long) {
    val seconds by rememberSecondsUntil(match.phaseEndsAt, serverNow)
    LiveStatusValue(
        icon = Icons.Default.Timer,
        description = stringResource(Res.string.live_guess_time_left),
        text = stringResource(Res.string.live_seconds, seconds.toString()),
        isWarning = seconds <= LOW_TIME_SECONDS && match.isSomebodyActing,
    )
}

@Preview
@Composable
private fun UndercoverLiveCluesPreview() {
    SchneaggchatTheme { UndercoverLiveScreen(state = previewUndercoverState(), serverNow = { 1L }, onAction = {}, onBackClick = {}) }
}

@Preview
@Composable
private fun UndercoverLiveReadWordPreview() {
    SchneaggchatTheme {
        UndercoverLiveScreen(state = previewUndercoverState(UndercoverLivePhase.READ_WORD), serverNow = { 1L }, onAction = {}, onBackClick = {})
    }
}

@Preview
@Composable
private fun UndercoverLiveVoteResultPreview() {
    SchneaggchatTheme {
        UndercoverLiveScreen(state = previewUndercoverState(UndercoverLivePhase.VOTE_RESULT), serverNow = { 1L }, onAction = {}, onBackClick = {})
    }
}
