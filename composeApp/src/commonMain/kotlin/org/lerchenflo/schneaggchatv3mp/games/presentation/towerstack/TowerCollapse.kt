package org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.BlockArea
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.SlideAxis
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

// A tower that was knocked over: it sways, then comes down from the top and bounces off the ground once

/** Until the last block is out of the picture. */
internal const val COLLAPSE_MILLIS = 3_200

private const val SWAY_SECONDS = 0.6f

/** Of the top block, the others less. It ends leaning over. */
private const val SWAY_REACH = 16f
private const val SWAY_TURNS = 1.25f

/** Between the first block that comes down and the last one. */
private const val CRUMBLE_SECONDS = 0.8f

private const val BOUNCE = 0.4f
private const val SLIDE_SPEED = 34f
private const val SLIDE_SPEED_STEP = 9f

/** A block that hit the ground jumps clear of it. */
private const val SLIDE_FASTER_AFTER_BOUNCE = 2.5f
private const val SPIN_DEGREES = 42f

private class BlockFall(val up: Float, val slid: Float, val spinDegrees: Float)

/** [blocks] from the ground up, the lowest one stays. [seconds] since it was knocked over, 0: at its place. */
internal fun DrawScope.drawCollapsingTower(view: TowerView, blocks: List<BlockArea>, seconds: Float, colorOf: (level: Int) -> Color) {
    val top = blocks.lastIndex.coerceAtLeast(1)
    blocks.forEachIndexed { level, area ->
        if (level == 0 || seconds <= 0f) return@forEachIndexed drawTowerBlock(view, area, level, colorOf(level))
        val height = level.toFloat() / top
        val leaning = area.movedOn(SlideAxis.X, sway(seconds) * height * height)
        val fall = fallOf(level, seconds = seconds - SWAY_SECONDS - CRUMBLE_SECONDS * (1 - height))
        // Always towards the viewer, behind the ground they would come out from under it
        drawSpunBlock(view, leaning.movedOn(slideAxisOf(level), fall.slid), fall.up, colorOf(level), fall.spinDegrees)
    }
}

private fun sway(seconds: Float): Float {
    val progress = (seconds / SWAY_SECONDS).coerceAtMost(1f)
    return SWAY_REACH * progress * sin(progress * SWAY_TURNS * 2 * PI.toFloat())
}

private fun slideAxisOf(level: Int): SlideAxis = if (level % 3 == 1) SlideAxis.Z else SlideAxis.X

private fun fallOf(level: Int, seconds: Float): BlockFall {
    val start = heightOf(level)
    if (seconds <= 0f) return BlockFall(up = start, slid = 0f, spinDegrees = 0f)
    val landsAfter = sqrt(2 * start / FALL_GRAVITY)
    val sinceBounce = (seconds - landsAfter).coerceAtLeast(0f)
    val up = if (sinceBounce == 0f) start - fallen(seconds) else BOUNCE * FALL_GRAVITY * landsAfter * sinceBounce - fallen(sinceBounce)
    val slideSpeed = SLIDE_SPEED + SLIDE_SPEED_STEP * (level * 2 % 5)
    val side = if (slideAxisOf(level) == SlideAxis.X) 1 else -1
    return BlockFall(
        up = up,
        slid = slideSpeed * (seconds + sinceBounce * (SLIDE_FASTER_AFTER_BOUNCE - 1)),
        spinDegrees = side * SPIN_DEGREES * seconds * (1 + level % 3) / 2,
    )
}
