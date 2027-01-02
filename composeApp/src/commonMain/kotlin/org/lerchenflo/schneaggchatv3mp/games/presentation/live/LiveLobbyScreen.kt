package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameProposal
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobbyPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveRole
import org.lerchenflo.schneaggchatv3mp.games.domain.live.description
import org.lerchenflo.schneaggchatv3mp.games.domain.live.title
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameMusicButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.ProminentButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.TitleMenuItem
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_change_game
import schneaggchatv3mp.composeapp.generated.resources.live_leave
import schneaggchatv3mp.composeapp.generated.resources.live_lobby_of
import schneaggchatv3mp.composeapp.generated.resources.live_missing_players
import schneaggchatv3mp.composeapp.generated.resources.live_missing_players_bots_tip
import schneaggchatv3mp.composeapp.generated.resources.live_missing_players_tip
import schneaggchatv3mp.composeapp.generated.resources.live_play_again
import schneaggchatv3mp.composeapp.generated.resources.live_play_again_waiting
import schneaggchatv3mp.composeapp.generated.resources.live_play_along
import schneaggchatv3mp.composeapp.generated.resources.live_proposal_accept
import schneaggchatv3mp.composeapp.generated.resources.live_proposal_text
import schneaggchatv3mp.composeapp.generated.resources.live_proposal_withdraw
import schneaggchatv3mp.composeapp.generated.resources.live_propose_game
import schneaggchatv3mp.composeapp.generated.resources.live_ready
import schneaggchatv3mp.composeapp.generated.resources.live_ready_count
import schneaggchatv3mp.composeapp.generated.resources.live_ready_undo
import schneaggchatv3mp.composeapp.generated.resources.live_settings
import schneaggchatv3mp.composeapp.generated.resources.live_rules
import schneaggchatv3mp.composeapp.generated.resources.live_start
import schneaggchatv3mp.composeapp.generated.resources.live_waiting_for_host
import schneaggchatv3mp.composeapp.generated.resources.live_watch_only
import schneaggchatv3mp.composeapp.generated.resources.live_watching

private const val COUNTDOWN_REFRESH_MILLIS = 100L

/** From this width on the game is beside the seats. */
private val SIDE_BY_SIDE_MIN_WIDTH = 760.dp
private val WIDE_LOBBY_MAX_WIDTH = 1100.dp

private val SCENERY_HEIGHT = 170.dp

/** With this many players the scenery gets lower, so more of them fit on the screen. */
private const val CROWD_SIZE = 8
private val CROWD_SCENERY_HEIGHT = 88.dp

/** The lobby before a match: the game on top, who is in it on their seats, ready or start at the bottom. */
@Composable
fun LiveLobbyContent(
    state: LiveGamesState,
    lobby: LiveLobby,
    serverNow: () -> Long,
    onAction: (LiveGamesAction) -> Unit,
    scenery: @Composable (LiveGameId?, Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val knownUserIds = remember(lobby.lobbyId) { lobby.members.map { it.userId }.toSet() }
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            ActivityTitle(
                isTitleScrollable = false,
                title = stringResource(Res.string.live_lobby_of, state.users[lobby.hostId]?.name.text()),
                onBackClick = { onAction(LiveGamesAction.OnBackClick) },
                actions = {
                    GameMusicButton()
                    OpenChatButton(chatAccess(state, onAction))
                },
                menuItems = lobbyMenu(state, onAction),
            )
            BoxWithConstraints(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                if (maxWidth >= SIDE_BY_SIDE_MIN_WIDTH) {
                    Row(modifier = Modifier.widthIn(max = WIDE_LOBBY_MAX_WIDTH), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 16.dp)) {
                            LobbyGame(state = state, lobby = lobby, scenery = scenery, onAction = onAction)
                        }
                        Seats(state, lobby, knownUserIds, onAction, scenery, modifier = Modifier.weight(1f), isGameShown = false)
                    }
                } else {
                    Seats(state, lobby, knownUserIds, onAction, scenery, modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH), isGameShown = true)
                }
            }
            LobbyBottomBar(state = state, lobby = lobby, party = partyAccess(state, serverNow, onAction)?.takeUnless { it.party.isOver }, onAction = onAction)
        }
        val startsAt = lobby.startsAt
        if (lobby.phase == LiveLobbyPhase.STARTING && startsAt != null) {
            LiveStartCountdown(
                gameId = lobby.gameId,
                players = lobby.players.map { state.users[it.userId] },
                startsAt = startsAt,
                serverNow = serverNow,
                // Once a party runs, its games follow each other without a way back
                onCancelClick = { onAction(LiveGamesAction.OnCancelStartClick) }.takeIf { state.isHost && (lobby.party == null || lobby.party.number == 1) },
                party = lobby.party,
            )
        }
    }
}

@Composable
private fun Seats(
    state: LiveGamesState,
    lobby: LiveLobby,
    knownUserIds: Set<String>,
    onAction: (LiveGamesAction) -> Unit,
    scenery: @Composable (LiveGameId?, Modifier) -> Unit,
    modifier: Modifier,
    isGameShown: Boolean,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(SEAT_MIN_WIDTH),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        modifier = modifier,
    ) {
        if (isGameShown) fullWidthItem("game") { LobbyGame(state = state, lobby = lobby, scenery = scenery, onAction = onAction) }
        lobbySeats(state = state, lobby = lobby, knownUserIds = knownUserIds, onAction = onAction)
    }
}

@Composable
private fun lobbyMenu(state: LiveGamesState, onAction: (LiveGamesAction) -> Unit): List<TitleMenuItem> = buildList {
    if (state.ownMember?.role == LiveRole.PLAYER && state.lobby?.isMatchOver == false) {
        add(
            TitleMenuItem(
                text = stringResource(Res.string.live_watch_only),
                icon = Icons.Default.Visibility,
                onClick = { onAction(LiveGamesAction.OnRoleChange(LiveRole.SPECTATOR)) },
            )
        )
    }
    add(
        TitleMenuItem(
            text = stringResource(Res.string.live_leave),
            icon = Icons.AutoMirrored.Filled.Logout,
            onClick = { onAction(LiveGamesAction.OnBackClick) },
            isDestructive = true,
        )
    )
}

/** The game's scenery with its name, what is set, and what the others would rather play. */
@Composable
private fun LobbyGame(
    state: LiveGamesState,
    lobby: LiveLobby,
    scenery: @Composable (LiveGameId?, Modifier) -> Unit,
    onAction: (LiveGamesAction) -> Unit,
) {
    val sceneryHeight by animateDpAsState(if (lobby.players.size < CROWD_SIZE) SCENERY_HEIGHT else CROWD_SCENERY_HEIGHT)
    Column(modifier = Modifier.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        scenery(lobby.chosenGameId, Modifier.fillMaxWidth().height(sceneryHeight).clip(SCENERY_SHAPE))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(lobby.chosenGameId.title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
            )
            if (lobby.rules != null) {
                IconButton(onClick = { onAction(LiveGamesAction.OnSheetOpen(LiveSheet.RULES)) }) {
                    Icon(imageVector = Icons.Outlined.Info, contentDescription = stringResource(Res.string.live_rules), tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(lobby.chosenGameId.description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            // With a single game there is nothing to change or propose, and a party goes on
            if (state.games.size > 1 && lobby.party?.isOver != false) {
                NormalButton(
                    text = stringResource(if (state.isHost) Res.string.live_change_game else Res.string.live_propose_game),
                    onClick = {
                        onAction(LiveGamesAction.OnSheetOpen(if (state.isHost) LiveSheet.CHANGE_GAME else LiveSheet.PROPOSE_GAME))
                    },
                    primary = false,
                )
            }
        }
        SettingsLine(state = state, lobby = lobby, onClick = { onAction(LiveGamesAction.OnSheetOpen(LiveSheet.SETTINGS)) })
        if (lobby.proposals.isNotEmpty()) ProposalsCard(state = state, proposals = lobby.proposals, onAction = onAction)
    }
}

/** What is set, at a glance; a tap opens all settings. */
@Composable
private fun SettingsLine(state: LiveGamesState, lobby: LiveLobby, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Icon(imageVector = Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                text = settingsSummary(state, lobby),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(Res.string.live_settings),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** What the others would like to play: the host switches to it with one tap. */
@Composable
private fun ProposalsCard(
    state: LiveGamesState,
    proposals: List<LiveGameProposal>,
    onAction: (LiveGamesAction) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            // One row per game, however many want it
            proposals.groupBy { it.gameWireId }.forEach { (gameWireId, sameGame) ->
                val names = sameGame.map { state.users[it.userId]?.name.text() }.joinToString()
                val isOwn = sameGame.any { it.userId == state.ownUserId }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(
                            Res.string.live_proposal_text,
                            names,
                            stringResource(LiveGameId.ofWireId(gameWireId).title),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                    )
                    when {
                        state.isHost -> NormalButton(
                            text = stringResource(Res.string.live_proposal_accept),
                            onClick = { onAction(LiveGamesAction.OnProposalAccept(gameWireId)) },
                        )
                        isOwn -> NormalButton(
                            text = stringResource(Res.string.live_proposal_withdraw),
                            onClick = { onAction(LiveGamesAction.OnProposalWithdraw) },
                            primary = false,
                        )
                    }
                }
            }
        }
    }
}

/** The host starts, also when they only watch; the other players say ready; who watches can take a free seat. */
@Composable
private fun LobbyBottomBar(state: LiveGamesState, lobby: LiveLobby, party: LivePartyAccess?, onAction: (LiveGamesAction) -> Unit) {
    val own = state.ownMember ?: return
    val isPlayer = own.role == LiveRole.PLAYER
    val playerCount = lobby.players.size
    val readyCount = lobby.players.count { lobby.isReady(it) }
    val hint = when {
        !isPlayer && !state.isHost -> stringResource(Res.string.live_watching)
        party != null -> null
        lobby.isMatchOver -> stringResource(Res.string.live_play_again_waiting, lobby.rematchUserIds.size, lobby.players.count { it.connected })
        // The warning says it already
        state.missingPlayers > 0 -> null
        readyCount < playerCount -> stringResource(Res.string.live_ready_count, readyCount, playerCount)
        !state.isHost -> stringResource(Res.string.live_waiting_for_host)
        else -> null
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxWidth().padding(16.dp),
    ) {
        if (state.missingPlayers > 0) MissingPlayersWarning(count = state.missingPlayers, canAddBots = state.lobbyGame?.hasBots == true)
        if (hint != null) {
            Text(text = hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!isPlayer && !lobby.isMatchOver) {
            NormalButton(
                text = stringResource(Res.string.live_play_along),
                onClick = { onAction(LiveGamesAction.OnRoleChange(LiveRole.PLAYER)) },
                primary = !state.isHost,
                disabled = !state.hasFreeSeat || !state.knowsLobbyGame,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (party != null) LivePartyStrip(party = party.party, lobby = lobby, users = state.users)
        when {
            party != null -> if (isPlayer) {
                LivePartyNextGameButton(access = party, hasContinued = state.ownUserId in lobby.rematchUserIds, onClick = { onAction(LiveGamesAction.OnReadyChange(true)) })
            }
            lobby.isMatchOver -> if (isPlayer) {
                ProminentButton(
                    text = stringResource(Res.string.live_play_again),
                    onClick = { onAction(LiveGamesAction.OnReadyChange(true)) },
                    enabled = state.ownUserId !in lobby.rematchUserIds,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            state.isHost -> ProminentButton(
                text = stringResource(Res.string.live_start),
                onClick = { onAction(LiveGamesAction.OnStartClick) },
                enabled = state.canStart,
                modifier = Modifier.fillMaxWidth(),
            )
            !isPlayer -> Unit
            own.ready -> NormalButton(
                text = stringResource(Res.string.live_ready_undo),
                onClick = { onAction(LiveGamesAction.OnReadyChange(false)) },
                primary = false,
                modifier = Modifier.fillMaxWidth(),
            )
            else -> ProminentButton(
                text = stringResource(Res.string.live_ready),
                onClick = { onAction(LiveGamesAction.OnReadyChange(true)) },
                enabled = state.knowsLobbyGame,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Nobody should wonder why the match can't start. */
@Composable
private fun MissingPlayersWarning(count: Int, canAddBots: Boolean) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Icon(imageVector = Icons.Default.GroupAdd, contentDescription = null)
            Column {
                Text(text = pluralStringResource(Res.plurals.live_missing_players, count, count), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(if (canAddBots) Res.string.live_missing_players_bots_tip else Res.string.live_missing_players_tip),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/** Whole seconds left until [serverTime], rounded up, 0 once it is over. */
@Composable
internal fun rememberSecondsUntil(serverTime: Long, serverNow: () -> Long) =
    produceState(initialValue = secondsBetween(serverNow(), serverTime), serverTime) {
        while (true) {
            value = secondsBetween(serverNow(), serverTime)
            delay(COUNTDOWN_REFRESH_MILLIS)
        }
    }

private fun secondsBetween(now: Long, serverTime: Long): Int = ((serverTime - now + 999) / 1000).coerceAtLeast(0).toInt()

@Preview
@Composable
private fun MissingPlayersWarningPreview() {
    SchneaggchatTheme { MissingPlayersWarning(count = 2, canAddBots = true) }
}

@Preview
@Composable
private fun ProposalsCardPreview() {
    val state = previewLobbyState()
    SchneaggchatTheme { ProposalsCard(state = state, proposals = state.lobby?.proposals.orEmpty(), onAction = {}) }
}
