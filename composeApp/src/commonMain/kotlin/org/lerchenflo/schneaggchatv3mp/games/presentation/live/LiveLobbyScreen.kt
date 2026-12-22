package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameProposal
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobbyPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveRole
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.ProminentButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.TitleMenuItem
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.live_change_game
import schneaggchatv3mp.composeapp.generated.resources.live_get_ready
import schneaggchatv3mp.composeapp.generated.resources.live_leave
import schneaggchatv3mp.composeapp.generated.resources.live_lobby_of
import schneaggchatv3mp.composeapp.generated.resources.live_play_along
import schneaggchatv3mp.composeapp.generated.resources.live_propose_game
import schneaggchatv3mp.composeapp.generated.resources.live_proposal_accept
import schneaggchatv3mp.composeapp.generated.resources.live_proposal_text
import schneaggchatv3mp.composeapp.generated.resources.live_proposal_withdraw
import schneaggchatv3mp.composeapp.generated.resources.live_ready
import schneaggchatv3mp.composeapp.generated.resources.live_ready_undo
import schneaggchatv3mp.composeapp.generated.resources.live_start
import schneaggchatv3mp.composeapp.generated.resources.live_waiting_for_host
import schneaggchatv3mp.composeapp.generated.resources.live_waiting_for_players
import schneaggchatv3mp.composeapp.generated.resources.live_watch_only
import schneaggchatv3mp.composeapp.generated.resources.live_watching

private const val COUNTDOWN_REFRESH_MILLIS = 100L

/** The lobby before a match: game and settings on top, who is in it below, ready or start at the bottom. */
@Composable
fun LiveLobbyContent(
    state: LiveGamesState,
    lobby: LiveLobby,
    serverNow: () -> Long,
    onAction: (LiveGamesAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            ActivityTitle(
                title = stringResource(Res.string.live_lobby_of, state.users[lobby.hostId]?.name.text()),
                onBackClick = { onAction(LiveGamesAction.OnBackClick) },
                menuItems = lobbyMenu(state, onAction),
            )
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f).widthIn(max = LIVE_CONTENT_MAX_WIDTH),
            ) {
                item(key = "game") { GameCard(state = state, lobby = lobby, onAction = onAction) }
                if (lobby.proposals.isNotEmpty()) {
                    item(key = "proposals") { ProposalsCard(state = state, proposals = lobby.proposals, onAction = onAction) }
                }
                item(key = "settings") { LiveSettingsCard(state = state, lobby = lobby, onAction = onAction) }
                liveMembers(state = state, lobby = lobby, onAction = onAction)
            }
            LobbyBottomBar(state = state, lobby = lobby, onAction = onAction)
        }
        val startsAt = lobby.startsAt
        if (lobby.phase == LiveLobbyPhase.STARTING && startsAt != null) {
            StartCountdown(
                startsAt = startsAt,
                serverNow = serverNow,
                onCancelClick = { onAction(LiveGamesAction.OnCancelStartClick) }.takeIf { state.isHost },
            )
        }
    }
}

@Composable
private fun lobbyMenu(state: LiveGamesState, onAction: (LiveGamesAction) -> Unit): List<TitleMenuItem> = buildList {
    if (state.ownMember?.role == LiveRole.PLAYER) {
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

@Composable
private fun GameCard(state: LiveGamesState, lobby: LiveLobby, onAction: (LiveGamesAction) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                LiveGameIcon(gameId = lobby.gameId)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(lobby.gameId.title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(text = stringResource(lobby.gameId.description), style = MaterialTheme.typography.bodyMedium)
                }
            }
            // With a single game there is nothing to change or propose
            if (state.games.size > 1) {
                val isHost = state.isHost
                TextButton(
                    onClick = {
                        onAction(LiveGamesAction.OnSheetOpen(if (isHost) LiveSheet.CHANGE_GAME else LiveSheet.PROPOSE_GAME))
                    },
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(
                        text = stringResource(if (isHost) Res.string.live_change_game else Res.string.live_propose_game),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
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
                        isOwn -> TextButton(onClick = { onAction(LiveGamesAction.OnProposalWithdraw) }) {
                            Text(
                                text = stringResource(Res.string.live_proposal_withdraw),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The host starts, also when they only watch; the other players say ready; who watches can take a free seat. */
@Composable
private fun LobbyBottomBar(state: LiveGamesState, lobby: LiveLobby, onAction: (LiveGamesAction) -> Unit) {
    val own = state.ownMember ?: return
    val isPlayer = own.role == LiveRole.PLAYER
    val waitingCount = lobby.players.count { !it.ready && it.userId != lobby.hostId }
    val hint = when {
        state.isHost && waitingCount > 0 -> stringResource(Res.string.live_waiting_for_players, waitingCount)
        !isPlayer -> stringResource(Res.string.live_watching)
        !state.isHost && own.ready -> stringResource(Res.string.live_waiting_for_host)
        else -> null
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxWidth().padding(16.dp),
    ) {
        if (hint != null) {
            Text(text = hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!isPlayer) {
            NormalButton(
                text = stringResource(Res.string.live_play_along),
                onClick = { onAction(LiveGamesAction.OnRoleChange(LiveRole.PLAYER)) },
                primary = !state.isHost,
                disabled = !state.hasFreeSeat,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        when {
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
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Counts down over the lobby and keeps touches away from it; only the host can stop it. */
@Composable
private fun StartCountdown(startsAt: Long, serverNow: () -> Long, onCancelClick: (() -> Unit)?) {
    val seconds by rememberSecondsUntil(startsAt, serverNow)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) { },
    ) {
        Text(
            text = stringResource(Res.string.live_get_ready),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = seconds.coerceAtLeast(1).toString(),
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        if (onCancelClick != null) {
            NormalButton(text = stringResource(Res.string.cancel), onClick = onCancelClick, primary = false)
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
private fun StartCountdownPreview() {
    SchneaggchatTheme { StartCountdown(startsAt = 3000L, serverNow = { 0L }, onCancelClick = {}) }
}

@Preview
@Composable
private fun ProposalsCardPreview() {
    val state = previewLobbyState()
    SchneaggchatTheme { ProposalsCard(state = state, proposals = state.lobby?.proposals.orEmpty(), onAction = {}) }
}
