package org.lerchenflo.schneaggchatv3mp.games.presentation.jasscounter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JASS_STOECK_POINTS
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JASS_WEIS_PRESETS
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassConfig
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassGame
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassInputMode
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_auto_filled
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_delete_round
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_info
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_match
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_new_round
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_round_number
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_round_sum
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_save_round
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_stoeck
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_stoeck_points
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_trick_points
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_weis

/** Entry and edit sheet for one round: trick points, Match, Weis and Stöck per team. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JassRoundSheet(
    draft: JassRoundDraft,
    game: JassGame,
    onAction: (JassCounterAction) -> Unit,
) {
    val config = game.config
    val autoFill = draft.autoFill(config)
    val editIndex = draft.editIndex

    ModalBottomSheet(
        onDismissRequest = { onAction(JassCounterAction.OnRoundDismiss) },
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded), // no half-open state
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (editIndex == null) {
                    stringResource(Res.string.jasscounter_new_round)
                } else {
                    stringResource(Res.string.jasscounter_round_number, editIndex + 1)
                },
                style = MaterialTheme.typography.titleLarge,
            )

            draft.entries.forEachIndexed { index, entry ->
                TeamRoundCard(
                    team = index,
                    teamName = game.teams.getOrNull(index)?.name.orEmpty(),
                    entry = entry,
                    matchTeam = draft.matchTeam,
                    autoValue = autoFill?.takeIf { it.first == index }?.second,
                    config = config,
                    onAction = onAction,
                )
            }

            if (config.inputMode == JassInputMode.AUTO && draft.matchTeam == null) {
                RoundSumHint(draft = draft, autoValue = autoFill?.second, config = config)
            }

            NormalButton(
                text = stringResource(Res.string.jasscounter_save_round),
                onClick = { onAction(JassCounterAction.OnSaveRound) },
                disabled = draft.toRound(config) == null,
                modifier = Modifier.fillMaxWidth(),
            )
            if (editIndex != null) {
                NormalButton(
                    text = stringResource(Res.string.jasscounter_delete_round),
                    onClick = { onAction(JassCounterAction.OnDeleteRound) },
                    destructive = true,
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun TeamRoundCard(
    team: Int,
    teamName: String,
    entry: JassTeamDraft,
    matchTeam: Int?,
    autoValue: Int?,
    config: JassConfig,
    onAction: (JassCounterAction) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = teamName, style = MaterialTheme.typography.titleMedium)

            Row(verticalAlignment = Alignment.CenterVertically) {
                TrickPointsField(
                    entry = entry,
                    matchTeam = matchTeam,
                    isMatchTeam = matchTeam == team,
                    autoValue = autoValue,
                    config = config,
                    onValueChange = { onAction(JassCounterAction.OnTrickPointsChange(team, it)) },
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = entry.isMatch,
                    onClick = { onAction(JassCounterAction.OnMatchToggle(team)) },
                    label = { Text(stringResource(Res.string.jasscounter_match)) },
                    modifier = Modifier.padding(start = 8.dp),
                )
            }

            LabelWithInfo(
                label = stringResource(Res.string.jasscounter_weis),
                onInfoClick = { onAction(JassCounterAction.OnWeisInfoClick) },
            )
            OutlinedTextField(
                value = entry.weisText,
                onValueChange = { onAction(JassCounterAction.OnWeisChange(team, it)) },
                label = { Text(stringResource(Res.string.jasscounter_weis)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            // Each tap adds to the Weis, so two Dreiblatt are two taps on +20
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                JASS_WEIS_PRESETS.forEach { points ->
                    FilterChip(
                        selected = false,
                        onClick = { onAction(JassCounterAction.OnWeisPresetClick(team, points)) },
                        label = { Text("+$points") },
                    )
                }
            }

            LabelWithInfo(
                label = stringResource(Res.string.jasscounter_stoeck),
                onInfoClick = { onAction(JassCounterAction.OnStoeckInfoClick) },
            )
            FilterChip(
                selected = entry.hasStoeck,
                onClick = { onAction(JassCounterAction.OnStoeckToggle(team)) },
                label = { Text(stringResource(Res.string.jasscounter_stoeck_points, JASS_STOECK_POINTS)) },
            )
        }
    }
}

/**
 * Trick points of one team. With a Match it shows the fixed Match split; in auto mode the one open
 * team shows the calculated rest, and typing into it turns it into a normal field again.
 */
@Composable
private fun TrickPointsField(
    entry: JassTeamDraft,
    matchTeam: Int?,
    isMatchTeam: Boolean,
    autoValue: Int?,
    config: JassConfig,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val value = when {
        matchTeam != null -> if (isMatchTeam) config.matchPoints.toString() else "0"
        autoValue != null -> autoValue.toString()
        else -> entry.trickText
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = matchTeam == null,
        label = { Text(stringResource(Res.string.jasscounter_trick_points)) },
        supportingText = if (autoValue != null) {
            { Text(stringResource(Res.string.jasscounter_auto_filled), color = MaterialTheme.colorScheme.primary) }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

@Composable
private fun LabelWithInfo(label: String, onInfoClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
        IconButton(onClick = onInfoClick) {
            Icon(Icons.Outlined.Info, contentDescription = stringResource(Res.string.jasscounter_info, label))
        }
    }
}

/** Auto mode: how many of the round's points are handed out so far, so a typo stands out. */
@Composable
private fun RoundSumHint(draft: JassRoundDraft, autoValue: Int?, config: JassConfig) {
    val typed = draft.entries.sumOf { it.trickText.toIntOrNull() ?: 0 } + (autoValue ?: 0)
    Text(
        text = stringResource(Res.string.jasscounter_round_sum, typed, config.roundPoints),
        style = MaterialTheme.typography.bodyMedium,
        color = if (typed > config.roundPoints) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
