package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsLevelResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.formatGameTime
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_elements_deaths
import schneaggchatv3mp.composeapp.generated.resources.live_elements_not_finished
import schneaggchatv3mp.composeapp.generated.resources.live_elements_number
import schneaggchatv3mp.composeapp.generated.resources.live_elements_star_count
import schneaggchatv3mp.composeapp.generated.resources.live_elements_team_detail

private val RESULT_STAR_SIZE = 20.dp

/** A team wins or loses together, so everybody in it has the same place. Without a winner the temple is first. */
@Composable
internal fun ElementsEndView(state: ElementsState, end: ElementsEnd, onAction: (ElementsAction) -> Unit) {
    LiveMatchEnd(
        gameId = LiveGameId.ELEMENTS_LIVE,
        lines = end.teams.sortedByDescending { team -> team.userIds.any { it in end.winnerIds } }.flatMap { team ->
            team.userIds.map { userId ->
                val user = state.users[userId]
                LiveEndLine(
                    place = if (userId in end.winnerIds) 1 else 2,
                    user = user,
                    name = user?.name.text(),
                    isOwn = userId == state.ownUserId,
                    score = pluralStringResource(Res.plurals.live_elements_star_count, team.stars, team.stars),
                    detail = stringResource(Res.string.live_elements_team_detail, team.levels),
                )
            }
        },
        winnerNames = end.winnerIds.map { state.users[it]?.name.text() },
        isOwnWin = state.ownUserId in end.winnerIds,
        noWinnerText = Res.string.live_elements_not_finished,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(ElementsAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(ElementsAction.OnBackToLobbyClick) },
        extra = { LevelResults(end.levels) },
    )
}

/** The stars, the time and the deaths of every level. */
@Composable
private fun LevelResults(levels: List<ElementsLevelResult>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
        levels.forEach { level ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.live_elements_number, level.number),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                LevelStars(stars = level.stars, size = RESULT_STAR_SIZE)
                Text(text = formatGameTime(level.millis), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    text = pluralStringResource(Res.plurals.live_elements_deaths, level.deaths, level.deaths),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
