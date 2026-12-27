package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMap
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoTile
import kotlin.math.sin

/** In tiles. */
private const val BANK_WIDTH = 0.5f
private const val BANK_WALL = 0.12f

/** How far the water lies below the ground, in tiles. */
private const val WATER_DEPTH = 0.45f
private const val FOAM_WIDTH = 0.2f

/** Of the whole lake. */
private const val DEEP_SHARE = 0.6f

private const val GLINT_WIDTH = 0.11f
private const val GLINT_ALPHA = 0.55f

/** Where light glints on the water, and how long it is: from the middle, in shares of the lake's size. */
private class Glint(val x: Float, val y: Float, val length: Float)

private val GLINTS = listOf(Glint(-0.16f, -0.06f, 0.24f), Glint(0.14f, 0.09f, 0.3f), Glint(-0.08f, 0.24f, 0.16f))

/** One lake, sunk into the ground with a bank of sand around it. In tile units. */
internal class IoLake(private val outline: IoOutline) {
    private val bounds = outline.bounds
    val reach = bounds.inflate(BANK_WIDTH)

    fun drawOn(scope: DrawScope, colors: IoColors, seconds: Float) = with(scope) {
        clipPath(outline.path) {
            drawRect(colors.sandWall, bounds.topLeft, bounds.size)
            translate(top = WATER_DEPTH / BOARD_TILT) {
                drawPath(outline.path, colors.water)
                drawPath(outline.path, colors.foam, style = Stroke(FOAM_WIDTH))
                scale(DEEP_SHARE, pivot = bounds.center) { drawPath(outline.path, colors.deepWater) }
            }
            GLINTS.forEachIndexed { index, glint -> drawGlint(glint, seconds + index * 2f, colors) }
        }
        translate(top = BANK_WALL) { drawPath(outline.path, colors.sandWall, style = Stroke(BANK_WIDTH)) }
        drawPath(outline.path, colors.sand, style = Stroke(BANK_WIDTH))
    }

    /** It drifts to and fro and fades while it does. */
    private fun DrawScope.drawGlint(glint: Glint, seconds: Float, colors: IoColors) {
        val drift = sin(seconds * 0.7f) * 0.05f
        val middle = bounds.center + Offset((glint.x + drift) * bounds.width, glint.y * bounds.height + WATER_DEPTH / 2)
        val half = Offset(glint.length * bounds.width / 2, 0f)
        val alpha = GLINT_ALPHA * (0.6f + 0.4f * sin(seconds * 1.3f))
        drawLine(colors.foam.copy(alpha = alpha), middle - half, middle + half, GLINT_WIDTH, StrokeCap.Round)
    }
}

/** Waters that touch each other are one lake. */
internal fun lakesOf(map: IoMap): List<IoLake> {
    val isDone = BooleanArray(map.tiles.size) { map.tiles[it] != IoTile.WATER }
    return map.tiles.indices.mapNotNull { start ->
        if (isDone[start]) return@mapNotNull null
        isDone[start] = true
        val lake = mutableListOf(start)
        var next = 0
        while (next < lake.size) {
            neighborsOf(lake[next++], map.size).filterNot { isDone[it] }.forEach {
                isDone[it] = true
                lake += it
            }
        }
        val isInside = BooleanArray(map.tiles.size).also { tiles -> lake.forEach { tiles[it] = true } }
        IoLake(outlineOf(map.size, isInside))
    }
}
