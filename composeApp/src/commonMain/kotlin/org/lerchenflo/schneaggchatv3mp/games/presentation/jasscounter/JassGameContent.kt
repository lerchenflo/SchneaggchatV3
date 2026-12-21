package org.lerchenflo.schneaggchatv3mp.games.presentation.jasscounter

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoreUploadDoneText
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_add_round
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_no_rounds
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_play_again
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_points_missing
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_round_number
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_rounds_title
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_target_info
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_winner

/** The running game: scoreboard, round history and the button for the next round. */
@Composable
fun ColumnScope.JassGameContent(
    state: JassCounterState,
    onAction: (JassCounterAction) -> Unit,
) {
    val teams = state.teamsUi
    val winnerName = state.winnerName

    LazyColumn(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (winnerName != null) {
            item(key = "winner") {
                WinnerCard(winnerName = winnerName, state = state)
            }
        }
        state.game?.let { game ->
            item(key = "target") {
                Text(
                    text = stringResource(Res.string.jasscounter_target_info, game.config.target),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        items(count = teams.size, key = { "team_$it" }) { index ->
            TeamScoreCard(team = teams[index])
        }

        item(key = "rounds_header") {
            Text(
                text = stringResource(Res.string.jasscounter_rounds_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (state.roundsUi.isEmpty()) {
            item(key = "no_rounds") {
                Text(
                    text = stringResource(Res.string.jasscounter_no_rounds),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            item(key = "rounds_team_names") {
                RoundRow(label = "", values = teams.map { it.name }, isHeader = true, onClick = null)
            }
            items(state.roundsUi, key = { "round_${it.number}" }) { round ->
                RoundRow(
                    label = stringResource(Res.string.jasscounter_round_number, round.number),
                    values = round.teamPoints.map { it.toString() },
                    isHeader = false,
                    onClick = if (state.roundsLocked) null else {
                        { onAction(JassCounterAction.OnRoundClick(round.number - 1)) }
                    },
                )
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    if (winnerName == null) {
        NormalButton(
            text = stringResource(Res.string.jasscounter_add_round),
            onClick = { onAction(JassCounterAction.OnAddRoundClick) },
            modifier = Modifier.fillMaxWidth(),
        )
    } else {
        NormalButton(
            text = stringResource(Res.string.jasscounter_play_again),
            onClick = { onAction(JassCounterAction.OnPlayAgain) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun WinnerCard(winnerName: String, state: JassCounterState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(Res.string.jasscounter_winner, winnerName),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            HighscoreUploadDoneText(state = state.highscoreUpload, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun TeamScoreCard(team: JassTeamUi) {
    val highlighted = team.isWinner || team.isLeading
    val containerColor =
        if (highlighted) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColorFor(containerColor),
        ),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = team.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (team.playerNames != team.name) {
                    Text(
                        text = team.playerNames,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = team.total.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (team.missing > 0) {
                    Text(
                        text = stringResource(Res.string.jasscounter_points_missing, team.missing),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

/** One history line; every team gets an equal column, so the numbers line up under the names. */
@Composable
private fun RoundRow(
    label: String,
    values: List<String>,
    isHeader: Boolean,
    onClick: (() -> Unit)?,
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            values.forEach { value ->
                Text(
                    text = value,
                    style = if (isHeader) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        HorizontalDivider()
    }
}
