package org.lerchenflo.schneaggchatv3mp.games.presentation.live.undercover

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverLivePhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverMatch
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_send
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_guess_other
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_guess_own
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_guess_wrong
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_nobody_out
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_out
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_turn_other
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_turn_own
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_vote
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_vote_count
import schneaggchatv3mp.composeapp.generated.resources.live_undercover_vote_title
import schneaggchatv3mp.composeapp.generated.resources.undercover_role_was_format

/** Below the players: what the user has to do now, or whom everyone waits for. */
@Composable
internal fun UndercoverTurn(
    state: UndercoverLiveState,
    match: UndercoverMatch,
    onAction: (UndercoverLiveAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier.fillMaxWidth()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            modifier = Modifier.heightIn(min = 120.dp).padding(16.dp),
        ) {
            val currentName = state.users[match.currentPlayerId]?.name.text()
            when (match.phase) {
                UndercoverLivePhase.READ_WORD -> Unit
                UndercoverLivePhase.CLUES -> {
                    WrongGuess(state, match)
                    if (state.isOwnTurn) {
                        TextTurn(title = stringResource(Res.string.live_undercover_turn_own), typed = state.typed, onAction = onAction)
                    } else {
                        TurnTitle(stringResource(Res.string.live_undercover_turn_other, currentName))
                    }
                }
                UndercoverLivePhase.VOTING -> VoteTurn(state, match, onAction)
                UndercoverLivePhase.VOTE_RESULT -> VoteResult(state, match)
                UndercoverLivePhase.MR_WHITE_GUESS -> if (state.isOwnTurn) {
                    TextTurn(title = stringResource(Res.string.live_undercover_guess_own), typed = state.typed, onAction = onAction)
                } else {
                    TurnTitle(stringResource(Res.string.live_undercover_guess_other, currentName))
                }
            }
        }
    }
}

@Composable
private fun TurnTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
}

@Composable
private fun TurnDetail(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
}

/** Until the first clue of the next round, so nobody misses how the guess went. */
@Composable
private fun WrongGuess(state: UndercoverLiveState, match: UndercoverMatch) {
    val guess = match.lastGuess ?: return
    if (match.lastVote?.outUserId != guess.userId || match.clues.any { it.round == match.round }) return
    TurnDetail(stringResource(Res.string.live_undercover_guess_wrong, state.users[guess.userId]?.name.text()))
}

@Composable
private fun TextTurn(title: String, typed: String, onAction: (UndercoverLiveAction) -> Unit) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    TurnTitle(title)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = typed,
            onValueChange = { onAction(UndercoverLiveAction.OnTextChange(it)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onAction(UndercoverLiveAction.OnSendClick) }),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.weight(1f).focusRequester(focusRequester),
        )
        FilledIconButton(onClick = { onAction(UndercoverLiveAction.OnSendClick) }, enabled = typed.isNotBlank()) {
            Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(Res.string.live_send))
        }
    }
}

@Composable
private fun VoteTurn(state: UndercoverLiveState, match: UndercoverMatch, onAction: (UndercoverLiveAction) -> Unit) {
    if (state.canVote) {
        TurnTitle(stringResource(Res.string.live_undercover_vote_title))
        NormalButton(
            text = stringResource(Res.string.live_undercover_vote),
            onClick = { onAction(UndercoverLiveAction.OnVoteClick) },
            disabled = state.chosenUserId == null,
            modifier = Modifier.fillMaxWidth(),
        )
    } else {
        TurnTitle(stringResource(Res.string.live_undercover_vote_count, match.votedUserIds.size, match.alivePlayers.size))
    }
}

@Composable
private fun VoteResult(state: UndercoverLiveState, match: UndercoverMatch) {
    val outUserId = match.lastVote?.outUserId
    if (outUserId == null) {
        TurnTitle(stringResource(Res.string.live_undercover_nobody_out))
        return
    }
    TurnTitle(stringResource(Res.string.live_undercover_out, state.users[outUserId]?.name.text()))
    match.player(outUserId)?.role?.let { TurnDetail(stringResource(Res.string.undercover_role_was_format, stringResource(it.label))) }
}

@Preview
@Composable
private fun UndercoverTurnPreview() {
    val state = previewUndercoverState()
    val match = state.match ?: return
    SchneaggchatTheme { UndercoverTurn(state = state, match = match, onAction = {}) }
}

@Preview
@Composable
private fun UndercoverVotePreview() {
    val state = previewUndercoverState(UndercoverLivePhase.VOTING)
    val match = state.match ?: return
    SchneaggchatTheme { UndercoverTurn(state = state, match = match, onAction = {}) }
}
