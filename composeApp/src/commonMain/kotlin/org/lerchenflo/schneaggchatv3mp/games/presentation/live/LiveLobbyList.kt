package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import org.lerchenflo.schneaggchatv3mp.games.domain.live.title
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
import schneaggchatv3mp.composeapp.generated.resources.live_lobbies_empty
import schneaggchatv3mp.composeapp.generated.resources.live_lobbies_empty_hint
import schneaggchatv3mp.composeapp.generated.resources.live_lobbies_open
import schneaggchatv3mp.composeapp.generated.resources.live_lobby_of
import schneaggchatv3mp.composeapp.generated.resources.live_lobby_running
import schneaggchatv3mp.composeapp.generated.resources.live_online_friends
import schneaggchatv3mp.composeapp.generated.resources.live_online_total
import schneaggchatv3mp.composeapp.generated.resources.live_player_count
import schneaggchatv3mp.composeapp.generated.resources.live_watch

private val CARD_SCENERY_HEIGHT = 104.dp
private val EMPTY_SCENERY_HEIGHT = 220.dp
private val FRIEND_WIDTH = 72.dp
private val HOSTING_SIDE_WIDTH = 260.dp

/** The first screen of the live games: who is here, invites, open lobbies and the way to host one. */
@Composable
fun LiveLobbyList(
    state: LiveGamesState,
    onAction: (LiveGamesAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        ActivityTitle(
            isTitleScrollable = false,
            title = stringResource(Res.string.live_games_title),
            onBackClick = { onAction(LiveGamesAction.OnBackClick) },
        )
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            if (isLowAndWide) LobbiesBesideHosting(state = state, onAction = onAction) else LobbiesAboveHosting(state = state, onAction = onAction)
        }
    }
}

@Composable
private fun LobbiesAboveHosting(state: LiveGamesState, onAction: (LiveGamesAction) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
        LobbyCards(
            state = state,
            onAction = onAction,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.weight(1f).widthIn(max = LIVE_CONTENT_MAX_WIDTH),
        ) {
            item(key = "online") { OnlineLine(friendCount = state.online.friendIds.size, total = state.online.total) }
            if (state.online.friendIds.isNotEmpty()) {
                item(key = "friends") { FriendsHere(friends = state.online.friendIds.map { it to state.users[it] }) }
            }
        }
        HostButton(state = state, onAction = onAction, modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxWidth().padding(16.dp))
    }
}

/** On a phone held sideways nothing may push the open games out of the picture. */
@Composable
private fun LobbiesBesideHosting(state: LiveGamesState, onAction: (LiveGamesAction) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        LobbyCards(state = state, onAction = onAction, contentPadding = PaddingValues(bottom = 16.dp), modifier = Modifier.weight(1f))
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.width(HOSTING_SIDE_WIDTH).fillMaxHeight().verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
        ) {
            HostButton(state = state, onAction = onAction, modifier = Modifier.fillMaxWidth())
            OnlineLine(friendCount = state.online.friendIds.size, total = state.online.total)
            if (state.online.friendIds.isNotEmpty()) FriendsHere(friends = state.online.friendIds.map { it to state.users[it] })
        }
    }
}

/** Invites and open lobbies, below what [above] adds. */
@Composable
private fun LobbyCards(
    state: LiveGamesState,
    onAction: (LiveGamesAction) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    above: LazyListScope.() -> Unit = {},
) {
    LazyColumn(contentPadding = contentPadding, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier) {
        above()
        items(state.invites, key = { "invite_${it.lobbyId}" }) { invite ->
            InviteCard(invite = invite, sender = state.users[invite.fromUserId], onAction = onAction)
        }
        if (state.lobbies.isEmpty()) {
            item(key = "empty") { EmptyLobbies(ownUser = state.users[state.ownUserId]) }
        } else {
            item(key = "header") { ListSectionHeader(stringResource(Res.string.live_lobbies_open)) }
            items(state.lobbies, key = { it.lobbyId }) { lobby ->
                LobbyCard(lobby = lobby, host = state.users[lobby.hostId], onAction = onAction)
            }
        }
    }
}

@Composable
private fun HostButton(state: LiveGamesState, onAction: (LiveGamesAction) -> Unit, modifier: Modifier = Modifier) {
    ProminentButton(
        text = stringResource(Res.string.live_host_game),
        onClick = { onAction(LiveGamesAction.OnSheetOpen(LiveSheet.HOST_GAME)) },
        enabled = state.games.isNotEmpty(),
        modifier = modifier,
    )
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
            text = if (friendCount > 0) "$here, $friends" else here,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Friends in the live games area right now, one after the other to swipe through. */
@Composable
private fun FriendsHere(friends: List<Pair<String, UserIdentity?>>) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(friends, key = { it.first }) { (_, friend) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(FRIEND_WIDTH).animateItem()) {
                LiveSnail(user = friend, isOut = true, height = 44.dp)
                Text(
                    text = friend?.name.text(),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun InviteCard(invite: LiveInvite, sender: UserIdentity?, onAction: (LiveGamesAction) -> Unit) {
    val gameId = LiveGameId.ofWireId(invite.gameWireId)
    SceneryCard(gameId = gameId, host = sender) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.live_invite_text, sender?.name.text(), stringResource(gameId.title)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (invite.message.isNotEmpty()) {
                Text(
                    text = invite.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        NormalButton(
            text = stringResource(Res.string.live_invite_decline),
            onClick = { onAction(LiveGamesAction.OnInviteAnswer(invite.lobbyId, accept = false)) },
            primary = false,
        )
        NormalButton(
            text = stringResource(Res.string.live_join),
            onClick = { onAction(LiveGamesAction.OnInviteAnswer(invite.lobbyId, accept = true)) },
        )
    }
}

/** The game's scenery with the host's snail in it, waiting for others; below it what the card is about. */
@Composable
private fun SceneryCard(gameId: LiveGameId?, host: UserIdentity?, content: @Composable RowScope.() -> Unit) {
    val cardColor = MaterialTheme.colorScheme.surfaceContainerHigh
    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor, contentColor = MaterialTheme.colorScheme.onSurface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        LiveScenery(gameId = gameId, ground = cardColor, modifier = Modifier.fillMaxWidth().height(CARD_SCENERY_HEIGHT)) {
            LiveSnail(user = host, isOut = true, height = 52.dp, modifier = Modifier.align(Alignment.BottomCenter))
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 12.dp),
            content = content,
        )
    }
}

@Composable
private fun LobbyCard(lobby: LiveLobbyListItem, host: UserIdentity?, onAction: (LiveGamesAction) -> Unit) {
    val gameId = LiveGameId.ofWireId(lobby.gameWireId)
    SceneryCard(gameId = gameId, host = host) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(gameId.title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            HostLine(lobby = lobby, host = host)
            Text(
                text = playersText(lobby),
                style = MaterialTheme.typography.bodyMedium,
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

@Composable
private fun HostLine(lobby: LiveLobbyListItem, host: UserIdentity?) {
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
}

@Composable
private fun playersText(lobby: LiveLobbyListItem): String {
    val players = stringResource(Res.string.live_player_count, lobby.players, lobby.maxPlayers)
    val isPlaying = lobby.phase == LiveLobbyPhase.RUNNING || lobby.phase == LiveLobbyPhase.STARTING
    return if (isPlaying) "$players, ${stringResource(Res.string.live_lobby_running)}" else players
}

/** The user's own snail, still asleep: hosting a game wakes it up. */
@Composable
private fun EmptyLobbies(ownUser: UserIdentity?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LiveScenery(gameId = null, modifier = Modifier.fillMaxWidth().height(EMPTY_SCENERY_HEIGHT).clip(SCENERY_SHAPE)) {
            LiveSnail(user = ownUser, isOut = false, height = 84.dp, modifier = Modifier.align(Alignment.BottomCenter))
        }
        Text(
            text = stringResource(Res.string.live_lobbies_empty),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            text = stringResource(Res.string.live_lobbies_empty_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
