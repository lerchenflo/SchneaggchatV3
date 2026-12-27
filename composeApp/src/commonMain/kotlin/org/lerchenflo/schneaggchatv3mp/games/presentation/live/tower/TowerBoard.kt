package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tower

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import org.jetbrains.compose.resources.imageResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerBar
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerDrop
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.BlockArea
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.SlideAxis
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberServerFrames
import org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack.FALL_MILLIS
import org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack.TOWER_BLOCK_HEIGHT
import org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack.drawCutPiece
import org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack.drawRidingSnail
import org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack.drawTowerBlock
import org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack.drawTowerPlate
import org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack.drawTumblingBlock
import org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack.isBehind
import org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack.rememberFall
import org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack.towerView
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.icon_schneagg_alternative

/**
 * The tower with the bar over it, what is cut off falls down. A touch anywhere lets [ownBar] go, exactly
 * where it was last drawn.
 */
@Composable
internal fun TowerBoard(
    match: TowerMatch,
    /** The own player can let it go now. */
    ownBar: TowerBar?,
    sentDrop: TowerDrop?,
    barDelayMillis: Long,
    serverNow: () -> Long,
    colors: TowerColors,
    onDrop: (TowerDrop) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snail = imageResource(Res.drawable.icon_schneagg_alternative)
    val snailOutline = MaterialTheme.colorScheme.background
    val plateColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val now by rememberServerFrames(serverNow)
    // Stops the bar in the very next frame, the state with sentDrop can come one frame later
    var touchedDrop by remember(ownBar, sentDrop) { mutableStateOf<TowerDrop?>(null) }
    val climbed by animateFloatAsState(match.blocks.size * TOWER_BLOCK_HEIGHT, tween(durationMillis = 300, easing = FastOutSlowInEasing))
    val cutFall = rememberFall(match.lastDropped)
    val towerFall = rememberFall(match.fall)
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            // At the touch, not at its end: the bar moves on meanwhile
            .pointerInput(ownBar, sentDrop) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    val drop = ownBar?.dropAt(now) ?: return@awaitEachGesture
                    if (touchedDrop != null) return@awaitEachGesture
                    touchedDrop = drop
                    onDrop(drop)
                }
            },
    ) {
        if (match.blocks.isEmpty()) return@Canvas
        val view = towerView(climbed)
        val fallenSeconds = if (match.fall == null) 0f else towerFall.value * FALL_MILLIS / 1000
        val cut = match.cutPiece()?.takeIf { cutFall.value < 1f }
        val cutSeconds = cutFall.value * FALL_MILLIS / 1000
        val isCutBehind = cut != null && isBehind(cut.area, cut.placed, cut.axis)
        fun drawCut(cut: CutOff) = drawCutPiece(view, cut.area, cut.placed, cut.axis, match.blocks.lastIndex, colors.of(cut.userId), cutSeconds)
        drawTowerPlate(view, plateColor)
        if (cut != null && isCutBehind) drawCut(cut)
        match.blocks.forEachIndexed { level, block ->
            // The lowest one stands on the ground
            drawTumblingBlock(view, block.area, level, colors.of(block.userId), seconds = if (level > 0) fallenSeconds else 0f)
        }
        if (cut != null && !isCutBehind) drawCut(cut)
        match.lastDropped?.takeIf { match.fall != null }?.let { missed ->
            drawTumblingBlock(view, missed.area, match.blocks.size, colors.of(missed.userId), fallenSeconds)
        }
        match.bar?.let { bar ->
            val slideMillis = (touchedDrop ?: sentDrop)?.takeIf { it.turn == bar.turn }?.slideMillis ?: (minOf(now - barDelayMillis, bar.endsAt) - bar.startsAt)
            val area = match.blocks.last().area.with(bar.axis, bar.positionAt(slideMillis))
            val color = colors.of(bar.userId)
            drawTowerBlock(view, area, match.blocks.size, color)
            drawRidingSnail(view, snail, area, match.blocks.size, bar.axis, bar.isHeadingBackAt(slideMillis), color, snailOutline)
        }
    }
}

/** What of the last bar did not stay on the tower. */
private class CutOff(val area: BlockArea, val placed: BlockArea, val axis: SlideAxis, val userId: String)

/** Null when nothing hung over, or when all of it missed. */
private fun TowerMatch.cutPiece(): CutOff? {
    val dropped = lastDropped?.takeIf { fall == null } ?: return null
    val placed = blocks.last().takeUnless { it.isPerfect } ?: return null
    return dropped.area.overhangBeside(placed.area, dropped.axis)?.let { CutOff(it, placed.area, dropped.axis, dropped.userId) }
}

/** Null before it starts to slide. */
private fun TowerBar.dropAt(now: Long): TowerDrop? =
    if (now < startsAt) null else TowerDrop(turn = turn, slideMillis = minOf(now, endsAt) - startsAt)
