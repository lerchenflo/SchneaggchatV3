package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCall
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassTable
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_jass_choose_trump
import schneaggchatv3mp.composeapp.generated.resources.live_jass_partner_pushed
import schneaggchatv3mp.composeapp.generated.resources.live_jass_push

/** The four suits side by side, below them the ways to play without trump. */
private const val CALLS_PER_ROW = 4
private val CALL_WIDTH = 52.dp
private val CALL_SPACING = 6.dp
private val PANEL_PADDING = 12.dp

/** As wide as a row of calls: a long title wraps, so the players on both sides stay in sight. */
private val PANEL_WIDTH = CALL_WIDTH * CALLS_PER_ROW + CALL_SPACING * (CALLS_PER_ROW - 1) + PANEL_PADDING * 2

/** What to play in this round, or left to the partner. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun JassCallPanel(table: JassTable, onAction: (JassLiveAction) -> Unit, modifier: Modifier = Modifier) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp, modifier = modifier.width(PANEL_WIDTH)) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            // With all ways to play it is higher than the table of a small phone
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(PANEL_PADDING),
        ) {
            Text(
                text = stringResource(if (table.isPushed) Res.string.live_jass_partner_pushed else Res.string.live_jass_choose_trump),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CALL_SPACING),
                verticalArrangement = Arrangement.spacedBy(CALL_SPACING),
                maxItemsInEachRow = CALLS_PER_ROW,
            ) {
                table.possibleCalls.forEach { call -> CallButton(call = call, onClick = { onAction(JassLiveAction.OnCallClick(call)) }, modifier = Modifier.fillMaxRowHeight()) }
            }
            if (table.canPush) {
                NormalButton(text = stringResource(Res.string.live_jass_push), onClick = { onAction(JassLiveAction.OnPushClick) }, primary = false)
            }
        }
    }
}

@Composable
private fun CallButton(call: JassCall, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.width(CALL_WIDTH),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            JassCallSign(call = call, size = 36.dp)
            val title = stringResource(call.title)
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                // Only the end tells one Slalom from the other. A single word gets smaller instead of breaking
                maxLines = if (' ' in title) 2 else 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = MaterialTheme.typography.labelMedium.fontSize),
            )
        }
    }
}

@Preview
@Composable
private fun JassCallPanelPreview() {
    SchneaggchatTheme { previewJassState(phase = JassPhase.CALLING).table?.let { JassCallPanel(table = it, onAction = {}) } }
}
