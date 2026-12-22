package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameInfo
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector.SchneaggguessRegionListSheet
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_change_game
import schneaggchatv3mp.composeapp.generated.resources.live_choose_game
import schneaggchatv3mp.composeapp.generated.resources.live_invite
import schneaggchatv3mp.composeapp.generated.resources.live_invite_nobody
import schneaggchatv3mp.composeapp.generated.resources.live_invite_title
import schneaggchatv3mp.composeapp.generated.resources.live_propose_game
import schneaggchatv3mp.composeapp.generated.resources.live_settings

@Composable
internal fun LiveSheets(state: LiveGamesState, onAction: (LiveGamesAction) -> Unit) {
    val dismiss = { onAction(LiveGamesAction.OnSheetDismiss) }
    when (state.openSheet) {
        LiveSheet.HOST_GAME -> GamePickerSheet(Res.string.live_choose_game, state.games, onAction)
        // The game that is already set is no change
        LiveSheet.CHANGE_GAME -> GamePickerSheet(Res.string.live_change_game, state.games - setOfNotNull(state.lobbyGame), onAction)
        LiveSheet.PROPOSE_GAME -> GamePickerSheet(Res.string.live_propose_game, state.games - setOfNotNull(state.lobbyGame), onAction)
        LiveSheet.INVITE -> LiveSheetFrame(title = stringResource(Res.string.live_invite_title), onDismiss = dismiss) {
            InvitableFriends(
                friends = state.invitableFriendIds.map { it to state.users[it] },
                onInviteClick = { onAction(LiveGamesAction.OnFriendInvite(it)) },
            )
        }
        LiveSheet.SETTINGS -> state.lobby?.let { lobby ->
            LiveSheetFrame(title = stringResource(Res.string.live_settings), onDismiss = dismiss) {
                LiveSettings(state = state, lobby = lobby, onAction = onAction, modifier = Modifier.verticalScroll(rememberScrollState()))
            }
        }
        LiveSheet.REGION -> SchneaggguessRegionListSheet(
            regionsByLevel = state.offeredRegions,
            searchQuery = state.regionSearchQuery,
            onSearchQueryChange = { onAction(LiveGamesAction.OnRegionSearchChange(it)) },
            onRegionClick = { onAction(LiveGamesAction.OnRegionPick(it)) },
            onDismiss = dismiss,
        )
        null -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LiveSheetFrame(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            content()
        }
    }
}

@Composable
private fun GamePickerSheet(title: StringResource, games: List<LiveGameInfo>, onAction: (LiveGamesAction) -> Unit) {
    LiveSheetFrame(title = stringResource(title), onDismiss = { onAction(LiveGamesAction.OnSheetDismiss) }) {
        GameOptions(games = games, onPick = { onAction(LiveGamesAction.OnGamePick(it)) })
    }
}

@Composable
private fun GameOptions(games: List<LiveGameInfo>, onPick: (gameWireId: String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        games.forEach { game ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onPick(game.wireId) }
                    .padding(8.dp),
            ) {
                LiveGameIcon(gameId = game.gameId)
                Column {
                    Text(
                        text = stringResource(game.gameId.title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(game.gameId.description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Only friends who are in the live games area can be invited; an invited one leaves the list. */
@Composable
private fun InvitableFriends(friends: List<Pair<String, UserIdentity?>>, onInviteClick: (userId: String) -> Unit) {
    if (friends.isEmpty()) {
        Text(
            text = stringResource(Res.string.live_invite_nobody),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
        )
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(friends, key = { it.first }) { (userId, friend) ->
            FriendRow(friend = friend, onInviteClick = { onInviteClick(userId) })
        }
    }
}

@Composable
private fun FriendRow(friend: UserIdentity?, onInviteClick: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        LiveAvatar(user = friend, size = 40.dp)
        Text(
            text = friend?.name.text(),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        NormalButton(text = stringResource(Res.string.live_invite), onClick = onInviteClick)
    }
}

@Composable
private fun LiveGameIcon(gameId: LiveGameId?, modifier: Modifier = Modifier) {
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
private fun GameOptionsPreview() {
    SchneaggchatTheme { GameOptions(games = previewGames, onPick = {}) }
}

@Preview
@Composable
private fun InvitableFriendsPreview() {
    SchneaggchatTheme { InvitableFriends(friends = listOf("a" to previewUser("a", "Anna")), onInviteClick = {}) }
}
