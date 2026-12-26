package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.boundsBeforeClip
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.onCardTableColor

private const val LAY_MILLIS = 350
private const val PAY_MILLIS = 1_100

/** In heights of the stack: from the player to the table and back. */
private const val WAY_TO_PLAYER = 1.6f

/** Beside the bet, in widths of a chip. */
private const val WON_CHIPS_SHIFT = 0.8f

/**
 * The bet of a player on the table. Lost chips fly to the [bank]. When won, as many as [gained] come from there, and everything goes back to the player.
 * [isNew] false: it was already there when the table was first shown.
 */
@Composable
internal fun BlackjackBetChips(bet: Int, betStep: Int, gained: Int?, isNew: Boolean, bank: Rect?, chipSize: Dp, textStyle: TextStyle, modifier: Modifier = Modifier) {
    val laid = remember { Animatable(if (isNew) 0f else 1f) }
    val paid = remember { Animatable(if (isNew || gained == null) 0f else 1f) }
    var place by remember { mutableStateOf<Rect?>(null) }
    LaunchedEffect(Unit) { laid.animateTo(1f, tween(LAY_MILLIS, easing = FastOutSlowInEasing)) }
    LaunchedEffect(gained != null) { if (gained != null) paid.animateTo(1f, tween(PAY_MILLIS)) }

    fun wayToBank(): Offset {
        val from = place ?: return Offset.Zero
        return (bank ?: return Offset.Zero).center - from.center
    }

    Box(contentAlignment = Alignment.Center, modifier = modifier.onPlaced { place = it.boundsBeforeClip() }) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.graphicsLayer {
                if (gained != null && gained < 0) moveTo(wayToBank(), paid.value) else moveTo(wayToPlayer(), maxOf(1f - laid.value, wayBack(paid.value, gained)))
            },
        ) {
            BlackjackChipStack(amount = bet, betStep = betStep, chipSize = chipSize)
            Text(text = bet.toString(), style = textStyle, fontWeight = FontWeight.Bold, color = onCardTableColor, maxLines = 1, softWrap = false)
        }
        if (gained != null && gained > 0) {
            BlackjackChipStack(
                amount = gained,
                betStep = betStep,
                chipSize = chipSize,
                modifier = Modifier.graphicsLayer {
                    val back = wayBack(paid.value, gained)
                    val arrived = (paid.value * 2).coerceAtMost(1f)
                    moveTo(wayToPlayer(), back)
                    val rest = wayToBank() * (1f - arrived)
                    translationX += rest.x - size.width * WON_CHIPS_SHIFT * 2
                    translationY += rest.y
                },
            )
        }
    }
}

/** Won chips first come to the bet, and only then everything moves. */
private fun wayBack(paid: Float, gained: Int?): Float = if (gained != null && gained > 0) (paid * 2 - 1f).coerceAtLeast(0f) else paid

private fun GraphicsLayerScope.wayToPlayer() = Offset(0f, size.height * WAY_TO_PLAYER)

/** Gone at the end of the [way]. */
private fun GraphicsLayerScope.moveTo(way: Offset, share: Float) {
    translationX = way.x * share
    translationY = way.y * share
    alpha = 1f - share * share
}
