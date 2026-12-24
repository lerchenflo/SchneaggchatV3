package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveKickVote
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveMember
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveRole
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_host
import schneaggchatv3mp.composeapp.generated.resources.live_kick
import schneaggchatv3mp.composeapp.generated.resources.live_member_offline
import schneaggchatv3mp.composeapp.generated.resources.live_seconds
import schneaggchatv3mp.composeapp.generated.resources.live_spectators
import schneaggchatv3mp.composeapp.generated.resources.live_vote_count
import schneaggchatv3mp.composeapp.generated.resources.live_vote_open
import schneaggchatv3mp.composeapp.generated.resources.live_vote_take_back
import schneaggchatv3mp.composeapp.generated.resources.live_vote_title
import schneaggchatv3mp.composeapp.generated.resources.live_vote_title_own
import schneaggchatv3mp.composeapp.generated.resources.live_vote_yes

private val OPEN_VOTE_ICON_SIZE = 16.dp

/** On the chat button: a vote runs and the user has not voted yet. */
@Composable
internal fun OpenKickVoteBadge(modifier: Modifier = Modifier) {
    Badge(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = modifier,
    ) {
        Icon(
            imageVector = Icons.Default.HowToVote,
            contentDescription = stringResource(Res.string.live_vote_open),
            modifier = Modifier.padding(vertical = 2.dp).size(OPEN_VOTE_ICON_SIZE),
        )
    }
}

/** A running vote, with everyone who is for it. */
@Composable
internal fun KickVoteCard(vote: LiveKickVote, state: LiveGamesState, serverNow: () -> Long, onAction: (LiveGamesAction) -> Unit) {
    val secondsLeft by rememberSecondsUntil(vote.expiresAt, serverNow)
    val voterNames = vote.voterIds.map { state.users[it]?.name.text() }.joinToString()
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (vote.userId == state.ownUserId) {
                        stringResource(Res.string.live_vote_title_own)
                    } else {
                        stringResource(Res.string.live_vote_title, state.users[vote.userId]?.name.text())
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(text = stringResource(Res.string.live_seconds, secondsLeft.toString()), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = stringResource(Res.string.live_vote_count, vote.voterIds.size, vote.needed, voterNames),
                style = MaterialTheme.typography.bodyMedium,
            )
            KickVoteButton(userId = vote.userId, state = state, onAction = onAction, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Nothing for who can't vote about [userId]. */
@Composable
private fun KickVoteButton(userId: String, state: LiveGamesState, onAction: (LiveGamesAction) -> Unit, modifier: Modifier = Modifier) {
    if (!state.canVoteOut(userId)) return
    val hasVoted = state.ownUserId in state.lobby?.kickVoteAgainst(userId)?.voterIds.orEmpty()
    NormalButton(
        text = stringResource(if (hasVoted) Res.string.live_vote_take_back else Res.string.live_vote_yes),
        onClick = { onAction(LiveGamesAction.OnKickVote(userId, isFor = !hasVoted)) },
        destructive = !hasVoted,
        primary = !hasVoted,
        modifier = modifier,
    )
}

/** Everyone in the lobby, to vote about removing somebody; the host needs no vote as long as no match runs. */
@Composable
internal fun LobbyMemberList(state: LiveGamesState, lobby: LiveLobby, onAction: (LiveGamesAction) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        items(lobby.members, key = { it.userId }) { member ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                LiveAvatar(user = state.users[member.userId])
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.users[member.userId]?.name.text(),
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    memberStatus(member, lobby)?.let {
                        Text(text = it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (state.isHost && lobby.canHostKick && member.userId != state.ownUserId) {
                    NormalButton(
                        text = stringResource(Res.string.live_kick),
                        onClick = { onAction(LiveGamesAction.OnKickClick(member.userId)) },
                        destructive = true,
                    )
                } else {
                    KickVoteButton(userId = member.userId, state = state, onAction = onAction)
                }
            }
        }
    }
}

@Composable
private fun memberStatus(member: LiveMember, lobby: LiveLobby): String? = when {
    !member.connected -> stringResource(Res.string.live_member_offline)
    member.userId == lobby.hostId -> stringResource(Res.string.live_host)
    member.role == LiveRole.SPECTATOR -> stringResource(Res.string.live_spectators)
    else -> null
}

@Preview
@Composable
private fun KickVotePreview() {
    val state = previewLobbyState().copy(hasKickVotes = true)
    val lobby = state.lobby ?: return
    val vote = LiveKickVote(userId = "ben", voterIds = setOf("anna"), needed = 2, expiresAt = 45_000)
    SchneaggchatTheme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KickVoteCard(vote = vote, state = state.copy(lobby = lobby.copy(kickVotes = listOf(vote))), serverNow = { 0 }, onAction = {})
            LobbyMemberList(state = state, lobby = lobby, onAction = {})
        }
    }
}
