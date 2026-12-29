package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarValues
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.KMH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.carOf
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_racer_acceleration
import schneaggchatv3mp.composeapp.generated.resources.live_racer_speed
import schneaggchatv3mp.composeapp.generated.resources.live_racer_steering
import schneaggchatv3mp.composeapp.generated.resources.live_racer_toughness

// A bar from its very beginning would look nearly the same for every car, so each starts below the weakest one
private val SpeedRange = 136 * KMH..221 * KMH
private val AccelerationRange = 0.6..1.4
private val SteeringRange = 0.7..1.15
private val HealthRange = 40.0..140.0

/** How the car compares to the others. [summary]: what it is good at. */
@Composable
internal fun CarStrengths(values: CarValues, summary: String, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier) {
        Text(text = summary, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StrengthBar(stringResource(Res.string.live_racer_speed), SpeedRange.shareOf(values.topSpeed), Modifier.weight(1f))
            StrengthBar(stringResource(Res.string.live_racer_acceleration), AccelerationRange.shareOf(values.gas), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StrengthBar(stringResource(Res.string.live_racer_steering), SteeringRange.shareOf(values.steering), Modifier.weight(1f))
            StrengthBar(stringResource(Res.string.live_racer_toughness), HealthRange.shareOf(values.health.toDouble()), Modifier.weight(1f))
        }
    }
}

private fun ClosedFloatingPointRange<Double>.shareOf(value: Double): Float = ((value - start) / (endInclusive - start)).toFloat().coerceIn(0f, 1f)

@Composable
private fun StrengthBar(label: String, share: Float, modifier: Modifier = Modifier) {
    val shown by animateFloatAsState(share)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = modifier) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(modifier = Modifier.fillMaxWidth().height(6.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)) {
            Box(modifier = Modifier.fillMaxWidth(shown).fillMaxHeight().background(MaterialTheme.colorScheme.primary, CircleShape))
        }
    }
}

@Preview
@Composable
private fun CarStrengthsPreview() {
    SchneaggchatTheme { CarStrengths(values = carOf(model = 0), summary = "The fastest, but it breaks first") }
}
