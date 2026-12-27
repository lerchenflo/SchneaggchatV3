package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMap
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoTile
import kotlin.math.hypot

/** Tiles that are farther from the edge of their mountain don't make a peak any bigger. */
private const val MOST_DEPTH = 3

private const val LEAST_HALF_WIDTH = 0.8f
private const val HALF_WIDTH_PER_DEPTH = 0.5f

/** Of its width. */
private const val PEAK_HEIGHT = 0.95f

/** Neighbours cover each other a little. */
private const val PEAK_DISTANCE = 0.62f

private const val SNOW_SHARE = 0.36f

/** Where the edge between the sunny and the shaded side meets the ground, from the middle in shares of the half width. */
private const val RIDGE_FOOT = 0.25f

/** One peak that stands up from the board, in tile units. The light comes from the left. */
internal class IoPeak(middle: Offset, halfWidth: Float) {
    private val foot = middle.y + halfWidth * 0.45f
    private val top = Offset(middle.x, foot - 2 * halfWidth * PEAK_HEIGHT / BOARD_TILT)
    private val left = Offset(middle.x - halfWidth, foot - halfWidth * 0.2f)
    private val right = Offset(middle.x + halfWidth, foot - halfWidth * 0.2f)
    private val ridge = Offset(middle.x + halfWidth * RIDGE_FOOT, foot)

    val bounds = Rect(left.x, top.y, right.x, foot)
    private val sunnySide = polygon(listOf(top, left, ridge))
    private val shadedSide = polygon(listOf(top, ridge, right))
    private val sunnySnow = polygon(listOf(top, down(left, SNOW_SHARE), down(middleOf(left, ridge), SNOW_SHARE * 0.7f), down(ridge, SNOW_SHARE * 1.15f)))
    private val shadedSnow = polygon(listOf(top, down(ridge, SNOW_SHARE * 1.15f), down(middleOf(ridge, right), SNOW_SHARE * 0.7f), down(right, SNOW_SHARE)))

    fun drawOn(scope: DrawScope, colors: IoColors) = with(scope) {
        drawPath(sunnySide, colors.mountain)
        drawPath(shadedSide, colors.mountainWall)
        drawPath(sunnySnow, colors.snow)
        drawPath(shadedSnow, colors.snowShade)
    }

    private fun down(foot: Offset, share: Float): Offset = top + (foot - top) * share

    private fun middleOf(one: Offset, other: Offset): Offset = (one + other) / 2f

    private fun polygon(corners: List<Offset>) = Path().apply {
        moveTo(corners.first().x, corners.first().y)
        corners.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
}

/** The biggest ones in the middle of a mountain, smaller ones fill it up to its edge. From back to front, as they are drawn. */
internal fun peaksOf(map: IoMap): List<IoPeak> {
    class Place(val middle: Offset, val halfWidth: Float)

    val chosen = mutableListOf<Place>()
    val depths = depthsIn(map, IoTile.MOUNTAIN)
    depths.indices.filter { depths[it] > 0 }.sortedByDescending { depths[it] }.forEach { index ->
        val place = Place(Offset(index % map.size + 0.5f, index / map.size + 0.5f), LEAST_HALF_WIDTH + HALF_WIDTH_PER_DEPTH * (depths[index] - 1))
        val hasRoom = chosen.none { hypot(it.middle.x - place.middle.x, it.middle.y - place.middle.y) < (it.halfWidth + place.halfWidth) * PEAK_DISTANCE }
        if (hasRoom) chosen += place
    }
    return chosen.sortedBy { it.middle.y }.map { IoPeak(it.middle, it.halfWidth) }
}

/** 0 for every other tile, 1 at the edge of the [tile]s, up to [MOST_DEPTH] farther inside. */
private fun depthsIn(map: IoMap, tile: IoTile): IntArray {
    val depths = IntArray(map.tiles.size) { if (map.tiles[it] == tile) 1 else 0 }
    for (depth in 1 until MOST_DEPTH) {
        val inside = depths.indices.filter { index -> depths[index] == depth && neighborsOf(index, map.size).all { depths[it] >= depth } }
        inside.forEach { depths[it] = depth + 1 }
    }
    return depths
}
