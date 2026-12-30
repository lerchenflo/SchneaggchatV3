package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.WHEELIE_BALANCE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.WHEELIE_FLIPS
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.KMH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSurface
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_racer_kmh
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** In degrees, clockwise from the right. The dial is open below. */
private const val DIAL_FROM = 150f
private const val DIAL_SWEEP = 240f
private const val DIAL_KMH = 280
private const val KMH_PER_TICK = 20
private const val TICKS_PER_LONG_ONE = 3

/** The dial with a needle, around it how full the boost is. [topKmh]: beyond it only the boost gets, [boostFill]: from 0 to 1. */
@Composable
internal fun SpeedDial(kmh: Int, topKmh: Int, needleKmh: State<Float>, boostFill: Float, isBoosting: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    HudSurface(shape = CircleShape, modifier = modifier.size(size)) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.05f)) {
                drawRing(share = 1f, colors.surfaceContainerHighest)
                drawRing(share = if (isBoosting) 1f else boostFill, if (isBoosting || boostFill >= 1f) colors.primary else colors.tertiary)
                drawTicks(topKmh, color = colors.onSurface, fastColor = colors.error)
                drawNeedle(needleKmh.value, color = colors.error, hub = colors.onSurface)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((-4).dp), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = size * 0.07f)) {
                Text(text = kmh.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Text(text = stringResource(Res.string.live_racer_kmh), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

private fun DrawScope.drawRing(share: Float, color: Color) {
    val thickness = size.minDimension * 0.06f
    val inset = Offset(thickness / 2, thickness / 2)
    drawArc(
        color = color,
        startAngle = DIAL_FROM,
        sweepAngle = DIAL_SWEEP * share.coerceIn(0f, 1f),
        useCenter = false,
        topLeft = inset,
        size = Size(size.width - thickness, size.height - thickness),
        style = Stroke(thickness, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawTicks(topKmh: Int, color: Color, fastColor: Color) {
    val radius = size.minDimension / 2
    for (kmh in 0..DIAL_KMH step KMH_PER_TICK) {
        val isLong = kmh / KMH_PER_TICK % TICKS_PER_LONG_ONE == 0
        val direction = directionOf(kmh.toFloat())
        drawLine(
            color = if (kmh > topKmh) fastColor else color,
            start = center + direction * (radius * if (isLong) 0.72f else 0.78f),
            end = center + direction * (radius * 0.86f),
            strokeWidth = radius * if (isLong) 0.045f else 0.025f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawNeedle(kmh: Float, color: Color, hub: Color) {
    val radius = size.minDimension / 2
    val direction = directionOf(kmh)
    drawLine(color, start = center - direction * (radius * 0.12f), end = center + direction * (radius * 0.7f), strokeWidth = radius * 0.06f, cap = StrokeCap.Round)
    drawCircle(hub, radius * 0.09f)
}

private fun directionOf(kmh: Float): Offset {
    val angle = (DIAL_FROM + DIAL_SWEEP * (kmh / DIAL_KMH).coerceIn(0f, 1f)) * PI.toFloat() / 180
    return Offset(cos(angle), sin(angle))
}

/** New with every picture, so it may only be read while drawing. */
@Composable
internal fun rememberNeedle(race: RacerRace, followedId: String?): State<Float> {
    val kmh = remember(race) { mutableFloatStateOf(0f) }
    LaunchedEffect(race, followedId) {
        while (true) withFrameNanos {
            val drive = followedId?.let(race::find)
            kmh.floatValue = if (drive == null || drive.outAt != null) 0f else (abs(drive.state.pace).coerceAtMost(drive.values.boostSpeed) / KMH).toFloat()
        }
    }
    return kmh
}

@Preview
@Composable
private fun SpeedDialPreview() {
    SchneaggchatTheme { SpeedDial(kmh = 187, topKmh = 230, needleKmh = remember { mutableFloatStateOf(187f) }, boostFill = 0.6f, isBoosting = false, size = 128.dp) }
}

private val BALANCE_WIDTH = 120.dp
private val BALANCE_HEIGHT = 18.dp

/** In radians to both sides of the balance point: here the front wheel hardly moves by itself. */
private const val BALANCED_WITHIN = 0.12f

/**
 * How far the front wheel of a motorcycle is up, [angle] in radians: the marker goes from the left, front wheel on the road, to the right, where the rider falls off. In the
 * middle part it balances, in the red one only the brake helps.
 * Keywords: wheelie, balance, point, marker, bar, flip, brake
 */
@Composable
internal fun WheelieBalance(angle: Float, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Canvas(modifier = modifier.size(BALANCE_WIDTH, BALANCE_HEIGHT).clip(CircleShape).background(colors.surface.copy(alpha = 0.8f))) {
        fun at(radians: Float) = (radians / WHEELIE_FLIPS.toFloat()).coerceIn(0f, 1f) * size.width
        val balance = WHEELIE_BALANCE.toFloat()
        val from = at(balance - BALANCED_WITHIN)
        val to = at(balance + BALANCED_WITHIN)
        drawRect(colors.primary, topLeft = Offset(from, 0f), size = Size(to - from, size.height))
        drawRect(colors.error, topLeft = Offset(to, 0f), size = Size(size.width - to, size.height))
        val marker = 5.dp.toPx()
        drawRect(colors.onSurface, topLeft = Offset((at(angle) - marker / 2).coerceIn(0f, size.width - marker), 0f), size = Size(marker, size.height))
    }
}

@Preview
@Composable
private fun WheelieBalancePreview() {
    SchneaggchatTheme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { listOf(0.3f, 0.85f, 1.2f).forEach { WheelieBalance(angle = it) } }
    }
}
