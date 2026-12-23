package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassScoreReason
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassTable
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.BadgeColor
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_match
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_stoeck
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_weis
import schneaggchatv3mp.composeapp.generated.resources.live_jass_laid_away_score
import schneaggchatv3mp.composeapp.generated.resources.live_jass_sum
import schneaggchatv3mp.composeapp.generated.resources.live_jass_target
import schneaggchatv3mp.composeapp.generated.resources.live_jass_they
import schneaggchatv3mp.composeapp.generated.resources.live_jass_tricks
import schneaggchatv3mp.composeapp.generated.resources.live_jass_we
import schneaggchatv3mp.composeapp.generated.resources.live_jass_weis_lost
import schneaggchatv3mp.composeapp.generated.resources.live_round

private const val GAIN_APPEARS_MILLIS = 200
private const val GAIN_SHOWN_MILLIS = 1_500L
private const val GAIN_FADES_MILLIS = 600

/** Points of both teams on the way to the target, the own team first, and what is played. */
@Composable
internal fun JassScoreBar(state: JassLiveState, table: JassTable, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        TeamScore(state = state, table = table, team = state.nearTeam, modifier = Modifier.weight(1f))
        // Side by side, so the table below doesn't move when the trump is chosen
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.widthIn(min = 40.dp),
        ) {
            table.call?.let { JassCallSign(call = it, size = 32.dp) }
            if (table.multiplier > 1) {
                Text(
                    text = "×${table.multiplier}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        TeamScore(state = state, table = table, team = 1 - state.nearTeam, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun TeamScore(state: JassLiveState, table: JassTable, team: Int, modifier: Modifier = Modifier) {
    val points = table.totals.getOrElse(team) { 0 }
    val goal = table.goals.getOrElse(team) { 1 }
    // The gain lies on top, so nothing moves when it comes
    Box(modifier = modifier) {
        Column {
            Text(
                text = teamName(state, table, team),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = points.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.alignByBaseline(),
                )
                Text(
                    text = stringResource(Res.string.live_jass_target, goal),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            LinearProgressIndicator(
                progress = { points.toFloat() / goal },
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                drawStopIndicator = {},
                modifier = Modifier.fillMaxWidth().height(6.dp),
            )
        }
        GainedPoints(points = points, modifier = Modifier.align(Alignment.TopEnd))
    }
}

/** "+23" for a moment when [points] grow. */
@Composable
private fun GainedPoints(points: Int, modifier: Modifier = Modifier) {
    var lastPoints by remember { mutableIntStateOf(points) }
    var gain by remember { mutableIntStateOf(0) }
    val visibility = remember { Animatable(0f) }
    LaunchedEffect(points) {
        // Less than before is a new match or a lost Weis
        gain = (points - lastPoints).coerceAtLeast(0)
        lastPoints = points
        if (gain == 0) {
            visibility.snapTo(0f)
            return@LaunchedEffect
        }
        visibility.animateTo(1f, tween(GAIN_APPEARS_MILLIS))
        delay(GAIN_SHOWN_MILLIS)
        visibility.animateTo(0f, tween(GAIN_FADES_MILLIS))
    }
    if (gain > 0) GainBadge(gain = gain, modifier = modifier.graphicsLayer { alpha = visibility.value })
}

@Composable
private fun GainBadge(gain: Int, modifier: Modifier = Modifier) {
    Surface(color = BadgeColor.GREEN.container, contentColor = BadgeColor.GREEN.content, shape = MaterialTheme.shapes.small, modifier = modifier) {
        Text(
            text = "+$gain",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun teamName(state: JassLiveState, table: JassTable, team: Int): String {
    // The solo player of Steigern
    table.membersOf(team).singleOrNull()?.let { return it.name(state) }
    if (state.ownSeat != null) return stringResource(if (team == state.nearTeam) Res.string.live_jass_we else Res.string.live_jass_they)
    return table.membersOf(team).map { it.name(state) }.joinToString()
}

/** What each team scored in the finished round, line by line. */
@Composable
internal fun JassRoundResult(state: JassLiveState, table: JassTable, modifier: Modifier = Modifier) {
    val teams = listOf(state.nearTeam, 1 - state.nearTeam)
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.width(280.dp).padding(16.dp)) {
            ResultLine(
                title = stringResource(Res.string.live_round, table.round),
                values = teams.map { teamName(state, table, it) },
                isStrong = true,
            )
            HorizontalDivider()
            JassScoreReason.entries.forEach { reason ->
                val points = teams.map { table.roundPoints(it, reason) }
                if (points.any { it != 0 }) ResultLine(title = stringResource(reason.title), values = points.map { it.toString() })
            }
            HorizontalDivider()
            ResultLine(
                title = stringResource(Res.string.live_jass_sum),
                values = teams.map { table.roundPoints(it).toString() },
                isStrong = true,
            )
        }
    }
}

@Composable
private fun ResultLine(title: String, values: List<String>, isStrong: Boolean = false) {
    val weight = FontWeight.Bold.takeIf { isStrong }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = title, fontWeight = weight, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1.2f))
        values.forEach {
            Text(
                text = it,
                fontWeight = weight,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private val JassScoreReason.title: StringResource
    get() = when (this) {
        JassScoreReason.TRICK -> Res.string.live_jass_tricks
        JassScoreReason.STOECK -> Res.string.jasscounter_stoeck
        JassScoreReason.WEIS -> Res.string.jasscounter_weis
        JassScoreReason.MATSCH -> Res.string.jasscounter_match
        JassScoreReason.WEIS_LOST -> Res.string.live_jass_weis_lost
        JassScoreReason.LAID_AWAY -> Res.string.live_jass_laid_away_score
    }

@Preview
@Composable
private fun JassScorePreview() {
    val state = previewJassState(phase = JassPhase.ROUND_DONE)
    SchneaggchatTheme {
        Column {
            state.table?.let {
                JassScoreBar(state = state, table = it)
                JassRoundResult(state = state, table = it)
            }
        }
    }
}

@Preview
@Composable
private fun GainBadgePreview() {
    SchneaggchatTheme { GainBadge(gain = 23) }
}
