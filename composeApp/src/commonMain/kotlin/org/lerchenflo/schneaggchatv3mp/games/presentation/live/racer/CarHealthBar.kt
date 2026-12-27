package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.HudColors
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_racer_health
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** Below this the next hard hit can be the last. */
internal const val LOW_HEALTH = 0.3f

private const val SINKS_MILLIS = 250

/** What a hit took is seen for a moment before it goes. */
private const val LOST_STAYS_MILLIS = 500
private const val LOST_SINKS_MILLIS = 450

/** Below this it is no longer green. */
private const val MIDDLE_HEALTH = 0.6f

/** A scratch takes less, nothing shakes for it. */
private const val LEAST_HARD_HIT = 0.03f
private const val SHAKE_MILLIS = 420
private const val SHAKES = 4
private val SHAKE_WIDTH = 7.dp

/** [health]: what the car can still take, from 0 to 1. It shakes and flashes with every hard hit. */
@Composable
internal fun CarHealthBar(health: Float, modifier: Modifier = Modifier) {
    val left by animateFloatAsState(health, tween(SINKS_MILLIS))
    val leftBefore by animateFloatAsState(health, tween(LOST_SINKS_MILLIS, delayMillis = LOST_STAYS_MILLIS))
    val color by animateColorAsState(
        when {
            health < LOW_HEALTH -> HudColors.life
            health < MIDDLE_HEALTH -> HudColors.healthMiddle
            else -> HudColors.healthGood
        },
    )
    val hitShare = rememberHitShare(health)
    val empty = MaterialTheme.colorScheme.surfaceContainerHighest
    val lost = MaterialTheme.colorScheme.onSurface
    val description = stringResource(Res.string.live_racer_health, (health * 100).roundToInt())
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clearAndSetSemantics { contentDescription = description }
            .graphicsLayer { translationX = SHAKE_WIDTH.toPx() * hitShare.value * sin(hitShare.value * SHAKES * 2 * PI.toFloat()) },
    ) {
        Icon(imageVector = Icons.Default.Favorite, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Canvas(modifier = Modifier.weight(1f).fillMaxHeight().padding(vertical = 2.dp)) {
            drawShare(1f, empty)
            drawShare(leftBefore, lost)
            drawShare(left, lerp(color, lost, hitShare.value))
        }
    }
}

/** 1 at a hard hit, then down to 0. */
@Composable
private fun rememberHitShare(health: Float): Animatable<Float, *> {
    val hitShare = remember { Animatable(0f) }
    var healthBefore by remember { mutableFloatStateOf(health) }
    LaunchedEffect(health) {
        val isHardHit = healthBefore - health > LEAST_HARD_HIT
        healthBefore = health
        if (isHardHit) hitShare.snapTo(1f)
        hitShare.animateTo(0f, tween(SHAKE_MILLIS, easing = LinearEasing))
    }
    return hitShare
}

private fun DrawScope.drawShare(share: Float, color: Color) {
    if (share > 0f) drawRoundRect(color, size = Size(size.width * share, size.height), cornerRadius = CornerRadius(size.height / 2))
}

@Preview
@Composable
private fun CarHealthBarPreview() {
    SchneaggchatTheme { CarHealthBar(health = 0.65f, modifier = Modifier.size(132.dp, 26.dp)) }
}
