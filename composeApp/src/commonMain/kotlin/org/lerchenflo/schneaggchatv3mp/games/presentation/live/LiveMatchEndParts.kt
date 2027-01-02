package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.ProminentButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ConfettiBurst
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_back_to_games
import schneaggchatv3mp.composeapp.generated.resources.live_back_to_lobby
import schneaggchatv3mp.composeapp.generated.resources.live_end_draw
import schneaggchatv3mp.composeapp.generated.resources.live_end_winner
import schneaggchatv3mp.composeapp.generated.resources.live_end_you_won
import schneaggchatv3mp.composeapp.generated.resources.live_join
import schneaggchatv3mp.composeapp.generated.resources.live_join_no_seat
import schneaggchatv3mp.composeapp.generated.resources.live_error_too_few_players
import schneaggchatv3mp.composeapp.generated.resources.live_party_end
import schneaggchatv3mp.composeapp.generated.resources.live_play_again
import schneaggchatv3mp.composeapp.generated.resources.live_play_again_waiting

// What the end of every live game has in common

private val PODIUM_SCENE_HEIGHT = 240.dp
private val SIDE_BUTTONS_WIDTH = 300.dp
private val PODIUM_MAX_WIDTH = 380.dp

/** First, second, third. */
private val PODIUM_STEP_HEIGHTS = listOf(100.dp, 82.dp, 68.dp)

/** One player in the final list. */
internal data class LiveEndLine(
    val place: Int,
    /** Null for a bot. */
    val user: UserIdentity?,
    val name: String,
    val isOwn: Boolean,
    val score: String,
    val detail: String? = null,
)

/**
 * The server ends a match together with its last moment, so that one is seen for [millis] first.
 * [lastMoment] null, for who comes back later: the end at once.
 */
@Composable
internal fun rememberIsEndDue(isOver: Boolean, lastMoment: Any?, millis: Long): Boolean {
    var isSeen by rememberSaveable(lastMoment) { mutableStateOf(lastMoment == null) }
    LaunchedEffect(lastMoment) {
        delay(millis)
        isSeen = true
    }
    return isOver && isSeen
}

/**
 * The end of a match: who won, everyone's place, and the way to the next one. [lines] are sorted by place.
 *
 * @param lobby null leaves the buttons out, for a result between two rounds.
 */
@Composable
internal fun LiveMatchEnd(
    gameId: LiveGameId,
    lines: List<LiveEndLine>,
    /** Empty: nobody won, see [noWinnerText]. */
    winnerNames: List<String>,
    isOwnWin: Boolean,
    lobby: LiveLobby?,
    ownUserId: String,
    users: Map<String, UserIdentity>,
    onPlayAgainClick: () -> Unit,
    onBackToLobbyClick: () -> Unit,
    modifier: Modifier = Modifier,
    noWinnerText: StringResource = Res.string.live_end_draw,
    /** One more line below the winner. */
    note: String? = null,
    /** Whose pictures the game shows, below everything else. */
    credits: String? = null,
    /** Null: the podium. */
    picture: (@Composable () -> Unit)? = null,
    /** Something of the match to look at again, below everybody's place. */
    extra: (@Composable () -> Unit)? = null,
) {
    val result = @Composable { resultModifier: Modifier ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = resultModifier,
        ) {
            item {
                if (picture != null) {
                    picture()
                } else {
                    LivePodium(places = lines.take(3).map { LivePodiumPlace(place = it.place, user = it.user, name = it.name) }, gameId = gameId)
                }
            }
            item { LiveWinnerTitle(winnerNames = winnerNames, isOwnWin = isOwnWin, noWinnerText = noWinnerText, modifier = Modifier.padding(top = 8.dp)) }
            if (note != null) item { EndNote(note) }
            item { Spacer(Modifier.height(8.dp)) }
            items(lines) { line ->
                LivePlayerLine(place = line.place, user = line.user, name = line.name, isOwn = line.isOwn, detail = line.detail) {
                    Text(
                        text = line.score,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            if (extra != null) item { extra() }
            if (credits != null) item { EndNote(credits, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 8.dp)) }
        }
    }
    val buttons = @Composable { buttonsModifier: Modifier ->
        if (lobby != null) {
            LiveMatchEndButtons(
                lobby = lobby,
                ownUserId = ownUserId,
                users = users,
                onPlayAgainClick = onPlayAgainClick,
                onBackToLobbyClick = onBackToLobbyClick,
                modifier = buttonsModifier,
            )
        }
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // Below the result the buttons would leave nothing of it
        if (isLowAndWide) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                result(Modifier.weight(1f))
                buttons(Modifier.width(SIDE_BUTTONS_WIDTH))
            }
        } else {
            Column(modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxSize()) {
                result(Modifier.weight(1f))
                buttons(Modifier)
            }
        }
        if (isOwnWin) ConfettiBurst(key = gameId)
    }
}

@Composable
private fun EndNote(text: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.bodyMedium) {
    Text(
        text = text,
        style = style,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}

/** Who stands on the podium of a match's end; [user] null for a bot. Several can share a [place] from 1 to 3. */
internal data class LivePodiumPlace(val place: Int, val user: UserIdentity?, val name: String)

/** The first three on their steps, the best one in the middle; with fewer players fewer steps. */
@Composable
internal fun LivePodium(places: List<LivePodiumPlace>, gameId: LiveGameId?, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().height(PODIUM_SCENE_HEIGHT), contentAlignment = Alignment.BottomCenter) {
        LiveScenery(gameId = gameId, modifier = Modifier.matchParentSize().clip(SCENERY_SHAPE))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.widthIn(max = PODIUM_MAX_WIDTH).padding(horizontal = 12.dp),
        ) {
            // With two players the winner stands left, away from the game's badge
            val leftToRight = if (places.size > 2) listOf(1, 0, 2) else listOf(0, 1)
            leftToRight.forEach { index ->
                places.getOrNull(index)?.let { PodiumStep(place = it, modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun PodiumStep(place: LivePodiumPlace, modifier: Modifier = Modifier) {
    val isFirst = place.place == 1
    val background = if (isFirst) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest
    val content = if (isFirst) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        LiveSnail(user = place.user, isBot = place.user == null, isOut = true, height = if (isFirst) 76.dp else 58.dp)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .height(PODIUM_STEP_HEIGHTS[place.place.coerceIn(1, PODIUM_STEP_HEIGHTS.size) - 1])
                .background(background, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .padding(6.dp),
        ) {
            Text(text = place.place.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = content)
            Text(
                text = place.name,
                style = MaterialTheme.typography.labelLarge,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Computer players can share one name, it is said once. */
@Composable
internal fun liveWinnerText(winnerNames: List<String>, isOwnWin: Boolean, noWinnerText: StringResource = Res.string.live_end_draw): String = when {
    isOwnWin -> stringResource(Res.string.live_end_you_won)
    winnerNames.isEmpty() -> stringResource(noWinnerText)
    else -> stringResource(Res.string.live_end_winner, winnerNames.distinct().joinToString())
}

@Composable
private fun LiveWinnerTitle(winnerNames: List<String>, isOwnWin: Boolean, noWinnerText: StringResource, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = liveWinnerText(winnerNames, isOwnWin, noWinnerText),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Play the same again, as soon as all players want to, or back to the lobby. Everyone goes back on
 * their own; once the lobby is open again, that is the only way.
 */
@Composable
private fun LiveMatchEndButtons(
    lobby: LiveLobby,
    ownUserId: String,
    users: Map<String, UserIdentity>,
    onPlayAgainClick: () -> Unit,
    onBackToLobbyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val players = lobby.players.filter { it.connected }
    val isPlayer = players.any { it.userId == ownUserId }
    // Everybody who stayed wants to, but the server starts nothing with so few: more can only be invited in the lobby
    val isTooFewToPlay = lobby.rematchUserIds.containsAll(players.map { it.userId }) && players.size < (lobby.minPlayers ?: 0)
    val partyAccess = LocalLiveParty.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth().padding(16.dp),
    ) {
        if (partyAccess != null) {
            LivePartyStrip(party = partyAccess.party, lobby = lobby, users = users)
        } else if (lobby.rematchUserIds.isNotEmpty()) {
            WantToPlayAgain(users = lobby.rematchUserIds.map { users[it] })
        }
        when {
            partyAccess?.party?.isOver == true -> LivePartyWinnerButton(partyAccess)
            !lobby.isMatchOver -> Unit
            !isPlayer -> JoinNextMatch(hasSeat = ownUserId in lobby.canJoinUserIds, onClick = onPlayAgainClick)
            partyAccess?.party?.nextAt != null -> LivePartyNextGameButton(access = partyAccess, hasContinued = ownUserId in lobby.rematchUserIds, onClick = onPlayAgainClick)
            ownUserId in lobby.rematchUserIds -> Text(
                text = if (isTooFewToPlay) {
                    stringResource(Res.string.live_error_too_few_players)
                } else {
                    stringResource(Res.string.live_play_again_waiting, lobby.rematchUserIds.size, players.size)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            else -> ProminentButton(
                text = stringResource(Res.string.live_play_again),
                onClick = onPlayAgainClick,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        NormalButton(
            text = stringResource(
                when {
                    lobby.isGone -> Res.string.live_back_to_games
                    partyAccess?.onEndClick != null -> Res.string.live_party_end
                    else -> Res.string.live_back_to_lobby
                }
            ),
            onClick = partyAccess?.onEndClick ?: onBackToLobbyClick,
            primary = !lobby.isMatchOver || isTooFewToPlay,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** For who only watched this match. */
@Composable
private fun JoinNextMatch(hasSeat: Boolean, onClick: () -> Unit) {
    if (!hasSeat) EndNote(stringResource(Res.string.live_join_no_seat))
    ProminentButton(
        text = stringResource(Res.string.live_join),
        onClick = onClick,
        enabled = hasSeat,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** The snails of everyone who already said yes. */
@Composable
private fun WantToPlayAgain(users: List<UserIdentity?>) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(users) { LiveSnail(user = it, isOut = true, height = 44.dp) }
    }
}

/** Instead of the podium when a side wins together: its snails side by side, null for a bot. */
@Composable
internal fun LiveWinningSide(gameId: LiveGameId, winners: List<UserIdentity?>, modifier: Modifier = Modifier) {
    val snailHeight = when (winners.size) {
        1, 2 -> 80.dp
        3 -> 64.dp
        else -> 48.dp
    }
    LiveScenery(gameId = gameId, modifier = modifier.fillMaxWidth().height(PODIUM_SCENE_HEIGHT).clip(SCENERY_SHAPE)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp).padding(bottom = 12.dp),
        ) {
            winners.forEach { LiveSnail(user = it, isBot = it == null, isOut = true, height = snailHeight) }
        }
    }
}

/** Place, picture and name of a player in a result list; the own line stands out. */
@Composable
internal fun LivePlayerLine(
    place: Int,
    /** Null for a bot. */
    user: UserIdentity?,
    name: String,
    isOwn: Boolean,
    modifier: Modifier = Modifier,
    detail: String? = null,
    end: @Composable () -> Unit,
) {
    val background = if (isOwn) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().background(background, MaterialTheme.shapes.medium).padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = place.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(28.dp),
        )
        LiveAvatar(user = user, isBot = user == null, size = 36.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isOwn) FontWeight.Bold else null,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (detail != null) {
                Text(text = detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        end()
    }
}

@Preview
@Composable
private fun LivePodiumPreview() {
    val places = previewUsers.values.take(3).mapIndexed { index, user -> LivePodiumPlace(place = if (index == 0) 1 else 2, user = user, name = user.name.text()) }
    SchneaggchatTheme { LivePodium(places = places, gameId = LiveGameId.SCHNEAGG_IO) }
}

@Preview
@Composable
private fun LiveWinnerTitlePreview() {
    SchneaggchatTheme { LiveWinnerTitle(winnerNames = listOf("Ben"), isOwnWin = false, noWinnerText = Res.string.live_end_draw) }
}

@Preview
@Composable
private fun LivePlayerLinePreview() {
    SchneaggchatTheme {
        LivePlayerLine(place = 1, user = previewUser("ben", "Ben"), name = "Ben", isOwn = true, detail = "1.3 km") { Text("+4926") }
    }
}

@Preview
@Composable
private fun JoinNextMatchPreview() {
    SchneaggchatTheme {
        Column {
            JoinNextMatch(hasSeat = true, onClick = {})
            JoinNextMatch(hasSeat = false, onClick = {})
        }
    }
}

@Preview
@Composable
private fun LiveMatchEndButtonsPreview() {
    val lobby = previewLobbyState().lobby?.copy(rematchUserIds = setOf("ben")) ?: return
    SchneaggchatTheme {
        LiveMatchEndButtons(lobby = lobby, ownUserId = "anna", users = previewUsers, onPlayAgainClick = {}, onBackToLobbyClick = {})
    }
}

@Preview
@Composable
private fun LiveMatchEndPreview() {
    val lines = previewUsers.values.take(3).mapIndexed { index, user ->
        LiveEndLine(place = index + 1, user = user, name = user.name.text(), isOwn = index == 0, score = "${3 - index}")
    }
    SchneaggchatTheme {
        LiveMatchEnd(
            gameId = LiveGameId.SCHNEAGG_IO,
            lines = lines,
            winnerNames = listOf("Anna"),
            isOwnWin = true,
            lobby = previewLobbyState().lobby,
            ownUserId = "anna",
            users = previewUsers,
            onPlayAgainClick = {},
            onBackToLobbyClick = {},
        )
    }
}

@Preview
@Composable
private fun LiveWinningSidePreview() {
    SchneaggchatTheme { LiveWinningSide(gameId = LiveGameId.UNDERCOVER_LIVE, winners = previewUsers.values.toList()) }
}
