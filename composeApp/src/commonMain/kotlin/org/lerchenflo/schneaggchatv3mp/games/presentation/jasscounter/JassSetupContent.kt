package org.lerchenflo.schneaggchatv3mp.games.presentation.jasscounter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JASS_MATCH_POINTS_PER_DECK
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JASS_MIN_DECKS
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JASS_MIN_TEAMS
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JASS_ROUND_POINTS_PER_DECK
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JASS_TARGET_PRESETS
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassInputMode
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameOptionSwitchRow
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_add_team
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_auto_description
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_auto_title
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_decks_description
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_decks_title
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_fewer_decks
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_more_decks
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_pick_players
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_remove_team
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_start
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_target_custom
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_target_title
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_team_name
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_team_needs_players
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_team_number
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_teams_hint

@Composable
fun ColumnScope.JassSetupContent(
    state: JassCounterState,
    onAction: (JassCounterAction) -> Unit,
) {
    val setup = state.setup

    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(Res.string.jasscounter_teams_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        setup.teams.forEachIndexed { index, team ->
            TeamSetupCard(
                number = index + 1,
                team = team,
                canRemove = setup.teams.size > JASS_MIN_TEAMS,
                onAction = onAction,
            )
        }

        NormalButton(
            text = stringResource(Res.string.jasscounter_add_team),
            onClick = { onAction(JassCounterAction.OnAddTeam) },
            primary = false,
            leadingIcon = {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
            },
            modifier = Modifier.fillMaxWidth(),
        )

        DecksCard(decks = setup.decks, onAction = onAction)

        TargetCard(target = setup.target, onAction = onAction)

        Card(modifier = Modifier.fillMaxWidth()) {
            GameOptionSwitchRow(
                icon = Icons.Default.AutoFixHigh,
                title = stringResource(Res.string.jasscounter_auto_title),
                description = stringResource(Res.string.jasscounter_auto_description),
                checked = setup.inputMode == JassInputMode.AUTO,
                onCheckedChange = { auto ->
                    onAction(JassCounterAction.OnInputModeChange(if (auto) JassInputMode.AUTO else JassInputMode.FREE))
                },
            )
        }
    }

    Spacer(Modifier.height(12.dp))
    if (!setup.canStart) {
        Text(
            text = stringResource(Res.string.jasscounter_team_needs_players),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        )
    }
    NormalButton(
        text = stringResource(Res.string.jasscounter_start),
        onClick = { onAction(JassCounterAction.OnStartGame) },
        disabled = !setup.canStart,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun TeamSetupCard(
    number: Int,
    team: JassTeamSetup,
    canRemove: Boolean,
    onAction: (JassCounterAction) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.jasscounter_team_number, number),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (canRemove) {
                    IconButton(onClick = { onAction(JassCounterAction.OnRemoveTeam(team.id)) }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.jasscounter_remove_team))
                    }
                }
            }
            OutlinedTextField(
                value = team.name,
                onValueChange = { onAction(JassCounterAction.OnTeamNameChange(team.id, it)) },
                label = { Text(stringResource(Res.string.jasscounter_team_name)) },
                // Without a typed name the team is called after its players
                placeholder = { Text(team.displayName) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (team.players.isNotEmpty()) {
                Text(
                    text = team.players.joinToString(", ") { it.name },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            NormalButton(
                text = stringResource(Res.string.jasscounter_pick_players),
                onClick = { onAction(JassCounterAction.OnPickPlayers(team.id)) },
                primary = false,
                leadingIcon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DecksCard(decks: Int, onAction: (JassCounterAction) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.jasscounter_decks_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(
                        Res.string.jasscounter_decks_description,
                        JASS_ROUND_POINTS_PER_DECK * decks,
                        JASS_MATCH_POINTS_PER_DECK * decks,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = { onAction(JassCounterAction.OnDecksChange(decks - 1)) },
                enabled = decks > JASS_MIN_DECKS,
            ) {
                Icon(Icons.Default.Remove, contentDescription = stringResource(Res.string.jasscounter_fewer_decks))
            }
            Text(text = decks.toString(), style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = { onAction(JassCounterAction.OnDecksChange(decks + 1)) }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(Res.string.jasscounter_more_decks))
            }
        }
    }
}

@Composable
private fun TargetCard(target: Int, onAction: (JassCounterAction) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.jasscounter_target_title), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                JASS_TARGET_PRESETS.forEach { preset ->
                    FilterChip(
                        selected = preset == target,
                        onClick = { onAction(JassCounterAction.OnTargetChange(preset)) },
                        label = { Text(preset.toString()) },
                    )
                }
            }
            // A preset shows as its chip; the field only holds a target of its own
            OutlinedTextField(
                value = if (target in JASS_TARGET_PRESETS || target == 0) "" else target.toString(),
                onValueChange = { text -> onAction(JassCounterAction.OnTargetChange(text.toPointsText().toIntOrNull() ?: 0)) },
                label = { Text(stringResource(Res.string.jasscounter_target_custom)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
