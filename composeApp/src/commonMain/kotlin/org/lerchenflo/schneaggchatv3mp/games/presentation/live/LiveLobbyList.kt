package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveInvite
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobbyListItem
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobbyPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveRole
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveVisibility
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.ProminentButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ListSectionHeader
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_games_title
import schneaggchatv3mp.composeapp.generated.resources.live_host_game
import schneaggchatv3mp.composeapp.generated.resources.live_invite_decline
import schneaggchatv3mp.composeapp.generated.resources.live_invite_text
import schneaggchatv3mp.composeapp.generated.resources.live_join
import schneaggchatv3mp.composeapp.generated.resources.live_lobby_of
import schneaggchatv3mp.composeapp.generated.resources.live_lobbies_empty
import schneaggchatv3mp.composeapp.generated.resources.live_lobbies_empty_hint
import schneaggchatv3mp.composeapp.generated.resources.live_lobbies_open
import schneaggchatv3mp.composeapp.generated.resources.live_lobby_running
import schneaggchatv3mp.composeapp.generated.resources.live_online_friends
import schneaggchatv3mp.composeapp.generated.resources.live_online_total
import schneaggchatv3mp.composeapp.generated.resources.live_player_count
import schneaggchatv3mp.composeapp.generated.resources.live_watch

/** The first screen of the live games: who is here, invites, open lobbies and the way to host one. */
@Composable
fun LiveLobbyList(
    state: LiveGamesState,
    onAction: (LiveGamesAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        ActivityTitle(
            title = stringResource(Res.string.live_games_title),
            onBackClick = { onAction(LiveGamesAction.OnBackClick) },
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).widthIn(max = LIVE_CONTENT_MAX_WIDTH),
        ) {
            item(key = "online") { OnlineLine(friendCount = state.online.friendIds.size, total = state.online.total) }
            items(state.invites, key = { "invite_${it.lobbyId}" }) { invite ->
                InviteCard(invite = invite, sender = state.users[invite.fromUserId], onAction = onAction)
            }
            if (state.lobbies.isEmpty()) {
                item(key = "empty") { EmptyLobbies() }
            } else {
                item(key = "header") { ListSectionHeader(stringResource(Res.string.live_lobbies_open)) }
                items(state.lobbies, key = { it.lobbyId }) { lobby ->
                    LobbyCard(lobby = lobby, host = state.users[lobby.hostId], onAction = onAction)
                }
            }
        }
        ProminentButton(
            text = stringResource(Res.string.live_host_game),
            onClick = { onAction(LiveGamesAction.OnSheetOpen(LiveSheet.HOST_GAME)) },
            enabled = state.games.isNotEmpty(),
            modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxWidth().padding(16.dp),
        )
    }
}

@Composable
private fun OnlineLine(friendCount: Int, total: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Default.People,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        val here = pluralStringResource(Res.plurals.live_online_total, total, total)
        val friends = pluralStringResource(Res.plurals.live_online_friends, friendCount, friendCount)
        Text(
            text = if (friendCount > 0) "$here · $friends" else here,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun InviteCard(invite: LiveInvite, sender: UserIdentity?, onAction: (LiveGamesAction) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                LiveAvatar(user = sender)
                Text(
                    text = stringResource(
                        Res.string.live_invite_text,
                        sender?.name.text(),
                        stringResource(LiveGameId.ofWireId(invite.gameWireId).title),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { onAction(LiveGamesAction.OnInviteAnswer(invite.lobbyId, accept = false)) }) {
                    Text(stringResource(Res.string.live_invite_decline), color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                NormalButton(
                    text = stringResource(Res.string.live_join),
                    onClick = { onAction(LiveGamesAction.OnInviteAnswer(invite.lobbyId, accept = true)) },
                )
            }
        }
    }
}

@Composable
private fun LobbyCard(lobby: LiveLobbyListItem, host: UserIdentity?, onAction: (LiveGamesAction) -> Unit) {
    val gameId = LiveGameId.ofWireId(lobby.gameWireId)
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp),
        ) {
            LiveGameIcon(gameId = gameId)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(gameId.title),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (lobby.visibility == LiveVisibility.PRIVATE) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = stringResource(lobby.visibility.label),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = stringResource(Res.string.live_lobby_of, host?.name.text()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = playersText(lobby),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // A game from a newer app version can't be joined, nor a lobby that is closed for the user
            if (lobby.joinAs != null && gameId != null) {
                NormalButton(
                    text = stringResource(if (lobby.joinAs == LiveRole.PLAYER) Res.string.live_join else Res.string.live_watch),
                    onClick = { onAction(LiveGamesAction.OnLobbyClick(lobby)) },
                    primary = lobby.joinAs == LiveRole.PLAYER,
                )
            }
        }
    }
}

@Composable
private fun playersText(lobby: LiveLobbyListItem): String {
    val players = stringResource(Res.string.live_player_count, lobby.players, lobby.maxPlayers)
    val isPlaying = lobby.phase == LiveLobbyPhase.RUNNING || lobby.phase == LiveLobbyPhase.STARTING
    return if (isPlaying) "$players · ${stringResource(Res.string.live_lobby_running)}" else players
}

@Composable
private fun EmptyLobbies() {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                imageVector = Icons.Default.SportsEsports,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp),
            )
            Text(text = stringResource(Res.string.live_lobbies_empty), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(Res.string.live_lobbies_empty_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
