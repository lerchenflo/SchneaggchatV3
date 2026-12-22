package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggguess

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GUESS_DUEL_HEALTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessStanding
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_guess_count
import schneaggchatv3mp.composeapp.generated.resources.live_guess_health
import schneaggchatv3mp.composeapp.generated.resources.live_guess_place_points
import schneaggchatv3mp.composeapp.generated.resources.live_guess_time_left
import schneaggchatv3mp.composeapp.generated.resources.live_seconds
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_total_points

private const val LOW_TIME_SECONDS = 10
private const val LOW_HEALTH_FRACTION = 0.3f
private const val HEALTH_ANIMATION_MILLIS = 900

/** Over the photo: time left, how many have guessed, and the own place or health. */
@Composable
internal fun GuessLiveStatusBar(
    state: GuessLiveState,
    round: GuessRound,
    serverNow: () -> Long,
    modifier: Modifier = Modifier,
) {
    val seconds by rememberSecondsUntil(round.endsAt, serverNow)
    val isTimeLow = seconds <= LOW_TIME_SECONDS
    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusValue(
                    icon = Icons.Default.Timer,
                    description = stringResource(Res.string.live_guess_time_left),
                    text = stringResource(Res.string.live_seconds, seconds.toString()),
                    isWarning = isTimeLow,
                )
                StatusValue(
                    icon = Icons.Default.HowToReg,
                    description = stringResource(Res.string.live_guess_count, round.guessedUserIds.size, state.guesserCount),
                    text = "${round.guessedUserIds.size}/${state.guesserCount}",
                )
                val standing = state.ownStanding?.takeIf { state.isPlaying && !state.isDuel }
                if (standing != null) {
                    Text(
                        text = stringResource(Res.string.live_guess_place_points, standing.place, standing.totalPoints),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                    )
                }
            }
            val health = state.ownStanding?.health
            when {
                !state.isPlaying -> WatchedStandings(state)
                state.isDuel && health != null -> HealthBar(health = health)
            }
        }
    }
}

@Composable
private fun StatusValue(icon: ImageVector, description: String, text: String, isWarning: Boolean = false) {
    val color = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = description, tint = color, modifier = Modifier.size(20.dp))
        Text(text = text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}

/** For who only watches: everyone still in the match with their points or health, the best first. */
@Composable
internal fun WatchedStandings(state: GuessLiveState, modifier: Modifier = Modifier) {
    val standings = state.match?.standings.orEmpty().filterNot { it.eliminated }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier) {
        items(standings, key = { it.userId }) { standing ->
            val user = state.users[standing.userId]
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.animateItem(),
            ) {
                LiveAvatar(user = user, size = 32.dp)
                Column {
                    Text(text = user?.name.text(), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    Text(text = standing.score(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Health in a duel, else the points. */
@Composable
internal fun GuessStanding.score(): String =
    health?.let { stringResource(Res.string.live_guess_health, it) }
        ?: stringResource(Res.string.schneaggguess_total_points, totalPoints)

/** Runs down to the new value after a round; red once little is left. */
@Composable
internal fun HealthBar(health: Int, modifier: Modifier = Modifier) {
    val fraction by animateFloatAsState(health.toFloat() / GUESS_DUEL_HEALTH, tween(HEALTH_ANIMATION_MILLIS))
    val isLow = health < GUESS_DUEL_HEALTH * LOW_HEALTH_FRACTION
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        LinearProgressIndicator(
            progress = { fraction },
            color = if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            drawStopIndicator = {},
            modifier = Modifier.weight(1f).height(10.dp),
        )
        Text(text = stringResource(Res.string.live_guess_health, health), style = MaterialTheme.typography.labelLarge)
    }
}

@Preview
@Composable
private fun HealthBarPreview() {
    SchneaggchatTheme {
        Column {
            HealthBar(health = 4200)
            HealthBar(health = 900)
        }
    }
}

@Preview
@Composable
private fun WatchedStandingsPreview() {
    SchneaggchatTheme { WatchedStandings(state = previewGuessEndState()) }
}
