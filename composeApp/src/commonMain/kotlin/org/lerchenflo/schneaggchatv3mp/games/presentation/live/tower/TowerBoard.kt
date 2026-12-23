package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tower

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import org.jetbrains.compose.resources.imageResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TOWER_FIELD_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerBar
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerBlock
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerDrop
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerDropped
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.Platform
import org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack.drawRoundedPlatform
import org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack.drawSnail
import org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack.getRainbowColor
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.icon_schneagg_alternative

// Everything here in units of the field, which is TOWER_FIELD_WIDTH wide
private const val BLOCK_HEIGHT = 15f
private const val SNAIL_SIZE = 40f

/** The tower grows up to here from the top, then the picture moves with it. */
private const val TOP_SPACE = 130f
private const val GRAVITY = 550f
private const val FALL_MILLIS = 1_800

/** How far the blocks fly to the side, the upper ones further. */
private const val FALL_SPREAD = 26f
private const val FALL_SPIN_DEGREES = 25f

/** The tower with the bar over it, what is cut off falls down. A touch anywhere lets the bar go. */
@Composable
internal fun TowerBoard(match: TowerMatch, sentDrop: TowerDrop?, serverNow: () -> Long, onDrop: () -> Unit, modifier: Modifier = Modifier) {
    val snail = imageResource(Res.drawable.icon_schneagg_alternative)
    val snailOutline = MaterialTheme.colorScheme.background
    val now by rememberServerFrames(serverNow)
    val climbed by animateFloatAsState(match.blocks.size * BLOCK_HEIGHT, tween(durationMillis = 300, easing = FastOutSlowInEasing))
    val cutFall = rememberFall(match.lastDropped)
    val towerFall = rememberFall(match.fall)
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            // At the touch, not at its end: the bar moves on meanwhile
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    onDrop()
                }
            },
    ) {
        val scale = minOf(size.width / TOWER_FIELD_WIDTH, size.height / TOWER_FIELD_WIDTH)
        val groundY = maxOf(size.height / scale - BLOCK_HEIGHT * 2, TOP_SPACE + climbed)
        translate(left = (size.width - TOWER_FIELD_WIDTH * scale) / 2) {
            match.blocks.forEachIndexed { index, block ->
                val isFalling = match.fall != null && index > 0
                drawBlock(block.x, block.width, topOf(index, groundY), index, scale, if (isFalling) towerFall.value else 0f)
            }
            match.lastDropped?.let { dropped ->
                val index = if (match.fall == null) match.blocks.lastIndex else match.blocks.size
                drawCutOff(dropped, match.blocks.lastOrNull()?.takeIf { match.fall == null }, topOf(index, groundY), index, scale, cutFall.value)
            }
            match.bar?.let { bar ->
                val slideMillis = sentDrop?.takeIf { it.turn == bar.turn }?.slideMillis ?: (minOf(now, bar.endsAt) - bar.startsAt)
                val x = bar.xAt(slideMillis)
                val top = topOf(match.blocks.size, groundY)
                val color = getRainbowColor(match.blocks.size)
                drawBlock(x, bar.width, top, match.blocks.size, scale, fall = 0f)
                drawSnail(
                    image = snail,
                    centerX = (x + bar.width / 2) * scale,
                    footY = top * scale,
                    size = SNAIL_SIZE * scale,
                    facingLeft = bar.isHeadingLeftAt(slideMillis),
                    tiltDeg = 0f,
                    color = color,
                    outline = snailOutline,
                )
            }
        }
    }
}

private fun topOf(index: Int, groundY: Float): Float = groundY - index * BLOCK_HEIGHT

/** The server's time, new with every frame. */
@Composable
private fun rememberServerFrames(serverNow: () -> Long): State<Long> = produceState(initialValue = serverNow()) {
    while (true) withFrameMillis { value = serverNow() }
}

/** Runs from 0 to 1 once for every new [cause]. */
@Composable
private fun rememberFall(cause: Any?): Animatable<Float, *> {
    val fall = remember(cause) { Animatable(0f) }
    LaunchedEffect(cause) { if (cause != null) fall.animateTo(1f, tween(FALL_MILLIS, easing = LinearEasing)) }
    return fall
}

/** [fall] 0: at its place, 1: gone. */
private fun DrawScope.drawBlock(x: Float, width: Float, top: Float, index: Int, scale: Float, fall: Float) {
    val seconds = fall * FALL_MILLIS / 1000
    val side = if (index % 2 == 0) 1 else -1
    val left = x + side * FALL_SPREAD * seconds * (1 + index % 5)
    val fallenTop = top + 0.5f * GRAVITY * seconds * seconds
    rotate(degrees = side * FALL_SPIN_DEGREES * fall * (1 + index % 3), pivot = Offset((left + width / 2) * scale, fallenTop * scale)) {
        drawRoundedPlatform(Platform(x = left, y = fallenTop, width = width, height = BLOCK_HEIGHT), getRainbowColor(index), scaleX = scale, scaleY = scale)
    }
}

/** What of [dropped] did not stay on the tower; all of it without a [placed] block. */
private fun DrawScope.drawCutOff(dropped: TowerDropped, placed: TowerBlock?, top: Float, index: Int, scale: Float, fall: Float) {
    if (fall >= 1f || placed?.isPerfect == true) return
    val end = dropped.x + dropped.width
    when {
        placed == null -> drawBlock(dropped.x, dropped.width, top, index, scale, fall)
        dropped.x < placed.x -> drawBlock(dropped.x, placed.x - dropped.x, top, index, scale, fall)
        end > placed.x + placed.width -> drawBlock(placed.x + placed.width, end - placed.x - placed.width, top, index, scale, fall)
    }
}
