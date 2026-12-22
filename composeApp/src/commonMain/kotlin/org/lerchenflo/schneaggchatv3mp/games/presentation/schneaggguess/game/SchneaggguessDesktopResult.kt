package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SCHNEAGGGUESS_MAX_ROUND_POINTS
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPlayedRound
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.isPerfectRound
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.ProminentButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ConfettiBurst
import org.lerchenflo.schneaggchatv3mp.utilities.geo.formatDistance
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_distance_away
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_perfect
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_round
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_total_points
import kotlin.math.roundToInt

/** Below this width the parts of the result bar are stacked instead of side by side. */
private val WIDE_RESULT_BAR_MIN_WIDTH = 720.dp
private const val POINTS_ANIMATION_MILLIS = 800

/** Region, round and points of the running game, over the photo and the result map (plan decision 84). */
@Composable
fun DesktopStatusBox(
    regionName: String,
    round: Int,
    roundCount: Int,
    totalPoints: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            StatusCell(text = regionName)
            VerticalDivider(modifier = Modifier.fillMaxHeight())
            StatusCell(text = stringResource(Res.string.schneaggguess_round, round, roundCount))
            VerticalDivider(modifier = Modifier.fillMaxHeight())
            StatusCell(text = stringResource(Res.string.schneaggguess_total_points, totalPoints))
        }
    }
}

@Composable
private fun StatusCell(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

/**
 * The result of one round on desktop, modeled after GeoGuessr (plan decision 84): the map with the
 * guess and the photo spot, and a bar below it with the distance, the points and the next step.
 */
@Composable
fun DesktopRoundResult(
    playedRound: SchneaggguessPlayedRound,
    nextStepText: String,
    onNextClick: () -> Unit,
    map: @Composable (Modifier) -> Unit,
) {
    val isPerfect = isPerfectRound(playedRound.guess.points)
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            map(Modifier.fillMaxWidth().weight(1f))
            ResultBar(
                distance = { modifier -> DistanceText(playedRound, isPerfect, modifier) },
                points = { modifier -> PointsBar(playedRound.guess.points, modifier) },
                nextButton = { modifier -> ProminentButton(nextStepText, onNextClick, modifier) },
            )
        }
        if (isPerfect) ConfettiBurst(key = playedRound.guess.round)
    }
}

@Composable
private fun ResultBar(
    distance: @Composable (Modifier) -> Unit,
    points: @Composable (Modifier) -> Unit,
    nextButton: @Composable (Modifier) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        BoxWithConstraints(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
            if (maxWidth >= WIDE_RESULT_BAR_MIN_WIDTH) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                ) {
                    distance(Modifier.weight(1f))
                    points(Modifier.weight(1f))
                    nextButton(Modifier.weight(1f))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    distance(Modifier.fillMaxWidth())
                    points(Modifier.fillMaxWidth())
                    nextButton(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
internal fun DistanceText(playedRound: SchneaggguessPlayedRound, isPerfect: Boolean, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        if (isPerfect) {
            Text(
                text = stringResource(Res.string.schneaggguess_perfect),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = stringResource(Res.string.schneaggguess_distance_away, formatDistance(playedRound.distanceMeters)),
            style = MaterialTheme.typography.headlineSmall,
        )
    }
}

/** The round's points, counting up together with the bar that is full at the most points possible. */
@Composable
internal fun PointsBar(points: Int, modifier: Modifier = Modifier) {
    val progress = remember(points) { Animatable(0f) }
    LaunchedEffect(points) {
        progress.animateTo(points.toFloat() / SCHNEAGGGUESS_MAX_ROUND_POINTS, tween(POINTS_ANIMATION_MILLIS))
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        Text(
            text = stringResource(
                Res.string.schneaggguess_total_points,
                (progress.value * SCHNEAGGGUESS_MAX_ROUND_POINTS).roundToInt(),
            ),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        LinearProgressIndicator(
            progress = { progress.value },
            drawStopIndicator = {},
            modifier = Modifier.fillMaxWidth().height(12.dp),
        )
    }
}
