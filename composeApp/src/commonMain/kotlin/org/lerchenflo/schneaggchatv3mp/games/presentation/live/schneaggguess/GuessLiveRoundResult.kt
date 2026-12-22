package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggguess

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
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
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessRoundResult
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.isPerfectRound
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.DistanceText
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.MapWithDetails
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.PointsBar
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.SchneaggguessMapContent
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.SchneaggguessMapSlot
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import org.lerchenflo.schneaggchatv3mp.utilities.geo.formatDistance
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_guess_best
import schneaggchatv3mp.composeapp.generated.resources.live_guess_damage
import schneaggchatv3mp.composeapp.generated.resources.live_guess_next_in
import schneaggchatv3mp.composeapp.generated.resources.live_guess_none
import schneaggchatv3mp.composeapp.generated.resources.live_guess_waiting_next
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_show_result
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_total_points

/** The photo spot with everyone's pins, the own result, and the list of all players to pull up. */
@Composable
internal fun GuessLiveRoundResult(
    state: GuessLiveState,
    map: SchneaggguessMapSlot,
    serverNow: () -> Long,
    onAction: (GuessLiveAction) -> Unit,
) {
    val result = state.match?.result ?: return
    val mapContent = state.mapStyle?.let {
        SchneaggguessMapContent(
            mapStyle = it,
            region = state.region,
            rounds = listOfNotNull(state.ownPlayedRound),
            playerPins = state.playerPins,
            actualSpot = result.position,
        )
    }
    MapWithDetails(
        map = { modifier -> if (mapContent != null) map(mapContent, modifier) },
        header = { OwnResult(state) },
        buttons = { NextStepButton(state = state, result = result, serverNow = serverNow, onClick = { onAction(GuessLiveAction.OnContinueClick) }) },
        details = { _, modifier -> ResultList(rows = state.resultRows, isDuel = state.isDuel, modifier = modifier) },
    )
}

@Composable
private fun OwnResult(state: GuessLiveState) {
    val played = state.ownPlayedRound
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            played != null -> {
                PointsBar(points = played.guess.points, modifier = Modifier.fillMaxWidth())
                DistanceText(playedRound = played, isPerfect = isPerfectRound(played.guess.points))
            }
            state.isPlaying -> Text(stringResource(Res.string.live_guess_none), style = MaterialTheme.typography.headlineSmall)
        }
        // Not when it is the own one
        val best = state.resultRows.firstOrNull()?.takeIf { !it.isOwn && it.distanceMeters != null }
        if (best != null) {
            Text(
                text = stringResource(Res.string.live_guess_best, best.user?.name.text(), formatDistance(best.distanceMeters ?: 0.0)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        state.ownStanding?.health?.takeIf { state.isDuel }?.let { HealthBar(health = it) }
    }
}

@Composable
private fun NextStepButton(state: GuessLiveState, result: GuessRoundResult, serverNow: () -> Long, onClick: () -> Unit) {
    val nextAt = result.nextAt
    if (nextAt == null) {
        NormalButton(
            text = stringResource(Res.string.schneaggguess_show_result),
            onClick = onClick,
            // The final standings come right behind the last result
            disabled = state.match?.end == null,
            modifier = Modifier.fillMaxWidth(),
        )
        return
    }
    val seconds by rememberSecondsUntil(nextAt, serverNow)
    val hasContinued = state.continuedRound == result.round || !state.isPlaying
    NormalButton(
        text = stringResource(if (hasContinued) Res.string.live_guess_waiting_next else Res.string.live_guess_next_in, seconds),
        onClick = { if (!hasContinued) onClick() },
        primary = !hasContinued,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** One row per player, so 50 players only make it longer. */
@Composable
private fun ResultList(rows: List<GuessResultRow>, isDuel: Boolean, modifier: Modifier = Modifier) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier.fillMaxWidth()) {
        itemsIndexed(rows, key = { _, row -> row.userId }) { index, row ->
            ResultRow(position = index + 1, row = row, isDuel = isDuel)
        }
    }
}

@Composable
private fun ResultRow(position: Int, row: GuessResultRow, isDuel: Boolean) {
    PlayerLine(
        place = position,
        user = row.user,
        isOwn = row.isOwn,
        detail = row.distanceMeters?.let(::formatDistance) ?: stringResource(Res.string.live_guess_none),
    ) {
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "+${row.result.points}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (isDuel) {
                    stringResource(Res.string.live_guess_damage, row.result.damage, row.standing?.health ?: 0)
                } else {
                    stringResource(Res.string.schneaggguess_total_points, row.standing?.totalPoints ?: 0)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Place, picture and name of a player in a result list; the own line stands out. */
@Composable
internal fun PlayerLine(
    place: Int,
    user: UserIdentity?,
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
        LiveAvatar(user = user, size = 36.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = user?.name.text(),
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
private fun OwnResultPreview() {
    SchneaggchatTheme { OwnResult(previewGuessResultState(isDuel = true)) }
}

@Preview
@Composable
private fun ResultListPreview() {
    SchneaggchatTheme { ResultList(rows = previewGuessResultState().resultRows, isDuel = false, modifier = Modifier.fillMaxSize()) }
}
