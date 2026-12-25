package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveParty
import org.lerchenflo.schneaggchatv3mp.games.domain.live.description
import org.lerchenflo.schneaggchatv3mp.games.domain.live.title
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.live_member_ready
import schneaggchatv3mp.composeapp.generated.resources.live_party_end
import schneaggchatv3mp.composeapp.generated.resources.live_party_end_message
import schneaggchatv3mp.composeapp.generated.resources.live_party_end_title
import schneaggchatv3mp.composeapp.generated.resources.live_party_game_number
import schneaggchatv3mp.composeapp.generated.resources.live_party_next_game
import schneaggchatv3mp.composeapp.generated.resources.live_party_next_game_waiting
import schneaggchatv3mp.composeapp.generated.resources.live_party_no_winner
import schneaggchatv3mp.composeapp.generated.resources.live_party_no_winner_note
import schneaggchatv3mp.composeapp.generated.resources.live_party_nobody_won
import schneaggchatv3mp.composeapp.generated.resources.live_party_show_winner
import schneaggchatv3mp.composeapp.generated.resources.live_party_wins
import schneaggchatv3mp.composeapp.generated.resources.live_party_wins_after

/** The result of the last game is seen this long before the winner of the party. */
private const val LAST_RESULT_MILLIS = 5_000L

/** For the end screen of a game that belongs to a party. */
internal class LivePartyAccess(
    val party: LiveParty,
    val serverNow: () -> Long,
    val onWinnerClick: () -> Unit,
    /** Null for who can't end the party for everybody. */
    val onEndClick: (() -> Unit)?,
)

internal fun partyAccess(state: LiveGamesState, serverNow: () -> Long, onAction: (LiveGamesAction) -> Unit): LivePartyAccess? {
    val lobby = state.lobby ?: return null
    val party = lobby.party ?: return null
    return LivePartyAccess(
        party = party,
        serverNow = serverNow,
        onWinnerClick = { onAction(LiveGamesAction.OnPartyWinnerClick) },
        onEndClick = { onAction(LiveGamesAction.OnBackClick) }.takeIf { lobby.endsPartyWhenLeftBy(state.ownUserId) },
    )
}

/** Null outside of a party. */
internal val LocalLiveParty = compositionLocalOf<LivePartyAccess?> { null }

/** Everybody's wins so far, and who is ready for the next game. */
@Composable
internal fun LivePartyStrip(party: LiveParty, lobby: LiveLobby, users: Map<String, UserIdentity>, modifier: Modifier = Modifier) {
    val presentIds = lobby.players.filter { it.connected }.map { it.userId }.toSet()
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(
            text = stringResource(Res.string.live_party_wins_after, party.number, party.total),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LivePlayerStrip(userIds = party.standings.map { it.userId }, users = users, isOut = { it !in presentIds }) { userId ->
            WinsBadge(wins = party.wins[userId] ?: 0)
            if (userId in lobby.rematchUserIds) LiveDoneBadge(description = stringResource(Res.string.live_member_ready))
        }
    }
}

@Composable
private fun BoxScope.WinsBadge(wins: Int) {
    val description = pluralStringResource(Res.plurals.live_party_wins, wins, wins)
    Text(
        text = wins.toString(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(x = 6.dp, y = (-2).dp)
            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
            .widthIn(min = 18.dp)
            .padding(horizontal = 4.dp)
            .clearAndSetSemantics { contentDescription = description },
    )
}

/** Nothing while no game follows. */
@Composable
internal fun LivePartyNextGameButton(access: LivePartyAccess, hasContinued: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    LiveNextRoundButton(
        nextAt = access.party.nextAt ?: return,
        hasContinued = hasContinued,
        serverNow = access.serverNow,
        onClick = onClick,
        text = Res.string.live_party_next_game,
        waitingText = Res.string.live_party_next_game_waiting,
        modifier = modifier,
    )
}

/** Goes on by itself after a moment. */
@Composable
internal fun LivePartyWinnerButton(access: LivePartyAccess, modifier: Modifier = Modifier) {
    val shownUntil = rememberSaveable { access.serverNow() + LAST_RESULT_MILLIS }
    LaunchedEffect(shownUntil) {
        delay(shownUntil - access.serverNow())
        access.onWinnerClick()
    }
    LiveNextRoundButton(
        nextAt = shownUntil,
        hasContinued = false,
        serverNow = access.serverNow,
        onClick = access.onWinnerClick,
        text = Res.string.live_party_show_winner,
        modifier = modifier,
    )
}

/** Who won the party, everybody's wins, and which games it was made of. */
@Composable
internal fun LivePartyEnd(state: LiveGamesState, party: LiveParty, onAction: (LiveGamesAction) -> Unit, modifier: Modifier = Modifier) {
    val winnerIds = party.winnerIds.orEmpty()
    Column(modifier = modifier.fillMaxSize()) {
        LiveGameTitle(title = stringResource(LiveGameId.PARTY_LIVE.title), onBackClick = { onAction(LiveGamesAction.OnBackClick) })
        LiveMatchEnd(
            gameId = LiveGameId.PARTY_LIVE,
            lines = party.standings.map { standing ->
                val user = state.users[standing.userId]
                LiveEndLine(
                    place = standing.place,
                    user = user,
                    name = user?.name.text(),
                    isOwn = standing.userId == state.ownUserId,
                    score = pluralStringResource(Res.plurals.live_party_wins, standing.wins, standing.wins),
                )
            },
            winnerNames = winnerIds.map { state.users[it]?.name.text() },
            isOwnWin = state.ownUserId in winnerIds,
            lobby = state.lobby,
            ownUserId = state.ownUserId,
            users = state.users,
            onPlayAgainClick = { onAction(LiveGamesAction.OnReadyChange(isReady = true)) },
            onBackToLobbyClick = { onAction(LiveGamesAction.OnBackClick) },
            noWinnerText = Res.string.live_party_no_winner,
            note = if (winnerIds.isEmpty() && party.wins.values.any { it > 0 }) stringResource(Res.string.live_party_no_winner_note) else null,
            extra = { PartyGames(party = party, users = state.users) },
        )
    }
}

@Composable
private fun PartyGames(party: LiveParty, users: Map<String, UserIdentity>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp)) {
        party.games.zip(party.winnersOfGames).forEach { (gameId, winnerIds) ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = gameId.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Text(
                    text = stringResource(gameId.title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (winnerIds.isEmpty()) stringResource(Res.string.live_party_nobody_won) else winnerIds.map { users[it]?.name.text() }.joinToString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Which game comes next, during its countdown. */
@Composable
internal fun LivePartyGameIntro(party: LiveParty, gameId: LiveGameId?, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.live_party_game_number, party.number, party.total),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(gameId.title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(gameId.description),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp),
        )
    }
}

@Composable
internal fun EndPartyDialog(onAction: (LiveGamesAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(LiveGamesAction.OnEndPartyDismiss) },
        title = { Text(stringResource(Res.string.live_party_end_title)) },
        text = { Text(stringResource(Res.string.live_party_end_message)) },
        confirmButton = {
            NormalButton(text = stringResource(Res.string.live_party_end), onClick = { onAction(LiveGamesAction.OnEndPartyConfirm) }, destructive = true)
        },
        dismissButton = {
            NormalButton(text = stringResource(Res.string.cancel), onClick = { onAction(LiveGamesAction.OnEndPartyDismiss) }, primary = false)
        },
    )
}

@Preview
@Composable
private fun LivePartyStripPreview() {
    val lobby = previewLobbyState().lobby?.copy(rematchUserIds = setOf("ben")) ?: return
    SchneaggchatTheme { LivePartyStrip(party = previewParty(), lobby = lobby, users = previewUsers) }
}

@Preview
@Composable
private fun LivePartyEndPreview() {
    SchneaggchatTheme { LivePartyEnd(state = previewLobbyState(), party = previewParty(winnerIds = setOf("ben")), onAction = {}) }
}

@Preview
@Composable
private fun LivePartyGameIntroPreview() {
    SchneaggchatTheme { LivePartyGameIntro(party = previewParty(), gameId = LiveGameId.SWIPE_LIVE) }
}

@Preview
@Composable
private fun EndPartyDialogPreview() {
    SchneaggchatTheme { EndPartyDialog(onAction = {}) }
}
