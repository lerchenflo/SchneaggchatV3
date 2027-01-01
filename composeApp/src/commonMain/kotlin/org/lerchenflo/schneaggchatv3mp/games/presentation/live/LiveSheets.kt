package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameInfo
import org.lerchenflo.schneaggchatv3mp.games.domain.live.description
import org.lerchenflo.schneaggchatv3mp.games.domain.live.inPickingOrder
import org.lerchenflo.schneaggchatv3mp.games.domain.live.keywords
import org.lerchenflo.schneaggchatv3mp.games.domain.live.title
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector.SchneaggguessRegionListSheet
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ListSectionHeader
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.SearchPillTextField
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.matchesSearch
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_search_empty
import schneaggchatv3mp.composeapp.generated.resources.live_change_game
import schneaggchatv3mp.composeapp.generated.resources.live_choose_game
import schneaggchatv3mp.composeapp.generated.resources.live_friend_search
import schneaggchatv3mp.composeapp.generated.resources.live_friend_search_empty
import schneaggchatv3mp.composeapp.generated.resources.live_game_fits_with_bots
import schneaggchatv3mp.composeapp.generated.resources.live_games_search
import schneaggchatv3mp.composeapp.generated.resources.live_invite
import schneaggchatv3mp.composeapp.generated.resources.live_invite_here
import schneaggchatv3mp.composeapp.generated.resources.live_invite_message
import schneaggchatv3mp.composeapp.generated.resources.live_invite_no_friends
import schneaggchatv3mp.composeapp.generated.resources.live_invite_others
import schneaggchatv3mp.composeapp.generated.resources.live_invite_title
import schneaggchatv3mp.composeapp.generated.resources.live_missing_players
import schneaggchatv3mp.composeapp.generated.resources.live_players_exactly
import schneaggchatv3mp.composeapp.generated.resources.live_players_range
import schneaggchatv3mp.composeapp.generated.resources.live_players_up_to
import schneaggchatv3mp.composeapp.generated.resources.live_players_without_seat
import schneaggchatv3mp.composeapp.generated.resources.live_propose_game
import schneaggchatv3mp.composeapp.generated.resources.live_settings

@Composable
internal fun LiveSheets(state: LiveGamesState, serverNow: () -> Long, onAction: (LiveGamesAction) -> Unit) {
    val dismiss = { onAction(LiveGamesAction.OnSheetDismiss) }
    when (state.openSheet) {
        LiveSheet.HOST_GAME -> GamePickerSheet(Res.string.live_choose_game, state.games, playerCount = null, onAction)
        // The game that is already set is no change
        LiveSheet.CHANGE_GAME -> GamePickerSheet(Res.string.live_change_game, state.games - setOfNotNull(state.lobbyGame), state.lobby?.players?.size, onAction)
        LiveSheet.PROPOSE_GAME -> GamePickerSheet(Res.string.live_propose_game, state.games - setOfNotNull(state.lobbyGame), state.lobby?.players?.size, onAction)
        LiveSheet.INVITE -> LiveSheetFrame(title = stringResource(Res.string.live_invite_title), onDismiss = dismiss) {
            InviteFriends(state = state, onAction = onAction)
        }
        LiveSheet.CHAT -> LiveSheetFrame(title = null, onDismiss = dismiss) {
            LobbyChat(state = state, serverNow = serverNow, onAction = onAction)
        }
        LiveSheet.SETTINGS -> state.lobby?.let { lobby ->
            LiveSheetFrame(title = stringResource(Res.string.live_settings), onDismiss = dismiss) {
                LiveSettings(state = state, lobby = lobby, onAction = onAction, modifier = Modifier.verticalScroll(rememberScrollState()))
            }
        }
        // Gone when the host picks a game without rules in the meantime
        LiveSheet.RULES -> state.lobby?.let { lobby ->
            val rules = lobby.rules ?: return@let
            LiveSheetFrame(title = stringResource(lobby.chosenGameId.title), onDismiss = dismiss) {
                LiveGameRulesText(rules = rules, target = lobby.settings["target"].orEmpty(), modifier = Modifier.verticalScroll(rememberScrollState()))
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

/** Never half open: after it is pulled up from there, nothing in it reacts to a tap any more (Compose Material 3). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LiveSheetFrame(title: String?, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        val isKeyboardLeavingNoRoom by rememberIsKeyboardLeavingNoRoom()
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = if (isKeyboardLeavingNoRoom) 0.dp else 24.dp)) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            content()
        }
    }
}

/**
 * The list a game is picked from, with a search above it that is empty again each time the sheet opens.
 * Keywords: game, picker, sheet, search, choose, lobby
 */
@Composable
private fun GamePickerSheet(title: StringResource, games: List<LiveGameInfo>, playerCount: Int?, onAction: (LiveGamesAction) -> Unit) {
    var searchQuery by remember { mutableStateOf("") }
    LiveSheetFrame(title = stringResource(title), onDismiss = { onAction(LiveGamesAction.OnSheetDismiss) }) {
        SearchPillTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = stringResource(Res.string.live_games_search),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        )
        val foundGames = games.inPickingOrder(playerCount).filter { it.gameId.isFoundBy(searchQuery) }
        if (foundGames.isEmpty() && searchQuery.isNotBlank()) {
            Text(
                text = stringResource(Res.string.games_search_empty, searchQuery.trim()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        }
        GameOptions(games = foundGames, playerCount = playerCount, onPick = { onAction(LiveGamesAction.OnGamePick(it)) })
    }
}

/**
 * Whether the search for [query] finds this game by its title or its hidden [keywords].
 * Keywords: search, find, game, filter, query
 */
@Composable
internal fun LiveGameId?.isFoundBy(query: String): Boolean = matchesSearch(query, listOf(stringResource(title), stringResource(keywords)))

/** The party above the single games. [playerCount]: how many are in the lobby, null before there is one. */
@Composable
private fun GameOptions(games: List<LiveGameInfo>, playerCount: Int?, onPick: (gameWireId: String) -> Unit) {
    val (parties, singleGames) = games.partition { it.gameId == LiveGameId.PARTY_LIVE }
    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        parties.forEach { party ->
            PartyOption(party = party, playerCount = playerCount, onClick = { onPick(party.wireId) }, modifier = Modifier.padding(bottom = 8.dp))
        }
        singleGames.forEach { game ->
            key(game.wireId) { GameOption(game = game, playerCount = playerCount, onClick = { onPick(game.wireId) }) }
        }
    }
}

/** No game of its own but several in a row, so it doesn't look like one of the list. */
@Composable
private fun PartyOption(party: LiveGameInfo, playerCount: Int?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            Icon(imageVector = party.gameId.icon, contentDescription = null, modifier = Modifier.size(64.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = stringResource(party.gameId.title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(text = stringResource(party.gameId.description), style = MaterialTheme.typography.bodyLarge)
                PlayerNumbers(game = party, playerCount = playerCount, color = LocalContentColor.current)
            }
        }
    }
}

@Composable
private fun GameOption(game: LiveGameInfo, playerCount: Int?, onClick: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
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
            PlayerNumbers(game = game, playerCount = playerCount)
        }
    }
}

/** How many can play, and why that doesn't fit the lobby right now. [color] null: it says whether that is a problem. */
@Composable
private fun PlayerNumbers(game: LiveGameInfo, playerCount: Int?, color: Color? = null) {
    val range = when (game.minPlayers) {
        1 -> pluralStringResource(Res.plurals.live_players_up_to, game.maxPlayers, game.maxPlayers)
        game.maxPlayers -> stringResource(Res.string.live_players_exactly, game.maxPlayers)
        else -> stringResource(Res.string.live_players_range, game.minPlayers, game.maxPlayers)
    }
    val missing = playerCount?.let(game::missingPlayers) ?: 0
    val withoutSeat = playerCount?.let(game::playersWithoutSeat) ?: 0
    val problem = when {
        missing > 0 && game.hasBots -> stringResource(Res.string.live_game_fits_with_bots)
        missing > 0 -> pluralStringResource(Res.plurals.live_missing_players, missing, missing)
        withoutSeat > 0 -> pluralStringResource(Res.plurals.live_players_without_seat, withoutSeat, withoutSeat)
        else -> null
    }
    val needsOnlyBots = missing > 0 && game.hasBots
    val shownColor = color ?: if (problem == null || needsOnlyBots) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (problem != null) {
            // The text beside it says the same
            Icon(imageVector = if (needsOnlyBots) Icons.Default.Info else Icons.Default.Warning, contentDescription = null, tint = shownColor, modifier = Modifier.size(16.dp))
        }
        Text(text = listOfNotNull(range, problem).joinToString(" · "), style = MaterialTheme.typography.labelLarge, color = shownColor)
    }
}

/** Friends who are here first: they see the invite at once, the others get a notification. An invited one leaves the list. */
@Composable
internal fun InviteFriends(state: LiveGamesState, onAction: (LiveGamesAction) -> Unit) {
    if (state.invitableFriendIds.isEmpty()) {
        Text(
            text = stringResource(Res.string.live_invite_no_friends),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
        )
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        InviteMessageField(message = state.inviteMessage, onAction = onAction, modifier = Modifier.weight(1f))
        SearchPillTextField(
            value = state.friendSearchQuery,
            onValueChange = { onAction(LiveGamesAction.OnFriendSearchChange(it)) },
            placeholder = stringResource(Res.string.live_friend_search),
            modifier = Modifier.weight(1f),
        )
    }
    FoundFriends(state = state, onAction = onAction)
}

/** Own words that go with every invite. */
@Composable
private fun InviteMessageField(message: String, onAction: (LiveGamesAction) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = message,
        onValueChange = { onAction(LiveGamesAction.OnInviteMessageChange(it)) },
        placeholder = { Text(stringResource(Res.string.live_invite_message)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier,
    )
}

/** The friends in two groups, only those the search finds. */
@Composable
private fun FoundFriends(state: LiveGamesState, onAction: (LiveGamesAction) -> Unit) {
    val friends = state.foundFriendIds
    if (friends.isEmpty()) {
        Text(
            text = stringResource(Res.string.live_friend_search_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
        )
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(top = 8.dp)) {
        friendSection(Res.string.live_invite_here, friends[true].orEmpty(), state, onAction)
        friendSection(Res.string.live_invite_others, friends[false].orEmpty(), state, onAction)
    }
}

private fun LazyListScope.friendSection(
    title: StringResource,
    friendIds: List<String>,
    state: LiveGamesState,
    onAction: (LiveGamesAction) -> Unit,
) {
    if (friendIds.isEmpty()) return
    item(key = title.key) { ListSectionHeader(stringResource(title)) }
    items(friendIds, key = { it }) { friendId ->
        FriendRow(friend = state.users[friendId], onInviteClick = { onAction(LiveGamesAction.OnFriendInvite(friendId)) })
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
private fun GameOptionsPreview() {
    SchneaggchatTheme { GameOptions(games = previewGames.inPickingOrder(9), playerCount = 9, onPick = {}) }
}

@Preview
@Composable
private fun InviteFriendsPreview() {
    SchneaggchatTheme { Column { InviteFriends(state = previewLobbyState(), onAction = {}) } }
}
