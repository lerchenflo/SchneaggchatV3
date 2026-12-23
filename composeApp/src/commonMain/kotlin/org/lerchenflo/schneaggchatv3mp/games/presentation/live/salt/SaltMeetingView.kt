package org.lerchenflo.schneaggchatv3mp.games.presentation.live.salt

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltMeeting
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltVoteEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTimer
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_salt_bell_rung
import schneaggchatv3mp.composeapp.generated.resources.live_salt_found
import schneaggchatv3mp.composeapp.generated.resources.live_salt_no_vote
import schneaggchatv3mp.composeapp.generated.resources.live_salt_nobody_out
import schneaggchatv3mp.composeapp.generated.resources.live_salt_out
import schneaggchatv3mp.composeapp.generated.resources.live_salt_say
import schneaggchatv3mp.composeapp.generated.resources.live_salt_vote
import schneaggchatv3mp.composeapp.generated.resources.live_salt_was_impostor
import schneaggchatv3mp.composeapp.generated.resources.live_salt_was_snail
import schneaggchatv3mp.composeapp.generated.resources.live_salt_who
import schneaggchatv3mp.composeapp.generated.resources.live_send

private const val OUT_ALPHA = 0.35f

/** Everybody stands together: what happened, what the others say, and who it was. */
@Composable
internal fun SaltMeetingView(state: SaltState, match: SaltMatch, meeting: SaltMeeting, serverNow: () -> Long, onAction: (SaltAction) -> Unit, modifier: Modifier = Modifier) {
    var chosenId by remember(meeting.endsAt) { mutableStateOf<Int?>(null) }
    val voteEnd = meeting.voteEnd
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 16.dp).imePadding(),
    ) {
        LiveTimer(endsAt = voteEnd?.nextAt ?: meeting.endsAt, serverNow = serverNow, canWarn = voteEnd == null && !state.hasVoted && !state.isOut)
        Text(
            text = if (voteEnd == null) reasonOf(state, meeting) else resultOf(state, voteEnd),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
            items(match.players, key = { it.id }) { player ->
                VoteLine(
                    state = state,
                    player = player,
                    isOut = player.id in match.outIds,
                    hasVoted = player.id in meeting.votedIds,
                    votes = voteEnd?.votes?.count { it.forId == player.id } ?: 0,
                    isChosen = player.id == chosenId,
                    onClick = { chosenId = player.id }.takeIf { canVote(state, meeting) && player.id !in match.outIds && player.id != state.ownPlayer?.id },
                )
            }
        }
        Talk(state = state, meeting = meeting, modifier = Modifier.weight(1f))
        if (canVote(state, meeting)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NormalButton(text = stringResource(Res.string.live_salt_no_vote), onClick = { onAction(SaltAction.OnVoteClick(null)) }, primary = false, modifier = Modifier.weight(1f))
                NormalButton(text = stringResource(Res.string.live_salt_vote), onClick = { onAction(SaltAction.OnVoteClick(chosenId)) }, disabled = chosenId == null, modifier = Modifier.weight(1f))
            }
        }
        if (state.ownPlayer != null && !state.isOut && voteEnd == null) SayField(typed = state.typed, onAction = onAction)
    }
}

private fun canVote(state: SaltState, meeting: SaltMeeting): Boolean = state.ownPlayer != null && !state.isOut && !state.hasVoted && meeting.voteEnd == null

@Composable
private fun reasonOf(state: SaltState, meeting: SaltMeeting): String {
    val byName = state.userOf(meeting.byId)?.name.text()
    val puddleOfId = meeting.puddleOfId ?: return stringResource(Res.string.live_salt_bell_rung, byName) + "\n" + stringResource(Res.string.live_salt_who)
    return stringResource(Res.string.live_salt_found, byName, state.userOf(puddleOfId)?.name.text()) + "\n" + stringResource(Res.string.live_salt_who)
}

@Composable
private fun resultOf(state: SaltState, voteEnd: SaltVoteEnd): String {
    val outId = voteEnd.outId ?: return stringResource(Res.string.live_salt_nobody_out)
    return stringResource(Res.string.live_salt_out, state.userOf(outId)?.name.text()) + "\n" +
        stringResource(if (voteEnd.wasImpostor) Res.string.live_salt_was_impostor else Res.string.live_salt_was_snail)
}

@Composable
private fun VoteLine(state: SaltState, player: SaltPlayer, isOut: Boolean, hasVoted: Boolean, votes: Int, isChosen: Boolean, onClick: (() -> Unit)?) {
    val user = state.users[player.userId]
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isOut) OUT_ALPHA else 1f)
            .background(if (isChosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.medium)
            .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        LiveAvatar(user = user, size = 32.dp)
        Text(
            text = user?.name.text(),
            style = MaterialTheme.typography.titleMedium,
            color = if (isChosen) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = if (isOut) "🧂" else "🗳️".repeat(votes) + if (hasVoted && votes == 0) "✅" else "",
            color = if (isChosen) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun Talk(state: SaltState, meeting: SaltMeeting, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    LaunchedEffect(meeting.said.size) { if (meeting.said.isNotEmpty()) listState.animateScrollToItem(meeting.said.lastIndex) }
    LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier.fillMaxWidth()) {
        itemsIndexed(meeting.said) { _, said ->
            Text(text = state.userOf(said.id)?.name.text() + ": " + said.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun SayField(typed: String, onAction: (SaltAction) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = typed,
            onValueChange = { onAction(SaltAction.OnTextChange(it)) },
            singleLine = true,
            placeholder = { Text(stringResource(Res.string.live_salt_say)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onAction(SaltAction.OnSayClick) }),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.weight(1f),
        )
        FilledIconButton(onClick = { onAction(SaltAction.OnSayClick) }, enabled = typed.isNotBlank()) {
            Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(Res.string.live_send))
        }
    }
}

@Preview
@Composable
private fun SaltMeetingPreview() {
    val state = previewSaltState()
    val match = state.match ?: return
    SchneaggchatTheme { SaltMeetingView(state = state, match = match, meeting = previewSaltMeeting, serverNow = { 0L }, onAction = {}) }
}
