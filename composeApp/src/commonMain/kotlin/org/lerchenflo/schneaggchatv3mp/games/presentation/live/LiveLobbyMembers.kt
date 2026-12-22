package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveMember
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveRole
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ListSectionHeader
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.ProfilePictureView
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_bots_added
import schneaggchatv3mp.composeapp.generated.resources.live_host
import schneaggchatv3mp.composeapp.generated.resources.live_invite
import schneaggchatv3mp.composeapp.generated.resources.live_invite_declined
import schneaggchatv3mp.composeapp.generated.resources.live_invite_pending
import schneaggchatv3mp.composeapp.generated.resources.live_kick
import schneaggchatv3mp.composeapp.generated.resources.live_member_not_ready
import schneaggchatv3mp.composeapp.generated.resources.live_member_offline
import schneaggchatv3mp.composeapp.generated.resources.live_member_ready
import schneaggchatv3mp.composeapp.generated.resources.live_player_count
import schneaggchatv3mp.composeapp.generated.resources.live_spectators
import schneaggchatv3mp.composeapp.generated.resources.live_team
import schneaggchatv3mp.composeapp.generated.resources.live_team_any
import schneaggchatv3mp.composeapp.generated.resources.live_your_team

private const val DEFAULT_TEAM_COUNT = 2

/** Players with their ready marks, bots, who watches and who is still invited. One row each, also with 50. */
internal fun LazyListScope.liveMembers(state: LiveGamesState, lobby: LiveLobby, onAction: (LiveGamesAction) -> Unit) {
    item(key = "players_header") {
        PlayersHeader(
            playerCount = lobby.players.size,
            seatCount = state.lobbyGame?.maxPlayers ?: lobby.players.size,
            onInviteClick = { onAction(LiveGamesAction.OnSheetOpen(LiveSheet.INVITE)) },
        )
    }
    if (lobby.playersPickTeams && state.ownMember?.role == LiveRole.PLAYER) {
        item(key = "own_team") {
            TeamPicker(teamCount = lobby.teamCount, ownTeam = state.ownMember?.team, onPick = { onAction(LiveGamesAction.OnTeamPick(it)) })
        }
    }
    items(lobby.players, key = { it.userId }) { member ->
        MemberRow(state = state, lobby = lobby, member = member, onAction = onAction)
    }
    if (lobby.botCount > 0) {
        item(key = "bots") {
            Text(
                text = pluralStringResource(Res.plurals.live_bots_added, lobby.botCount, lobby.botCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (lobby.spectators.isNotEmpty()) {
        item(key = "spectators_header") { ListSectionHeader(stringResource(Res.string.live_spectators)) }
        items(lobby.spectators, key = { it.userId }) { member ->
            MemberRow(state = state, lobby = lobby, member = member, onAction = onAction)
        }
    }
    items(lobby.invites, key = { "invited_${it.userId}" }) { invite ->
        PersonRow(
            user = state.users[invite.userId],
            detail = stringResource(if (invite.declined) Res.string.live_invite_declined else Res.string.live_invite_pending),
            isFaded = true,
        )
    }
}

private val LiveLobby.playersPickTeams: Boolean
    get() = settings["teamAssignment"] == "PICK" && settings["mode"] == "TEAMS"

/** AUTO stands for the server's usual two teams. */
private val LiveLobby.teamCount: Int get() = settings["teamCount"]?.toIntOrNull() ?: DEFAULT_TEAM_COUNT

@Composable
private fun PlayersHeader(playerCount: Int, seatCount: Int, onInviteClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ListSectionHeader(
            text = stringResource(Res.string.live_player_count, playerCount, seatCount),
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onInviteClick) {
            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(text = " " + stringResource(Res.string.live_invite))
        }
    }
}

@Composable
private fun TeamPicker(teamCount: Int, ownTeam: Int?, onPick: (Int?) -> Unit) {
    Column {
        Text(text = stringResource(Res.string.live_your_team), style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = ownTeam == null,
                onClick = { onPick(null) },
                label = { Text(stringResource(Res.string.live_team_any)) },
            )
            repeat(teamCount) { team ->
                FilterChip(
                    selected = ownTeam == team,
                    onClick = { onPick(team) },
                    label = { Text(stringResource(Res.string.live_team, team + 1)) },
                )
            }
        }
    }
}

@Composable
private fun MemberRow(state: LiveGamesState, lobby: LiveLobby, member: LiveMember, onAction: (LiveGamesAction) -> Unit) {
    val isMemberHost = member.userId == lobby.hostId
    val details = listOfNotNull(
        if (isMemberHost) stringResource(Res.string.live_host) else null,
        member.team?.takeIf { lobby.playersPickTeams }?.let { stringResource(Res.string.live_team, it + 1) },
        if (!member.connected) stringResource(Res.string.live_member_offline) else null,
    )
    PersonRow(
        user = state.users[member.userId],
        detail = details.joinToString(" · ").ifEmpty { null },
        isFaded = !member.connected,
        isHost = isMemberHost,
    ) {
        // The host's Start is their ready, so they have no mark
        if (member.role == LiveRole.PLAYER && !isMemberHost) ReadyMark(isReady = member.ready)
        if (state.isHost && !isMemberHost) {
            IconButton(onClick = { onAction(LiveGamesAction.OnKickClick(member.userId)) }) {
                Icon(
                    imageVector = Icons.Default.PersonRemove,
                    contentDescription = stringResource(Res.string.live_kick),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ReadyMark(isReady: Boolean) {
    Icon(
        imageVector = if (isReady) Icons.Default.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
        contentDescription = stringResource(if (isReady) Res.string.live_member_ready else Res.string.live_member_not_ready),
        tint = if (isReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Picture, name, a small line below and what belongs at the end. */
@Composable
internal fun PersonRow(
    user: UserIdentity?,
    modifier: Modifier = Modifier,
    detail: String? = null,
    isFaded: Boolean = false,
    isHost: Boolean = false,
    end: @Composable () -> Unit = {},
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        LiveAvatar(user = user, modifier = Modifier.alpha(if (isFaded) 0.5f else 1f))
        Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = user?.name.text(),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isHost) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (detail != null) {
                Text(text = detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        end()
    }
}

@Composable
internal fun LiveAvatar(user: UserIdentity?, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    ProfilePictureView(
        filepath = user?.profilePictureUrl.orEmpty(),
        contentDescription = null,
        modifier = modifier.size(size).clip(CircleShape),
    )
}

@Composable
internal fun LiveGameIcon(gameId: LiveGameId?, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(56.dp).background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium),
    ) {
        Icon(
            imageVector = gameId.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Preview
@Composable
private fun PersonRowPreview() {
    SchneaggchatTheme {
        PersonRow(user = previewUser("a", "Anna"), detail = "Host", isHost = true) { ReadyMark(isReady = true) }
    }
}

@Preview
@Composable
private fun TeamPickerPreview() {
    SchneaggchatTheme { TeamPicker(teamCount = 3, ownTeam = 1, onPick = {}) }
}
