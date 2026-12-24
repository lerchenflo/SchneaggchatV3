package org.lerchenflo.schneaggchatv3mp.games.presentation.live.salt

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltMeeting
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltVoteEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerChoice
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTalk
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTalkLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTextInput
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTimer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveVotes
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberIsKeyboardLeavingNoRoom
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberIsKeyboardOpen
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

/** Room for ten players, more of them scroll. */
private val PLAYERS_MAX_HEIGHT = 340.dp

/** Everybody stands together: what happened, what the others say, and who it was. */
@Composable
internal fun SaltMeetingView(state: SaltState, match: SaltMatch, meeting: SaltMeeting, serverNow: () -> Long, onAction: (SaltAction) -> Unit, modifier: Modifier = Modifier) {
    var chosenId by remember(meeting.endsAt) { mutableStateOf<Int?>(null) }
    val snailColors = rememberSnailColors(match.players)
    val voteEnd = meeting.voteEnd
    // The keyboard leaves no room for the players and what is said
    val isTyping by rememberIsKeyboardOpen()
    val isKeyboardLeavingNoRoom by rememberIsKeyboardLeavingNoRoom()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
    ) {
        if (!isKeyboardLeavingNoRoom) {
            LiveTimer(endsAt = voteEnd?.nextAt ?: meeting.endsAt, serverNow = serverNow, canWarn = voteEnd == null && !state.hasVoted && !state.isOut)
            Text(
                text = if (voteEnd == null) reasonOf(state, meeting) else resultOf(state, voteEnd),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }
        if (!isTyping) {
            // Two next to each other, so everybody can be seen without scrolling
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.heightIn(max = PLAYERS_MAX_HEIGHT),
            ) {
                items(match.players, key = { it.id }) { player ->
                    VoteLine(
                        state = state,
                        player = player,
                        isOut = player.id in match.outIds,
                        meeting = meeting,
                        snailColor = snailColors[player.id],
                        isChosen = player.id == chosenId,
                        onClick = { chosenId = player.id }.takeIf { canVote(state, meeting) && player.id !in match.outIds && player.id != state.ownPlayer?.id },
                    )
                }
            }
        }
        LiveTalk(lines = meeting.said.map { LiveTalkLine(user = state.userOf(it.id), text = it.text, isOwn = it.id == state.ownPlayer?.id) }, modifier = Modifier.weight(1f))
        if (canVote(state, meeting) && !isTyping) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NormalButton(text = stringResource(Res.string.live_salt_no_vote), onClick = { onAction(SaltAction.OnVoteClick(null)) }, primary = false, modifier = Modifier.weight(1f))
                NormalButton(text = stringResource(Res.string.live_salt_vote), onClick = { onAction(SaltAction.OnVoteClick(chosenId)) }, disabled = chosenId == null, modifier = Modifier.weight(1f))
            }
        }
        if (state.ownPlayer != null && !state.isOut && voteEnd == null) {
            LiveTextInput(
                typed = state.typed,
                onChange = { onAction(SaltAction.OnTextChange(it)) },
                onSend = { onAction(SaltAction.OnSayClick) },
                placeholder = stringResource(Res.string.live_salt_say),
            )
        }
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
private fun VoteLine(state: SaltState, player: SaltPlayer, isOut: Boolean, meeting: SaltMeeting, snailColor: Color?, isChosen: Boolean, onClick: (() -> Unit)?) {
    val user = state.users[player.userId]
    val votes = meeting.voteEnd?.votes
    LivePlayerChoice(
        user = user,
        isOut = isOut,
        isFaded = isOut,
        color = if (isChosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        onClick = onClick,
        snailColor = snailColor,
        end = {
            LiveVotes(
                hasVoted = votes == null && player.id in meeting.votedIds,
                voters = votes.orEmpty().filter { it.forId == player.id }.map { state.userOf(it.id) },
            )
        },
    ) { Text(text = user?.name.text(), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

@Preview
@Composable
private fun SaltMeetingPreview() {
    val state = previewSaltState()
    val match = state.match ?: return
    SchneaggchatTheme { SaltMeetingView(state = state, match = match, meeting = previewSaltMeeting, serverNow = { 0L }, onAction = {}) }
}
