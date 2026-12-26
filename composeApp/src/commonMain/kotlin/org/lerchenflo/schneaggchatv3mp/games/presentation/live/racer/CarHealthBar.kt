package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSurface
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_racer_health
import kotlin.math.roundToInt

/** Below this the next hard hit can be the last. */
internal const val LOW_HEALTH = 0.3f

private const val SINKS_MILLIS = 250

/** What a hit took is seen for a moment before it goes. */
private const val LOST_STAYS_MILLIS = 500
private const val LOST_SINKS_MILLIS = 450

/** [health]: what the car can still take, from 0 to 1. */
@Composable
internal fun CarHealthBar(health: Float, modifier: Modifier = Modifier) {
    val left by animateFloatAsState(health, tween(SINKS_MILLIS))
    val leftBefore by animateFloatAsState(health, tween(LOST_SINKS_MILLIS, delayMillis = LOST_STAYS_MILLIS))
    val color by animateColorAsState(if (health < LOW_HEALTH) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
    val empty = MaterialTheme.colorScheme.surfaceContainerHighest
    val lost = MaterialTheme.colorScheme.onSurface
    val description = stringResource(Res.string.live_racer_health, (health * 100).roundToInt())
    HudSurface(shape = CircleShape, modifier = modifier.clearAndSetSemantics { contentDescription = description }) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            Icon(imageVector = Icons.Default.Favorite, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Canvas(modifier = Modifier.weight(1f).fillMaxHeight().padding(vertical = 7.dp)) {
                drawShare(1f, empty)
                drawShare(leftBefore, lost)
                drawShare(left, color)
            }
        }
    }
}

private fun DrawScope.drawShare(share: Float, color: Color) {
    if (share > 0f) drawRoundRect(color, size = Size(size.width * share, size.height), cornerRadius = CornerRadius(size.height / 2))
}

@Preview
@Composable
private fun CarHealthBarPreview() {
    SchneaggchatTheme { CarHealthBar(health = 0.65f, modifier = Modifier.size(132.dp, 26.dp)) }
}
