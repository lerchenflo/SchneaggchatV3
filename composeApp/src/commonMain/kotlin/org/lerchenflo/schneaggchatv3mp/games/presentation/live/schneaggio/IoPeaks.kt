package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMap
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoTile
import kotlin.math.hypot

/** Tiles that are farther from the edge of their mountain don't make a peak any bigger. */
private const val MOST_DEPTH = 3

private const val LEAST_HALF_WIDTH = 0.85f
private const val HALF_WIDTH_PER_DEPTH = 0.7f

/** Smaller ones are boulders: low and without snow. */
private const val LEAST_SNOWY_HALF_WIDTH = 1.2f

/** Of its width. */
private const val PEAK_HEIGHT = 1.75f
private const val BOULDER_HEIGHT = 0.7f

/** How high above the board the eye is, in tiles: lower makes the peaks lean away more. */
private const val EYE_HEIGHT = 16f

/** Of its height, so no peak lies down on the ground. */
private const val MOST_LEAN = 0.45f
private const val MOST_LEAN_TO_EYE = 0.25f

/** See-through enough to find a snail behind it. */
private const val COVERING_ALPHA = 0.35f

/** In tiles: from here on a mountain gets see-through for a snail that comes closer. */
private const val FADE_DISTANCE = 1.5f

/** Neighbours cover each other a little. */
private const val PEAK_DISTANCE = 0.62f

/**
 * One mountain or boulder that stands up from the board, in tile units. The light comes from the left.
 * [variety]: 0 to 1, no two neighbours look the same.
 */
internal class IoPeak(val middle: Offset, private val halfWidth: Float, private val variety: Float) {
    private val isSnowy = halfWidth >= LEAST_SNOWY_HALF_WIDTH
    private val foot = middle.y + halfWidth * 0.45f
    private val height = 2 * halfWidth * (if (isSnowy) PEAK_HEIGHT else BOULDER_HEIGHT) * (0.88f + 0.24f * variety) / BOARD_TILT

    private val covered = Rect(middle.x - halfWidth, foot - height, middle.x + halfWidth, foot - halfWidth * 0.5f)

    /** Wherever it leans to. */
    val reach = covered.inflate(height * MOST_LEAN + halfWidth)

    fun drawShadowOn(scope: DrawScope, colors: IoColors) = scope.drawOval(
        color = colors.shadow,
        topLeft = Offset(middle.x - halfWidth * 0.8f, foot - halfWidth * 0.45f),
        size = Size(halfWidth * 2.6f, halfWidth * 0.8f),
    )

    /** [eye]: the place of the board in the middle of the screen, the top leans away from it. */
    fun drawOn(scope: DrawScope, colors: IoColors, eye: Offset, snails: List<Offset>) {
        val alpha = alphaFor(snails)
        if (alpha == 1f) return scope.drawFaces(colors, eye)
        scope.drawIntoCanvas { canvas ->
            canvas.saveLayer(reach, Paint().apply { this.alpha = alpha })
            scope.drawFaces(colors, eye)
            canvas.restore()
        }
    }

    private fun alphaFor(snails: List<Offset>): Float {
        val nearest = snails.filter { it.y < foot }.minOfOrNull { snail ->
            val inside = Offset(snail.x.coerceIn(covered.left, covered.right), snail.y.coerceIn(covered.top, covered.bottom))
            (snail - inside).getDistance()
        } ?: return 1f
        return COVERING_ALPHA + (1 - COVERING_ALPHA) * (nearest / FADE_DISTANCE).coerceIn(0f, 1f)
    }

    private fun DrawScope.drawFaces(colors: IoColors, eye: Offset) {
        val away = (middle - eye) / EYE_HEIGHT
        val lean = Offset(away.x.coerceIn(-MOST_LEAN, MOST_LEAN), away.y.coerceIn(-MOST_LEAN, MOST_LEAN_TO_EYE)) * height

        /** [x] in half widths from the middle, [up] in shares of the height. */
        fun at(x: Float, up: Float) = Offset(middle.x + x * halfWidth, foot - up * height) + lean * up

        val top = at((variety - 0.5f) * 0.3f, 1f)
        val leftShoulder = at(-0.46f, 0.56f - 0.12f * variety)
        val left = at(-1f, 0.03f)
        val frontLeft = at(-0.45f, -0.02f)
        val ridgeMiddle = at(0.02f + 0.16f * variety, 0.5f)
        val ridgeFoot = at(0.22f, -0.03f)
        val right = at(1f, 0.03f)
        val rightShoulder = at(0.48f, 0.42f + 0.14f * variety)
        drawPath(polygon(listOf(top, leftShoulder, left, frontLeft, ridgeFoot, right, rightShoulder)), colors.rockShade)
        drawPath(polygon(listOf(top, leftShoulder, left, frontLeft, ridgeFoot, ridgeMiddle)), colors.rock)
        drawPath(polygon(listOf(ridgeMiddle, at(-0.36f, 0.3f), frontLeft, ridgeFoot)), colors.rockMiddle)
        drawPath(polygon(listOf(ridgeMiddle, at(0.55f, 0.24f), ridgeFoot)), colors.rockFoot)
        if (!isSnowy) return

        fun down(place: Offset, share: Float) = top + (place - top) * share
        val sunnyMiddle = middleOf(leftShoulder, ridgeMiddle)
        val sunnySnow = listOf(top, down(leftShoulder, 0.85f), down(sunnyMiddle, 0.5f), down(sunnyMiddle, 0.82f), down(ridgeMiddle, 0.5f), down(ridgeMiddle, 0.92f))
        drawPath(polygon(sunnySnow), colors.snow)
        val shadedSnow = listOf(top, down(ridgeMiddle, 0.92f), down(middleOf(ridgeMiddle, rightShoulder), 0.45f), down(rightShoulder, 0.72f))
        drawPath(polygon(shadedSnow), colors.snowShade)
    }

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
    return chosen.sortedBy { it.middle.y }.map { IoPeak(it.middle, it.halfWidth, varietyAt(it.middle)) }
}

/** The same for everybody who sees this place. */
private fun varietyAt(place: Offset): Float = ((place.x * 7 + place.y * 13).toInt() % 10) / 9f

/** 0 for every other tile, 1 at the edge of the [tile]s, up to [MOST_DEPTH] farther inside. */
private fun depthsIn(map: IoMap, tile: IoTile): IntArray {
    val depths = IntArray(map.tiles.size) { if (map.tiles[it] == tile) 1 else 0 }
    for (depth in 1 until MOST_DEPTH) {
        val inside = depths.indices.filter { index -> depths[index] == depth && neighborsOf(index, map.size).all { depths[it] >= depth } }
        inside.forEach { depths[it] = depth + 1 }
    }
    return depths
}
